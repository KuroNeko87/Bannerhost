// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.economy;

import com.kuroneko87.bannerhost.Bannerhost;
import com.kuroneko87.bannerhost.Config;
import com.kuroneko87.bannerhost.host.HostStore;
import com.kuroneko87.bannerhost.host.Transaction;
import com.kuroneko87.bannerhost.military.*;
import com.kuroneko87.bannerhost.soldier.Names;
import com.kuroneko87.bannerhost.soldier.Soldier;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import javax.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;

/** Everything that costs something. All decisions are made here, on the server, within one tick. */
public final class Market {
    private Market() {}

    public enum Kind { PROMOTE, LOADOUT }

    /** One thing a soldier's screen can offer. The reason is null when it can be bought now. */
    public record Offer(Kind kind, ResourceLocation id, Component title, Component price, @Nullable Component reason) {}

    /** @return null when paid and done, otherwise why not */
    @Nullable
    private static Component buy(ServerPlayer p, List<Cost> costs, Function<UUID, Transaction> act) {
        var before = Purse.of(p);
        if (!p.getAbilities().instabuild) {
            var purse = Purse.of(p);
            for (var c : costs) if (!c.take(purse)) return Component.translatable("bannerhost.refused.price", c.describe());
            purse.commit(p);
        }
        Transaction t = null;
        try { t = act.apply(UUID.randomUUID()); } catch (RuntimeException e) { Bannerhost.LOG.error("A purchase failed and is refunded", e); }
        if (t == null) { before.commit(p); return Component.translatable("bannerhost.refused.failed"); }
        var host = HostStore.get();
        if (host != null) host.record(p, t);
        return null;
    }

    private static String dimension(Soldier s) { return s.level().dimension().location().toString(); }

    /** The banner in the player's hand is part of the price. */
    @Nullable
    public static Component recruit(ServerPlayer p, ResourceLocation id, BlockPos at, Runnable takeBanner) {
        var offer = JsonRegistry.RECRUITMENTS.values().get(id);
        var host = HostStore.get();
        if (offer == null || host == null || !ClassRegistry.exists(offer.type())) return Component.translatable("bannerhost.refused.unknown");
        if (host.owned(p.getUUID()) >= Config.MAX_SOLDIERS.get()) return Component.translatable("bannerhost.refused.limit", Config.MAX_SOLDIERS.get());
        var level = p.serverLevel();
        var box = Bannerhost.SOLDIER.get().getAABB(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        if (!level.noCollision(box) || !level.getWorldBorder().isWithinBounds(at)) return Component.translatable("bannerhost.refused.space");
        return buy(p, offer.costs(), tx -> {
            takeBanner.run();
            var s = Bannerhost.SOLDIER.get().create(level);
            s.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, p.getYRot() + 180, 0);
            s.standing.owner = p.getUUID();
            s.setCustomName(Component.literal(Names.pick(level.random)));
            s.setIntendedClass(offer.type());
            s.setHealth(s.getMaxHealth());
            s.purchases.add(tx);
            s.guardHere();
            if (!level.addFreshEntity(s)) return null;
            return new Transaction(tx, p.getUUID(), s.soldierId, Transaction.Kind.RECRUIT, s.saveWithoutId(new CompoundTag()), dimension(s), s.blockPosition());
        });
    }

    public static List<Offer> offers(ServerPlayer p, Soldier s) {
        var out = new ArrayList<Offer>();
        boolean owner = p.getUUID().equals(s.standing.owner);
        JsonRegistry.PROMOTIONS.values().forEach((id, x) -> {
            if (!x.from().equals(s.intendedClass()) || !ClassRegistry.exists(x.to())) return;
            Component why = !owner ? Component.translatable("bannerhost.refused.owner")
                    : !ClassRegistry.available(x.to()) ? Component.translatable("bannerhost.refused.missing_mod")
                    : s.experience < x.experience() ? Component.translatable("bannerhost.refused.experience", s.experience, x.experience()) : afford(p, x.costs());
            out.add(new Offer(Kind.PROMOTE, id, SoldierClass.name(x.to()), price(x.costs()), why));
        });
        JsonRegistry.LOADOUTS.values().forEach((id, x) -> {
            if (!x.classes().contains(s.intendedClass()) || !x.available()) return;
            out.add(new Offer(Kind.LOADOUT, id, Component.translatableWithFallback("loadout." + id.getNamespace() + "." + id.getPath(), id.getPath().replace('_', ' ')), price(x.costs()), afford(p, x.costs())));
        });
        return out;
    }

    private static Component price(List<Cost> costs) {
        if (costs.isEmpty()) return Component.translatable("bannerhost.cost.free");
        var out = Component.empty();
        for (var c : costs) { if (!out.getSiblings().isEmpty()) out.append(", "); out.append(c.describe()); }
        return out;
    }
    @Nullable private static Component afford(ServerPlayer p, List<Cost> costs) {
        if (p.getAbilities().instabuild) return null;
        var purse = Purse.of(p);
        for (var c : costs) if (!c.take(purse)) return Component.translatable("bannerhost.refused.price", c.describe());
        return null;
    }

    /** Checks everything again. What the screen showed does not count. */
    @Nullable
    public static Component accept(ServerPlayer p, Soldier s, Kind kind, ResourceLocation id) {
        var offer = offers(p, s).stream().filter(o -> o.kind == kind && o.id.equals(id)).findFirst().orElse(null);
        if (offer == null) return Component.translatable("bannerhost.refused.unknown");
        if (offer.reason != null) return offer.reason;
        if (kind == Kind.PROMOTE) {
            var x = JsonRegistry.PROMOTIONS.values().get(id);
            return buy(p, x.costs(), tx -> {
                var d = new CompoundTag();
                d.putString("From", s.intendedClass().toString()); d.putString("To", x.to().toString()); d.putInt("Experience", s.experience);
                s.setIntendedClass(x.to());
                s.experience = 0;
                s.stowForbiddenGear();
                s.purchases.add(tx);
                return new Transaction(tx, p.getUUID(), s.soldierId, Transaction.Kind.PROMOTE, d, dimension(s), s.blockPosition());
            });
        }
        var x = JsonRegistry.LOADOUTS.values().get(id);
        return buy(p, x.costs(), tx -> {
            var d = new CompoundTag(); var list = new ListTag();
            for (var i : x.stacks()) { list.add(i.save(new CompoundTag())); s.receive(i); }
            s.equipFromPack();
            d.put("Items", list);
            s.purchases.add(tx);
            return new Transaction(tx, p.getUUID(), s.soldierId, Transaction.Kind.LOADOUT, d, dimension(s), s.blockPosition());
        });
    }
}
