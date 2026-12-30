// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.servertest;

import com.kuroneko87.bannerhost.api.order.*;
import com.kuroneko87.bannerhost.api.unit.*;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.*;
import net.neoforged.neoforge.event.entity.*;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jetbrains.annotations.Nullable;

import java.util.*;

/**
 * Somebody else's soldier, who knows nothing of Bannerhost's. He can be packed into a contract, and a priest can call him back from
 * the town hall's list. Both times he gets a new entity, as in Ancient Warfare 2: a new entity id, the owner who unpacks him,
 * after a revival half his health and no equipment.
 */
final class Mercenary extends PathfinderMob {
    static final ResourceLocation ADAPTER = ResourceLocation.fromNamespaceAndPath("bannerhost_tests", "mercenary");
    private static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, "bannerhost_tests");
    static final java.util.function.Supplier<EntityType<Mercenary>> TYPE = TYPES.register("mercenary", () -> EntityType.Builder.<Mercenary>of(Mercenary::new, MobCategory.MISC).sized(0.6F, 1.8F).build("mercenary"));
    static void register(IEventBus bus) {
        TYPES.register(bus);
        bus.addListener((EntityAttributeCreationEvent e) -> e.put(TYPE.get(), Mob.createMobAttributes().build()));
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.register(Roster.class);
    }

    Mercenary(EntityType<? extends Mercenary> t, Level l) { super(t, l); setPersistenceRequired(); }

    // ---- the mod's own affairs ----

    @Nullable UUID owner; @Nullable UnitTicket ticket; int level = 1; @Nullable MilitaryOrder military; Refusal refused;
    /** The town hall's list of the fallen, if one is near. */
    @Nullable static List<CompoundTag> townHall;
    /** For comparison: a mod that gives the new entity the id of the old one. */
    static boolean reuseEntityId;

    @Override protected void registerGoals() {
        goalSelector.addGoal(1, new Goal() {
            { setFlags(EnumSet.of(Flag.MOVE)); }
            @Override public boolean canUse() { return military != null && military.post() != null && military.post().pos().distToCenterSqr(position()) > 4; }
            private int again; @Override public void start() { again = 0; }
            @Override public void tick() { if (--again <= 0) { again = 5; var p = military.post().pos(); getNavigation().moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, 1); } }
            @Override public void stop() { getNavigation().stop(); }
        });
        goalSelector.addGoal(9, new WaterAvoidingRandomStrollGoal(this, 1, 0.05F));
    }
    /** What belongs to the person and not to the body. The same for chunk, contract and town hall. */
    private void writePerson(CompoundTag t) {
        if (owner != null) t.putUUID("Owner", owner);
        if (ticket != null) t.put("Ticket", UnitTicket.CODEC.encodeStart(NbtOps.INSTANCE, ticket).getOrThrow());
        t.putUUID("LastBody", getUUID()); t.putInt("Level", level); if (hasCustomName()) t.putString("Person", getCustomName().getString());
    }
    private void readPerson(CompoundTag t) {
        owner = t.hasUUID("Owner") ? t.getUUID("Owner") : null; level = t.getInt("Level");
        ticket = t.contains("Ticket") ? UnitTicket.CODEC.parse(NbtOps.INSTANCE, t.get("Ticket")).result().orElse(null) : null;
        if (t.contains("Person")) setCustomName(Component.literal(t.getString("Person")));
    }
    @Override public void addAdditionalSaveData(CompoundTag t) { super.addAdditionalSaveData(t); writePerson(t); }
    @Override public void readAdditionalSaveData(CompoundTag t) { super.readAdditionalSaveData(t); readPerson(t); }

    ItemStack contract() { var t = new CompoundTag(); writePerson(t); var s = new ItemStack(Items.PAPER); s.set(DataComponents.CUSTOM_DATA, CustomData.of(t)); return s; }
    ItemStack pack() { Roster.suspend(this, Suspension.PACKED); var s = contract(); discard(); return s; }
    /** The contract is used up by whoever holds it, and he becomes the owner. */
    static Mercenary unpack(ServerLevel l, Vec3 at, ItemStack contract, UUID by) { return enter(l, at, contract.get(DataComponents.CUSTOM_DATA).copyTag(), by, 1); }
    static Mercenary revive(ServerLevel l, Vec3 at, CompoundTag fallen, UUID priestsOwner) { return enter(l, at, fallen, priestsOwner, 0.5F); }
    private static Mercenary enter(ServerLevel l, Vec3 at, CompoundTag person, UUID by, float health) {
        var m = TYPE.get().create(l); m.readPerson(person); m.owner = by; if (reuseEntityId) m.setUUID(person.getUUID("LastBody")); m.setHealth(m.getMaxHealth() * health); m.moveTo(at); l.addFreshEntity(m); return m;
    }
    @Override public void die(DamageSource s) {
        if (!level().isClientSide && !dead && townHall != null) { Roster.suspend(this, Suspension.AWAITING_REVIVAL); var t = new CompoundTag(); writePerson(t); townHall.add(t); }
        super.die(s);
    }

    // ---- the adapter ----

    static final class Adapter implements UnitAdapter<Mercenary>, PersistentIdentity<Mercenary> {
        @Override public boolean eligible(Mercenary m) { return m.owner != null; }
        @Override public UUID owner(Mercenary m) { return m.owner; }
        @Override public UnitTicket read(Mercenary m) { return m.ticket; }
        @Override public void write(Mercenary m, UnitTicket t) { m.ticket = t; }
        @Override public void refused(Mercenary m, Refusal why) { m.refused = why; }
        @Override public OrderStatus offer(Mercenary m, MilitaryOrder o) { m.military = o; return OrderStatus.ACTIVE; }
        @Override public OrderStatus check(Mercenary m, MilitaryOrder o) { return m.military == o ? OrderStatus.ACTIVE : OrderStatus.failed(Component.literal("other order")); }
        @Override public void release(Mercenary m, Release why) { m.military = null; m.getNavigation().stop(); }
        @Override public Fate fate(Mercenary m, Entity.RemovalReason why) { return why == Entity.RemovalReason.KILLED ? Fate.PERMANENTLY_DEAD : Fate.UNKNOWN; }
    }

    /** What Bannerhost would do around the ledger, as small as the tests allow. */
    static final class Roster {
        static final Adapter ADAPT = new Adapter();
        static UnitLedger ledger = fresh();
        static final Map<UnitLedger.Key, Mercenary> bodies = new HashMap<>();
        /** Refused for now, asked again. */
        static final Set<Mercenary> uncertain = new LinkedHashSet<>();
        /** Left their bodies in this tick. If one is still up in the next, it was called off. */
        private static final Map<Mercenary, Long> leaving = new HashMap<>();
        /** Squads that somebody lent: owner, number, to whom. */
        static final Set<List<Object>> lent = new HashSet<>();
        /** Off for all tests of Bannerhost itself. */
        static boolean on;
        private Roster() {}

        static UnitLedger fresh() { var l = new UnitLedger(); l.adapters.add(ADAPTER); return l; }
        static void reset() { ledger = fresh(); bodies.clear(); uncertain.clear(); leaving.clear(); lent.clear(); arriving.clear(); on = true; townHall = null; reuseEntityId = false; }
        /** A start of the server: only what was written is known. */
        static void restart(CompoundTag file) { ledger = UnitLedger.load(file); ledger.adapters.add(ADAPTER); bodies.clear(); uncertain.clear(); leaving.clear(); }

        static UnitLedger.Key key(Mercenary m) { return m.ticket == null ? null : new UnitLedger.Key(ADAPTER, m.ticket.unitId()); }
        static UnitLedger.Entry entry(Mercenary m) { return ledger.entries.get(key(m)); }
        static GlobalPos place(Entity e) { return GlobalPos.of(e.level().dimension(), e.blockPosition()); }
        static boolean commanded(Mercenary m) { return m.ticket != null && bodies.get(key(m)) == m && ledger.live.containsKey(key(m)); }

        @Nullable static Refusal enlist(Mercenary m, int squad) {
            if (!ADAPT.eligible(m)) return Refusal.NOT_ELIGIBLE;
            var a = ledger.enlist(ADAPTER, ADAPT.read(m), m.getUUID(), m.owner, place(m)); take(m, a);
            if (a.refusal() == null) entry(m).squad = squad;
            return a.refusal();
        }
        private static void take(Mercenary m, UnitLedger.Answer a) {
            if (a.refusal() != null) { ADAPT.refused(m, a.refusal()); if (a.refusal() == Refusal.UNCERTAIN) uncertain.add(m); return; }
            ADAPT.write(m, a.ticket()); m.refused = null; bodies.put(key(m), m);
            var o = entry(m).order; if (o != null) ADAPT.offer(m, guard(m, BlockPosTag.read(o)));
        }
        static MilitaryOrder guard(Mercenary m, net.minecraft.core.BlockPos p) { return new MilitaryOrder(UUID.randomUUID(), MilitaryOrder.GUARD, MilitaryOrder.Urgency.COMMAND, m.owner, null, GlobalPos.of(m.level().dimension(), p), null); }
        /** @return whether this player may */
        static boolean order(Mercenary m, UUID by, net.minecraft.core.BlockPos to) {
            if (!commanded(m)) return false;
            var e = entry(m);
            if (!ADAPT.mayCommand(m, by, e.squad > 0 && lent.contains(List.of(e.owner, e.squad, by)))) return false;
            e.order = BlockPosTag.write(to); return ADAPT.offer(m, guard(m, to)).state() == OrderStatus.State.ACTIVE;
        }
        static void suspend(Mercenary m, Suspension why) {
            if (!on || !commanded(m)) return;
            var t = ledger.suspend(key(m), why, m.level().getGameTime()); ADAPT.write(m, t); bodies.remove(key(m)); ADAPT.release(m, Release.NO_ORDER); leaving.put(m, m.level().getGameTime());
        }
        static void ownerChanged(Mercenary m) { if (commanded(m) && ledger.owner(key(m), m.owner)) ADAPT.release(m, Release.NEW_OWNER); }

        @SubscribeEvent public static void joined(EntityJoinLevelEvent e) {
            if (!on || e.getLevel().isClientSide || !(e.getEntity() instanceof Mercenary m) || m.ticket == null || !ledger.adapters.contains(ADAPTER)) return;
            arriving.add(m); // Minecraft may still refuse him after this event, if somebody with his entity id is there
        }
        private static final List<Mercenary> arriving = new ArrayList<>();
        private static void arrive() {
            var all = List.copyOf(arriving); arriving.clear();
            for (var m : all) if (((ServerLevel) m.level()).getEntity(m.getUUID()) == m) { var a = ledger.claim(ADAPTER, m.ticket, m.getUUID(), m.owner, place(m)); if (a != null) take(m, a); }
        }
        @SubscribeEvent public static void left(EntityLeaveLevelEvent e) {
            if (!on || e.getLevel().isClientSide || !(e.getEntity() instanceof Mercenary m)) return;
            uncertain.remove(m); if (!commanded(m)) return;
            var why = m.getRemovalReason(); var k = key(m); bodies.remove(k);
            if (why == null || why.shouldSave() || why == Entity.RemovalReason.CHANGED_DIMENSION) ledger.asleep(k, m.getUUID(), place(m)); else ledger.removed(k, m.getUUID(), ADAPT.fate(m, why));
        }
        @SubscribeEvent public static void tick(ServerTickEvent.Post e) {
            if (!on) return;
            arrive();
            for (var i = leaving.entrySet().iterator(); i.hasNext(); ) {
                var x = i.next(); var m = x.getKey(); if (m.level().getGameTime() <= x.getValue()) continue;
                i.remove();
                if (m.isAlive() && !m.isRemoved()) { var a = ledger.claim(ADAPTER, m.ticket, m.getUUID(), m.owner, place(m)); if (a != null) take(m, a); }
            }
            if (e.getServer().getTickCount() % 20 != 0) return;
            for (var x : ledger.entries.values()) {
                if (x.state != UnitState.UNLOADED || x.place == null) continue;
                var l = e.getServer().getLevel(x.place.dimension());
                // Only looks where somebody is awake anyway.
                if (l != null && l.areEntitiesLoaded(net.minecraft.world.level.ChunkPos.asLong(x.place.pos())) && l.isPositionEntityTicking(x.place.pos()) && l.getEntity(x.body) == null) ledger.missing(x.key);
            }
            for (var m : List.copyOf(uncertain)) { uncertain.remove(m); if (m.isAlive() && !m.isRemoved()) { var a = ledger.claim(ADAPTER, m.ticket, m.getUUID(), m.owner, place(m)); if (a != null) take(m, a); } }
        }
    }
    static final class BlockPosTag {
        static CompoundTag write(net.minecraft.core.BlockPos p) { var t = new CompoundTag(); t.putLong("Pos", p.asLong()); return t; }
        static net.minecraft.core.BlockPos read(CompoundTag t) { return net.minecraft.core.BlockPos.of(t.getLong("Pos")); }
    }
}
