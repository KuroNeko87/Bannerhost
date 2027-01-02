// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.deed;

import com.kuroneko87.bannerhost.Bannerhost;
import com.kuroneko87.bannerhost.host.HostStore;
import com.kuroneko87.bannerhost.host.RosterEntry;
import com.kuroneko87.bannerhost.host.Squad;
import com.kuroneko87.bannerhost.military.JsonRegistry;
import com.kuroneko87.bannerhost.soldier.Soldier;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.advancements.CriterionTrigger;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.EntityPredicate;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.EquipmentSlot;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import javax.annotation.Nullable;

import java.util.*;

/**
 * What advancements can ask for. The advancements themselves are data, and so are their conditions: what an army consists of, how a battle was won,
 * and single things a player does.
 */
public final class Deeds {
    private Deeds() {}
    private static final int EVERY = 40;

    private static final DeferredRegister<CriterionTrigger<?>> TRIGGERS = DeferredRegister.create(Registries.TRIGGER_TYPE, Bannerhost.ID);
    public static final DeferredHolder<CriterionTrigger<?>, ArmyTrigger> ARMY = TRIGGERS.register("army", ArmyTrigger::new);
    public static final DeferredHolder<CriterionTrigger<?>, BattleTrigger> BATTLE = TRIGGERS.register("battle", BattleTrigger::new);
    public static final DeferredHolder<CriterionTrigger<?>, DeedTrigger> DEED = TRIGGERS.register("deed", DeedTrigger::new);
    public static void register(IEventBus bus) { TRIGGERS.register(bus); }

    private static final Codec<List<ResourceLocation>> CLASSES = Codec.withAlternative(ResourceLocation.CODEC.listOf(1, 64), ResourceLocation.CODEC, List::of);
    private static boolean ranked(@Nullable ResourceLocation rank, int service) { if (rank == null) return true; var r = JsonRegistry.RANKS.values().get(rank); return r != null && service >= r.service(); }

    /** The army is looked at from time to time, so it does not matter how somebody came to it, and soldiers of older worlds count. */
    public static void tick(MinecraftServer server, HostStore host) {
        for (var p : server.getPlayerList().getPlayers()) if ((server.getTickCount() + p.getId()) % EVERY == 0) ARMY.get().trigger(p, host);
    }

    // ---- an army ----

    /** Living soldiers of one kind. Everything that is left out does not matter. The rank is the lowest that counts, the origin the class in which he was hired. */
    public record Group(List<ResourceLocation> classes, Optional<ResourceLocation> rank, List<ResourceLocation> origin, Optional<ResourceLocation> dimension, boolean dressed, int count) {
        static final Codec<Group> CODEC = RecordCodecBuilder.create(i -> i.group(
                CLASSES.optionalFieldOf("class", List.of()).forGetter(Group::classes),
                ResourceLocation.CODEC.optionalFieldOf("rank").forGetter(Group::rank),
                CLASSES.optionalFieldOf("origin", List.of()).forGetter(Group::origin),
                ResourceLocation.CODEC.optionalFieldOf("dimension").forGetter(Group::dimension),
                Codec.BOOL.optionalFieldOf("dressed", false).forGetter(Group::dressed),
                Codec.intRange(1, 10000).optionalFieldOf("count", 1).forGetter(Group::count)).apply(i, Group::new));

        private static boolean among(List<ResourceLocation> some, String one) { return some.isEmpty() || some.stream().anyMatch(x -> x.toString().equals(one)); }
        boolean has(HostStore host, RosterEntry e) {
            return among(classes, e.type) && among(origin, e.origin) && ranked(rank.orElse(null), e.service) && (dimension.isEmpty() || dimension.get().toString().equals(e.dimension)) && (!dressed || dressed(host.live(e.id)));
        }
        private static boolean dressed(@Nullable Soldier s) {
            if (s == null || s.getMainHandItem().isEmpty()) return false;
            for (var slot : EquipmentSlot.values()) if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR && s.getItemBySlot(slot).isEmpty()) return false;
            return true;
        }
        boolean met(HostStore host, List<RosterEntry> men) { return men.size() >= count && men.stream().filter(e -> has(host, e)).limit(count).count() >= count; }
    }

    public static final class ArmyTrigger extends SimpleCriterionTrigger<ArmyTrigger.Condition> {
        /** All groups are there at the same time, if wanted in one squad. */
        public record Condition(Optional<ContextAwarePredicate> player, List<Group> soldiers, boolean sameSquad) implements SimpleCriterionTrigger.SimpleInstance {
            static final Codec<Condition> CODEC = RecordCodecBuilder.create(i -> i.group(
                    EntityPredicate.ADVANCEMENT_CODEC.optionalFieldOf("player").forGetter(Condition::player),
                    Group.CODEC.listOf(1, 64).fieldOf("soldiers").forGetter(Condition::soldiers),
                    Codec.BOOL.optionalFieldOf("same_squad", false).forGetter(Condition::sameSquad)).apply(i, Condition::new));

            boolean met(HostStore host, List<RosterEntry> men) {
                if (!sameSquad) return soldiers.stream().allMatch(g -> g.met(host, men));
                for (int n = 1; n <= Squad.MOST; n++) { int k = n; var squad = men.stream().filter(e -> e.squad == k).toList(); if (!squad.isEmpty() && soldiers.stream().allMatch(g -> g.met(host, squad))) return true; }
                return false;
            }
        }
        @Override public Codec<Condition> codec() { return Condition.CODEC; }
        void trigger(ServerPlayer p, HostStore host) {
            var men = new ArrayList<RosterEntry>(); boolean[] known = {false}; // most of the time nobody asks
            trigger(p, c -> {
                if (!known[0]) { known[0] = true; for (var e : host.roster()) if (e.alive() && p.getUUID().equals(e.standing.owner)) men.add(e); }
                return !men.isEmpty() && c.met(host, men);
            });
        }
    }

    // ---- a battle ----

    /** A fight that the player's soldiers have won. Away is the distance of the nearest of them to the player. */
    public record Won(int kills, int losses, double away, boolean garrison, boolean retreated, boolean flanked) {}

    public static final class BattleTrigger extends SimpleCriterionTrigger<BattleTrigger.Condition> {
        public record Condition(Optional<ContextAwarePredicate> player, int kills, int losses, double away, boolean garrison, boolean retreat, boolean flank) implements SimpleCriterionTrigger.SimpleInstance {
            static final Codec<Condition> CODEC = RecordCodecBuilder.create(i -> i.group(
                    EntityPredicate.ADVANCEMENT_CODEC.optionalFieldOf("player").forGetter(Condition::player),
                    Codec.intRange(0, 10000).optionalFieldOf("min_kills", 0).forGetter(Condition::kills),
                    Codec.intRange(0, 10000).optionalFieldOf("max_losses", 10000).forGetter(Condition::losses),
                    Codec.doubleRange(0, 10000).optionalFieldOf("min_distance", 0.0).forGetter(Condition::away),
                    Codec.BOOL.optionalFieldOf("garrison", false).forGetter(Condition::garrison),
                    Codec.BOOL.optionalFieldOf("after_retreat", false).forGetter(Condition::retreat),
                    Codec.BOOL.optionalFieldOf("with_flank_attack", false).forGetter(Condition::flank)).apply(i, Condition::new));
            boolean met(Won w) { return w.kills >= kills && w.losses <= losses && w.away >= away && (!garrison || w.garrison) && (!retreat || w.retreated) && (!flank || w.flanked); }
        }
        @Override public Codec<Condition> codec() { return Condition.CODEC; }
        public void trigger(ServerPlayer p, Won w) { trigger(p, c -> c.met(w)); }
    }

    // ---- single deeds ----

    public enum Deed implements StringRepresentable {
        READ_BOARD, ORDER, RALLY_POINT, PROMOTE, STOP_FLIGHT, LEND_SQUAD, LOSE_SOLDIER;
        static final Codec<Deed> CODEC = StringRepresentable.fromEnum(Deed::values);
        @Override public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
    }

    public static final class DeedTrigger extends SimpleCriterionTrigger<DeedTrigger.Condition> {
        /** The order for orders. Class and rank of the soldier where one is concerned, after a promotion the new class. */
        public record Condition(Optional<ContextAwarePredicate> player, Deed deed, Optional<String> order, List<ResourceLocation> classes, Optional<ResourceLocation> rank) implements SimpleCriterionTrigger.SimpleInstance {
            static final Codec<Condition> CODEC = RecordCodecBuilder.create(i -> i.group(
                    EntityPredicate.ADVANCEMENT_CODEC.optionalFieldOf("player").forGetter(Condition::player),
                    Deed.CODEC.fieldOf("deed").forGetter(Condition::deed),
                    Codec.STRING.optionalFieldOf("order").forGetter(Condition::order),
                    CLASSES.optionalFieldOf("class", List.of()).forGetter(Condition::classes),
                    ResourceLocation.CODEC.optionalFieldOf("rank").forGetter(Condition::rank)).apply(i, Condition::new));
        }
        @Override public Codec<Condition> codec() { return Condition.CODEC; }
        void trigger(ServerPlayer p, Deed d, @Nullable String order, @Nullable ResourceLocation type, int service) {
            trigger(p, c -> c.deed == d && (c.order.isEmpty() || c.order.get().equals(order)) && (c.classes.isEmpty() || type != null && c.classes.contains(type)) && ranked(c.rank.orElse(null), service));
        }
    }

    public static void done(ServerPlayer p, Deed d) { DEED.get().trigger(p, d, null, null, 0); }
    public static void ordered(ServerPlayer p, String what) { DEED.get().trigger(p, Deed.ORDER, what.equals("retreat_rally") ? "retreat" : what, null, 0); }
    public static void done(ServerPlayer p, Deed d, Soldier s) { DEED.get().trigger(p, d, null, s.intendedClass(), s.service); }
    /** For the owner, if he is in the game. */
    public static void lost(MinecraftServer server, RosterEntry e) {
        var p = e.standing.owner == null ? null : server.getPlayerList().getPlayer(e.standing.owner);
        if (p != null) DEED.get().trigger(p, Deed.LOSE_SOLDIER, null, ResourceLocation.tryParse(e.type), e.service);
    }
}
