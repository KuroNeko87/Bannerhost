// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.soldier;

import com.kuroneko87.bannerhost.combat.Wielding;
import com.kuroneko87.bannerhost.Bannerhost;
import net.minecraft.server.level.ServerLevel;
import com.kuroneko87.bannerhost.allegiance.Allegiance;
import com.kuroneko87.bannerhost.allegiance.Stance;
import com.kuroneko87.bannerhost.allegiance.Standing;
import com.kuroneko87.bannerhost.combat.*;
import com.kuroneko87.bannerhost.Config;
import com.kuroneko87.bannerhost.compat.CompatManager;
import com.kuroneko87.bannerhost.host.HostStore;
import com.kuroneko87.bannerhost.host.Member;
import com.kuroneko87.bannerhost.host.Order;
import com.kuroneko87.bannerhost.menu.SoldierMenu;
import com.kuroneko87.bannerhost.military.ClassRegistry;
import com.kuroneko87.bannerhost.military.Rank;
import com.kuroneko87.bannerhost.military.SoldierClass;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.monster.MagmaCube;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.registries.BuiltInRegistries;
import javax.annotation.Nullable;

import java.util.*;

/**
 * The only soldier entity type. Class, side, gear and history are data.
 * Deliberately not an OwnableEntity: other mods would then judge it as somebody's pet.
 */
public class Soldier extends PathfinderMob implements Member {
    private static final ResourceLocation CLASS_BONUS = Bannerhost.id("class_bonus");

    public UUID soldierId = UUID.randomUUID();
    /** While the soldier is loaded this is the roster's own object. */
    public Standing standing = new Standing();
    public Order order = Order.FREE;
    /** Recent purchases this body has received, to compare with the journal after a crash. */
    public final Set<UUID> purchases = new LinkedHashSet<>();
    public final ActionController controller = new ActionController(this);
    public final SimpleContainer pack = new SimpleContainer(9);
    @Nullable public Container squadSupply;

    /** What the soldier has earned. Never changed because a mod went missing. */
    private ResourceLocation intendedClass = ClassRegistry.DEFAULT;
    /** What it can currently act as. Recomputed, never saved. */
    private ResourceLocation activeClass = ClassRegistry.DEFAULT;
    private int classGeneration = -1;
    /** His health as it was written, for the first moments after loading. -1 afterwards. */
    private float savedHealth = -1;
    public int experience;
    /** All he has ever learned. Promotions do not spend it, and it alone decides his rank. */
    public int service;
    public final Morale morale = new Morale(this);
    public Rank rank() { return Rank.of(service); }

    /** Gear whose mod is missing, kept as raw data and written back unchanged. */
    private final Map<String, ListTag> quarantine = new HashMap<>();
    private final List<CompoundTag> lost = new ArrayList<>();
    private boolean admitted;
    private long lastFight;
    /** The one player who has the equipment screen open. */
    @Nullable public Player viewer;
    /** What the soldier is casting, for clients. Empty when idle. Only the spell module knows the format. */
    private static final EntityDataAccessor<String> CAST = SynchedEntityData.defineId(Soldier.class, EntityDataSerializers.STRING);

    /** Which skin it wears, -1 until chosen. */
    private static final EntityDataAccessor<Integer> LOOK = SynchedEntityData.defineId(Soldier.class, EntityDataSerializers.INT);

    private final Map<UUID, Long> provokers = new HashMap<>();
    private int stunnedUntil;

    /**
     * How a soldier is written. 1: until 0.5. 2: service and morale, from 0.6. 3: trinkets, from 0.9.
     * Whoever changes what is written raises this, reads the older ones as well, and adds a world of the last release to the tests.
     */
    public static final int FORMAT = 3;

    public Soldier(EntityType<? extends Soldier> type, Level level) {
        super(type, level);
        for (var slot : EquipmentSlot.values()) setDropChance(slot, 2.0F); // always dropped, never damaged on drop
        setPersistenceRequired();
    }

    /** Same bases as a player, so weapon and armour numbers mean the same thing on both. */
    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 1).add(Attributes.ATTACK_SPEED, 4).add(Attributes.FOLLOW_RANGE, 24)
                .add(Attributes.ENTITY_INTERACTION_RANGE, 3).add(Attributes.STEP_HEIGHT, 1);
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { super.defineSynchedData(b); b.define(CAST, ""); b.define(LOOK, -1); }
    public int look() { return Math.floorMod(entityData.get(LOOK), Names.LOOKS); }
    public void setLook(int look) { entityData.set(LOOK, look); }
    public String castInfo() { return entityData.get(CAST); }
    public void setCastInfo(String info) { entityData.set(CAST, info); }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new FightGoal());
        goalSelector.addGoal(1, new RoundGoal());
        goalSelector.addGoal(1, new FleeGoal());
        goalSelector.addGoal(2, new StandbyGoal());
        goalSelector.addGoal(3, new RankGoal());
        goalSelector.addGoal(4, new FollowGoal());
        goalSelector.addGoal(5, new PostGoal());
    }

    // ---- class ----

    public ResourceLocation intendedClass() { return intendedClass; }
    public ResourceLocation activeClass() { return activeClass; }

    public void setIntendedClass(ResourceLocation id) { intendedClass = id; refreshClass(); }

    public void refreshClass() {
        classGeneration = ClassRegistry.generation();
        activeClass = ClassRegistry.resolve(intendedClass);
        SoldierClass c = ClassRegistry.get(activeClass);
        float share = getHealth() / getMaxHealth();
        for (var a : BuiltInRegistries.ATTRIBUTE.holders().toList()) {
            var i = getAttribute(a);
            if (i != null) i.removeModifier(CLASS_BONUS);
        }
        c.attributes().forEach((id, bonus) -> {
            var i = BuiltInRegistries.ATTRIBUTE.getHolder(id).map(this::getAttribute).orElse(null);
            if (i != null) i.addTransientModifier(new AttributeModifier(CLASS_BONUS, bonus, AttributeModifier.Operation.ADD_VALUE));
        });
        // What his class and his trinkets add is not saved. Until it is there again, his saved health counts and not a share of too small a whole.
        setHealth(savedHealth >= 0 ? savedHealth : getMaxHealth() * share);
        var list = new ArrayList<CombatAction>();
        list.add(new MeleeAction());
        list.add(new BowAction());
        if (!c.spells().isEmpty() && CompatManager.spells() != null) list.addAll(CompatManager.spells().actionsFor(this, c));
        controller.setActions(list);
    }

    // ---- ticking ----

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (classGeneration != ClassRegistry.generation()) refreshClass();
        if (tickCount == 5) wearAgain();
        if (savedHealth >= 0 && tickCount >= 6) { if (isAlive() && hurtTime == 0 && getHealth() < savedHealth) setHealth(savedHealth); savedHealth = -1; }
        // Empty-handed, because his weapon broke or he never took it up: he draws what he carries.
        if (getMainHandItem().isEmpty() && getTarget() != null && tickCount % 20 == 0) equipFromPack();
        morale.tick();
        if (morale.fleeing()) { if (!morale.atBay() && getTarget() == null && cornered()) morale.bay(); else if (!morale.atBay() && getTarget() != null) setTarget(null); }
        if (breakingOff && (arrived() || cornered())) breakingOff = false;
        if (round != null && (!roundFoe.isAlive() || cornered())) { var foe = roundFoe; round = null; if (foe.isAlive()) attack(foe); }
        if (covering() && tickCount % 5 == 0 && covered()) breakOff();
        var t = getTarget();
        if (t != null && !keeps(t)) setTarget(null);
        if (getTarget() == null && (tickCount + getId()) % 5 == 0) chooseTarget();
        if (getTarget() != null) lastFight = level().getGameTime();
        else if (Config.HEAL_OUT_OF_COMBAT.get() && tickCount % 60 == 0 && level().getGameTime() - lastFight > 400) heal(1);
        if (tickCount % 100 == 0) refuseModifiers();
        controller.tick(getTarget());
    }

    @Override
    public void tick() {
        if (!level().isClientSide && !admitted) {
            var host = HostStore.get();
            if (host != null && !host.admit(this)) { discard(); return; }
            admitted = true;
            if (entityData.get(LOOK) < 0) setLook(Names.lookFor(getName().getString(), soldierId.hashCode()));
            refuseModifiers();
        }
        super.tick();
    }

    @Override
    public void remove(RemovalReason why) {
        if (!level().isClientSide && admitted && HostStore.get() != null) HostStore.get().left(this, why);
        super.remove(why);
    }

    // ---- targets ----

    /** Which kind of place this soldier takes at a target. */
    public Engagement.Kind fightsAs() {
        if (BowAction.shoots(getMainHandItem())) return Engagement.Kind.RANGED;
        return CompatManager.has("spell_casting") && ClassRegistry.get(activeClass).spells().stream().anyMatch(x -> x.use().equals("attack") && x.keepDistance()) ? Engagement.Kind.MAGIC : Engagement.Kind.MELEE;
    }

    /** An enemy he sees but finds no place at, or null. */
    @Nullable private LivingEntity waitingFor;
    @Nullable public LivingEntity waitingFor() { return waitingFor; }
    /** Where he waits meanwhile. A formation can put its own answer here. */
    public Standby.Positions standby = Standby.RING;
    /** Enemies he could not get to, and until when he leaves them alone. */
    private final Map<LivingEntity, Long> unreachable = new WeakHashMap<>();

    private void chooseTarget() {
        double range = getAttributeValue(Attributes.FOLLOW_RANGE);
        long now = level().getGameTime();
        waitingFor = null;
        if (breakingOff || round != null || running()) return;
        if (focus != null && (!focus.isAlive() || focus.level() != level() || distanceToSqr(focus) > 96 * 96 || !Allegiance.mayHarm(this, focus))) focus = null;
        if (focus != null && canAttack(focus) && unreachable.getOrDefault(focus, 0L) < now) {
            if (Engagement.hasRoom(focus, this)) { setTarget(focus); return; }
            waitingFor = focus;
        }
        record Seen(LivingEntity e, double cost) {}
        var near = new ArrayList<Seen>();
        for (var e : EnemyScan.around(this, 32))
            if (e != this && e.isAlive() && e.level() == level() && distanceToSqr(e) < range * range && Allegiance.stance(this, e) == Stance.ENEMY && canAttack(e) && !Allegiance.vetoed(this, e) && inLeash(e) && unreachable.getOrDefault(e, 0L) < now) near.add(new Seen(e, distanceTo(e) - help(e)));
        near.sort(Comparator.comparingDouble(Seen::cost));
        int looked = 0;
        for (var x : near) {
            if (++looked > 16) return;
            boolean room = Engagement.hasRoom(x.e, this);
            if (!room && waitingFor != null || !getSensing().hasLineOfSight(x.e)) continue;
            if (!room) { waitingFor = x.e; continue; }
            waitingFor = null;
            setTarget(x.e);
            return;
        }
    }

    /** An enemy that presses a comrade counts as nearer than it is, most of all when the comrade is badly hurt. */
    private double help(LivingEntity e) {
        var ally = e instanceof Mob m ? m.getTarget() : null;
        if (ally == null || ally == this || Allegiance.stance(this, ally) != Stance.ALLY) return 0;
        // Whoever shoots gives covering fire first of all.
        return (ally.getHealth() < ally.getMaxHealth() / 2 ? 8 : 4) * (fightsAs() == Engagement.Kind.MELEE ? 1 : 2);
    }

    // ---- who may do what with him ----

    private boolean granted(UUID player, int right) { var host = HostStore.get(); var q = host == null ? null : host.squadOf(this); return q != null && q.grants(player, right); }
    public boolean mayOrder(UUID player) { return standing.mayCommand(player) || granted(player, com.kuroneko87.bannerhost.host.Squad.ORDERS); }
    public boolean mayEquip(UUID player) { return standing.mayCommand(player) || granted(player, com.kuroneko87.bannerhost.host.Squad.GEAR); }
    public boolean mayPromote(UUID player) { return player.equals(standing.owner) || granted(player, com.kuroneko87.bannerhost.host.Squad.PROMOTE); }

    /** Whether his orders let him stand there. */
    public boolean mayGo(Vec3 at) {
        if (focus != null) return focus.distanceToSqr(at) < 256;
        if (morale.avoids(at) && distanceToSqr(at) > 36) return false;
        if (covering()) return distanceToSqr(at) < 32 * 32;
        if (holding && slot != null) { double r = controller.preferredDistance() + (fightsAs() == Engagement.Kind.MELEE ? 2 : 0); return slot.distanceToSqr(at) < r * r; }
        double leash = Config.LEASH.get();
        return switch (order.kind()) {
            case FREE -> true;
            case GUARD -> !here() || order.pos().distToCenterSqr(at) < leash * leash;
            case FOLLOW -> { var p = level().getPlayerByUUID(order.leader()); yield (p != null ? p.position() : leaderPos != null ? leaderPos : position()).distanceToSqr(at) < leash * leash; }
        };
    }

    @Override
    public void setTarget(@Nullable LivingEntity e) {
        if ((breakingOff || round != null || running()) && e != null) return;
        super.setTarget(e);
        if (getTarget() != null) { waitingFor = null; Engagement.join(getTarget(), this); }
    }

    private boolean keeps(LivingEntity e) {
        double range = getAttributeValue(Attributes.FOLLOW_RANGE) * 1.5;
        return e.isAlive() && e.level() == level() && (e == focus || distanceToSqr(e) < range * range) && Allegiance.mayHarm(this, e) && canAttack(e) && inLeash(e);
    }

    /** Under orders a soldier does not chase enemies across the map. */
    private boolean inLeash(LivingEntity e) { return e == focus || mayGo(e.position()); }
    /** Where he last saw the player he follows. */
    @Nullable public Vec3 leaderPos;

    /** Nobody walks into another dimension by accident. Followers are taken there by Travel. */
    @Override public boolean canChangeDimensions(Level from, Level to) { return false; }

    /** A post in another dimension cannot be walked to, so the soldier stays where it is. */
    private boolean here() { return order.dimension() == null || order.dimension().equals(level().dimension().location().toString()); }

    public void guardHere() { command(Order.guard(level().dimension().location().toString(), blockPosition())); }
    public void command(Order o) {
        if (focus != null) { provokers.remove(focus.getUUID()); if (getTarget() == focus) setTarget(null); focus = null; }
        breakingOff = false; round = null; coverUntil = 0;
        morale.dare();
        leaveRanks();
        var host = HostStore.get();
        var e = host == null ? null : host.entry(soldierId);
        if (e != null) host.order(e, o); else order = o;
        getNavigation().stop();
    }

    // ---- squad ----

    /** His place in the formation, or null when he is not in the ranks. */
    @Nullable private Vec3 slot;
    private double frontX, frontZ;
    private boolean holding;
    /** An enemy he has been told to attack. */
    @Nullable private LivingEntity focus;
    private long outOfRanks;

    @Nullable public Vec3 slot() { return slot; }
    @Nullable public LivingEntity focus() { return focus; }
    public void takeRank(Vec3 at, double fx, double fz, boolean hold) { slot = at; frontX = fx; frontZ = fz; holding = hold; }
    public void leaveRanks() { slot = null; holding = false; }
    private boolean ranked() { return slot != null && !morale.avoids(slot) && !morale.fleeing() && !covering() && round == null && level().getGameTime() >= outOfRanks; }

    /** His courage is gone. Whatever he was told has to wait. */
    private boolean running() { return morale.fleeing() && !morale.atBay(); }
    void dropEverything() {
        controller.interrupt(CombatAction.Interruption.ORDER);
        focus = null; waitingFor = null; round = null; coverUntil = 0; breakingOff = false; setTarget(null);
        checkedAt = level().getGameTime(); checked = position();
    }

    /** He leaves the fight and looks at no enemy until he is where his order wants him. */
    private boolean breakingOff;
    private long brokeOffAt, checkedAt;
    @Nullable private Vec3 checked;
    public boolean breakingOff() { return breakingOff; }
    /** Comes after the order that says where to. */
    public void breakOff() {
        if (morale.fleeing()) return;
        controller.interrupt(CombatAction.Interruption.ORDER);
        focus = null; waitingFor = null; setTarget(null); round = null; coverUntil = 0;
        breakingOff = true; brokeOffAt = checkedAt = level().getGameTime(); checked = position();
    }
    private boolean arrived() {
        long now = level().getGameTime();
        if (now - brokeOffAt < 10) return false; // the squad gives out the places first
        if (now - brokeOffAt > 1200) return true;
        if (slot != null) return slot.distanceToSqr(position()) < 4;
        return switch (order.kind()) {
            case FREE -> true;
            case GUARD -> !here() || order.pos().distToCenterSqr(position()) < 9;
            case FOLLOW -> { var p = level().getPlayerByUUID(order.leader()); yield p == null || distanceToSqr(p) < 36; }
        };
    }
    /** Whoever has been hit and gets no further turns round and defends himself. */
    private boolean cornered() {
        long now = level().getGameTime();
        if (now - checkedAt < 30) return false;
        boolean stuck = checked != null && checked.distanceToSqr(position()) < 1;
        checked = position(); checkedAt = now;
        return stuck && getLastHurtByMob() != null && tickCount - getLastHurtByMobTimestamp() < 40;
    }

    /** He stays and shoots while his comrades fall back. */
    private long coverUntil;
    private List<? extends Member> comrades = List.of();
    private Vec3 refuge = Vec3.ZERO;
    private int shotsBefore;
    private int shots() { for (var a : controller.actions()) if (a instanceof BowAction b) return b.shots; return 0; }
    public boolean covering() { return coverUntil > 0; }
    /** Comes after the order that says where to. */
    @Override public void cover(List<? extends Member> whom, Vec3 to) {
        if (morale.fleeing()) return;
        focus = null; coverUntil = level().getGameTime() + Config.COVER.get() * 20L; comrades = whom; refuge = to; shotsBefore = shots();
        getNavigation().stop();
    }
    /** Time to go himself: the others are well behind him, an enemy is upon him, or he has waited long enough. */
    private boolean covered() {
        if (level().getGameTime() >= coverUntil) return true;
        if (EnemyScan.around(this, 8).stream().anyMatch(e -> e != this && e.isAlive() && distanceToSqr(e) < 36 && Allegiance.stance(this, e) == Stance.ENEMY)) return true;
        // At least one arrow each.
        if (controller.current() != null || getTarget() != null && fightsAs() == Engagement.Kind.RANGED && shots() == shotsBefore) return false;
        double mine = Math.max(3, Math.sqrt(distanceToSqr(refuge)) - 6);
        return comrades.stream().noneMatch(s -> s.isAlive() && s.breakingOff() && s.level() == level() && Math.sqrt(s.distanceToSqr(refuge)) > mine);
    }

    /** On his way round an enemy, whom he attacks when his squad is in position. */
    @Nullable private Vec3 round;
    @Nullable private LivingEntity roundFoe;
    @Nullable public Vec3 goingRound() { return round; }
    @Nullable public LivingEntity goingRoundWhom() { return round == null ? null : roundFoe; }
    public void goRound(LivingEntity foe, Vec3 by) {
        if (foe == this || !canAttack(foe) || morale.fleeing()) return;
        if (round == null) {
            controller.interrupt(CombatAction.Interruption.ORDER);
            breakingOff = false; coverUntil = 0; focus = null; waitingFor = null; setTarget(null);
            checkedAt = level().getGameTime(); checked = position();
        }
        round = by; roundFoe = foe;
    }

    // ---- one of an army ----

    @Override public UUID memberId() { return soldierId; }
    @Override public Standing standing() { return standing; }
    @Override public Order order() { return order; }
    @Override public boolean fleeing() { return morale.fleeing(); }
    @Override public boolean afraid() { return morale.afraid(); }
    @Override public void takeHeart() { morale.rally(); }
    @Override public void feel(com.kuroneko87.bannerhost.api.unit.MoraleMember.Occasion what, float by) { morale.change(by); }
    @Override public int row() {
        return switch (fightsAs()) {
            case RANGED -> ARCHERS;
            case MAGIC -> CASTERS;
            case MELEE -> healsOnly() ? CASTERS : WeaponProfiles.of(getMainHandItem(), this).range() >= Engagement.LONG ? LONG : getOffhandItem().getItem() instanceof net.minecraft.world.item.ShieldItem ? SHIELDS : CLOSE;
        };
    }

    public void attack(LivingEntity e) {
        if (e == this || !canAttack(e) || morale.fleeing()) return;
        breakingOff = false; round = null; coverUntil = 0;
        focus = e;
        unreachable.remove(e);
        // A calm monster becomes his enemy by this order.
        if (Allegiance.stance(this, e) != Stance.ENEMY) provokers.put(e.getUUID(), level().getGameTime() + 6000);
        if (getTarget() != e) setTarget(null);
    }

    /** Has spells, but none to attack with. */
    public boolean healsOnly() { var x = ClassRegistry.get(activeClass).spells(); return CompatManager.has("spell_casting") && !x.isEmpty() && x.stream().noneMatch(y -> y.use().equals("attack")); }

    // ---- service ----

    /** What he has learned from each enemy lately. Hitting the same tough one for ever teaches nothing new. */
    private final Map<UUID, Integer> learned = new LinkedHashMap<>() { @Override protected boolean removeEldestEntry(Map.Entry<UUID, Integer> e) { return size() > 64; } };
    public void learnFrom(LivingEntity e, int amount) {
        int most = Config.FROM_ONE.get();
        if (most > 0) {
            int had = learned.getOrDefault(e.getUUID(), 0);
            amount = Math.min(amount, Math.max(1, Math.round(most * Morale.weight(e))) - had);
            if (amount <= 0) return;
            learned.put(e.getUUID(), had + amount);
        }
        gainExperience(amount);
    }
    public void gainExperience(int amount) {
        var before = Rank.idFor(service);
        experience = Math.min(1_000_000, experience + amount); service = Math.min(1_000_000, service + amount);
        var now = Rank.idFor(service);
        if (now == null || now.equals(before)) return;
        playSound(net.minecraft.sounds.SoundEvents.PLAYER_LEVELUP, 0.6F, 1.2F);
        var p = standing.owner == null || getServer() == null ? null : getServer().getPlayerList().getPlayer(standing.owner);
        if (p != null) p.sendSystemMessage(net.minecraft.network.chat.Component.translatable("bannerhost.rank.reached", getName(), Rank.title(intendedClass, service)));
    }

    /** Puts an item into the pack, or on the ground when the pack is full. */
    public void receive(ItemStack stack) { var rest = pack.addItem(stack.copy()); if (!rest.isEmpty()) spawnAtLocation(rest); }

    /** Fills empty slots from the pack with what the class may use. */
    public void equipFromPack() {
        var c = ClassRegistry.get(activeClass);
        for (int i = 0; i < pack.getContainerSize(); i++) {
            var x = pack.getItem(i);
            if (x.isEmpty()) continue;
            var slot = getEquipmentSlotForItem(x);
            boolean weapon = Wielding.isWeapon(x);
            // A second weapon goes into the other hand only for classes that have a rule for that hand.
            if (slot == EquipmentSlot.MAINHAND && weapon && !getMainHandItem().isEmpty() && c.equipment().containsKey("offhand")) slot = EquipmentSlot.OFFHAND;
            if (slot == EquipmentSlot.MAINHAND && !weapon && !BowAction.shoots(x) || !getItemBySlot(slot).isEmpty() || !c.allows(slot, x)) continue;
            setItemSlot(slot, pack.removeItem(i, 1));
        }
    }

    /** Takes one matching item back, wherever the soldier carries it. */
    public void surrender(ItemStack stack) {
        for (var slot : EquipmentSlot.values()) if (ItemStack.isSameItem(getItemBySlot(slot), stack)) { setItemSlot(slot, ItemStack.EMPTY); return; }
        for (int i = 0; i < pack.getContainerSize(); i++) if (ItemStack.isSameItem(pack.getItem(i), stack)) { pack.removeItem(i, 1); return; }
    }

    /** Gear the current class may not use goes into the pack. */
    public void stowForbiddenGear() {
        var c = ClassRegistry.get(activeClass);
        for (var slot : EquipmentSlot.values()) { var i = getItemBySlot(slot); if (!c.allows(slot, i)) { setItemSlot(slot, ItemStack.EMPTY); receive(i); } }
    }

    /** Lasting bonuses from other mods that would make a soldier's strength depend on where it has been. */
    private void refuseModifiers() {
        var refused = Config.REFUSED_MODIFIERS.get();
        if (refused.isEmpty()) return;
        float share = getHealth() / getMaxHealth(); boolean any = false;
        for (var a : BuiltInRegistries.ATTRIBUTE.holders().toList()) {
            var i = getAttribute(a);
            if (i == null) continue;
            for (var m : List.copyOf(i.getModifiers())) if (refused.stream().anyMatch(m.id().toString()::startsWith)) { i.removeModifier(m); any = true; }
        }
        if (any) setHealth(getMaxHealth() * share);
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel l, DamageSource source, boolean player) {
        super.dropCustomDeathLoot(l, source, player);
        for (var i : pack.removeAllItems()) spawnAtLocation(i);
    }

    /** Who is outlined for the player at this computer. Set by the client. */
    public static java.util.function.Predicate<Soldier> marked = s -> false;
    @Override public boolean isCurrentlyGlowing() { return super.isCurrentlyGlowing() || level().isClientSide && marked.test(this); }

    @Override
    protected InteractionResult mobInteract(Player p, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (p.isSecondaryUseActive()) {
            // Sneaking and holding food: a meal.
            var meal = p.getItemInHand(hand);
            if (meal.getFoodProperties(this) == null) return InteractionResult.PASS;
            if (level().isClientSide) return InteractionResult.CONSUME;
            if (!mayEquip(p.getUUID()) || !morale.eat(meal)) return InteractionResult.CONSUME;
            var rest = meal.getFoodProperties(this).usingConvertsTo().map(ItemStack::copy).orElse(ItemStack.EMPTY);
            meal.consume(1, p);
            if (!rest.isEmpty() && !p.hasInfiniteMaterials() && !p.getInventory().add(rest)) p.drop(rest, false);
            return InteractionResult.CONSUME;
        }
        if (level().isClientSide) return InteractionResult.CONSUME;
        if (!mayOrder(p.getUUID()) && !mayEquip(p.getUUID())) return InteractionResult.PASS;
        if (com.kuroneko87.bannerhost.host.Command.holdsHorn(p) && mayOrder(p.getUUID())) {
            boolean now = com.kuroneko87.bannerhost.host.Command.pick((ServerPlayer) p, this);
            p.displayClientMessage(net.minecraft.network.chat.Component.translatable(now ? "bannerhost.horn.picked" : "bannerhost.horn.unpicked", getName(), com.kuroneko87.bannerhost.host.Command.picked((ServerPlayer) p)), true);
            return InteractionResult.CONSUME;
        }
        if (mayEquip(p.getUUID())) SoldierMenu.open((ServerPlayer) p, this);
        return InteractionResult.CONSUME;
    }

    public void onHurtBy(@Nullable Entity by, float amount) {
        if (by instanceof LivingEntity l && by != this && Allegiance.stance(this, by) != Stance.ALLY) {
            provokers.put(by.getUUID(), level().getGameTime() + 600);
            lastFight = level().getGameTime();
            if (getTarget() == null) setTarget(l);
        }
        if (amount >= getMaxHealth() * 0.2F) controller.interrupt(CombatAction.Interruption.HEAVY_HIT);
    }

    public boolean isProvokedBy(@Nullable Entity e) {
        Long until = e == null ? null : provokers.get(e.getUUID());
        return until != null && until > level().getGameTime();
    }

    public void stun(int ticks) { stunnedUntil = Math.max(stunnedUntil, tickCount + ticks); }
    public boolean isStunned() { return tickCount < stunnedUntil; }

    /** Exchanges the hand items inside one tick, before anybody can observe it. */
    public void swapHandsSilently(ItemStack main, ItemStack off) {
        setItemSlot(EquipmentSlot.MAINHAND, main);
        setItemSlot(EquipmentSlot.OFFHAND, off);
    }

    /** Slimes hurt only players and iron golems by touch. One that hunts a soldier hurts him the same way. */
    @Override
    public void push(Entity e) {
        super.push(e);
        if (level().isClientSide || !(e instanceof Slime slime) || slime.getTarget() != this || !slime.isEffectiveAi() || slime.isTiny() && !(slime instanceof MagmaCube)) return;
        double reach = 0.6 * slime.getSize();
        if (slime.isAlive() && distanceToSqr(slime) < reach * reach && slime.hasLineOfSight(this))
            hurt(damageSources().mobAttack(slime), (float) slime.getAttributeValue(Attributes.ATTACK_DAMAGE) + (slime instanceof MagmaCube ? 2 : 0));
    }

    @Override public boolean removeWhenFarAway(double d) { return false; }
    @Override protected boolean shouldDespawnInPeaceful() { return false; }

    // ---- saving ----

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("DataVersion", FORMAT);
        tag.putInt("Service", service); tag.putFloat("Morale", morale.carried());
        tag.putUUID("SoldierId", soldierId);
        tag.putString("Class", intendedClass.toString());
        tag.putInt("Experience", experience);
        if (entityData.get(LOOK) >= 0) tag.putInt("Look", entityData.get(LOOK));
        var st = new CompoundTag();
        standing.save(st);
        tag.put("Standing", st);
        tag.put("Pack", pack.createTag(registryAccess()));
        tag.put("Order", order.save());
        var bought = new ListTag();
        purchases.stream().skip(Math.max(0, purchases.size() - 16)).forEach(u -> bought.add(NbtUtils.createUUID(u)));
        tag.put("Purchases", bought);
        var gone = new ListTag();
        gone.addAll(lost);
        // Put the unknown items back exactly where they were, unless the slot is in use again.
        quarantine.forEach((key, raw) -> {
            var out = tag.getList(key, Tag.TAG_COMPOUND);
            for (int i = 0; i < raw.size() && i < out.size(); i++)
                if (!raw.getCompound(i).isEmpty()) { if (out.getCompound(i).isEmpty()) out.set(i, raw.getCompound(i).copy()); else gone.add(raw.getCompound(i).copy()); }
        });
        saveTrinkets(tag);
        tag.put("LostGear", gone); // unknown items whose slot has been filled again
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        quarantine.clear();
        for (var key : List.of("HandItems", "ArmorItems")) {
            var list = tag.getList(key, Tag.TAG_COMPOUND);
            var keep = new ListTag();
            boolean any = false;
            for (int i = 0; i < list.size(); i++) {
                var item = list.getCompound(i);
                boolean unknown = unreadable(item);
                keep.add(unknown ? item.copy() : new CompoundTag());
                any |= unknown;
            }
            if (any) quarantine.put(key, keep);
        }
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("SoldierId")) soldierId = tag.getUUID("SoldierId");
        if (tag.contains("Class")) intendedClass = ResourceLocation.parse(tag.getString("Class"));
        experience = tag.getInt("Experience");
        // Before version 2 nobody counted. He gets what he must have learned to become what he is.
        service = tag.contains("Service") ? tag.getInt("Service") : tag.contains("Class") ? Rank.past(intendedClass, experience) : 0;
        morale.carried(tag.contains("Morale") ? tag.getFloat("Morale") : rank().morale());
        if (tag.contains("Look")) setLook(tag.getInt("Look"));
        standing.load(tag.getCompound("Standing"));
        var packed = tag.getList("Pack", Tag.TAG_COMPOUND);
        pack.fromTag(packed, registryAccess());
        order = Order.load(tag.getCompound("Order"));
        purchases.clear();
        for (var x : tag.getList("Purchases", Tag.TAG_INT_ARRAY)) purchases.add(NbtUtils.loadUUID(x));
        lost.clear();
        for (var x : tag.getList("LostGear", Tag.TAG_COMPOUND)) {
            if (unreadable((CompoundTag) x)) { lost.add((CompoundTag) x); continue; }
            var rest = pack.addItem(ItemStack.parseOptional(registryAccess(), (CompoundTag) x));
            if (!rest.isEmpty()) lost.add((CompoundTag) rest.save(registryAccess())); // no room now, perhaps next time
        }
        for (var x : packed) if (unreadable((CompoundTag) x)) lost.add((CompoundTag) x.copy());
        loadTrinkets(tag);
        classGeneration = -1;
        savedHealth = tag.contains("Health") ? tag.getFloat("Health") : -1;
        if (!level().isClientSide) refreshClass();
    }

    /** An item of a mod that is not here, or one that carries something of such a mod. Minecraft would drop either without a word. */
    private boolean unreadable(CompoundTag item) { return item.contains("id") && ItemStack.parse(registryAccess(), item).filter(x -> !x.isEmpty()).isEmpty(); }

    /** What he wore when the mod for it went. Kept as it was until the mod is back. */
    private ListTag trinketsKept = new ListTag();
    private void saveTrinkets(CompoundTag tag) {
        var t = CompatManager.trinkets();
        if (t == null) { if (!trinketsKept.isEmpty()) { tag.put("Trinkets", trinketsKept.copy()); tag.putBoolean("TrinketsKept", true); } return; }
        var list = new ListTag(); var places = t.places(this);
        for (int i = 0; i < places.size(); i++) { var x = t.get(this, i); if (x.isEmpty()) continue; var e = new CompoundTag(); e.putString("Place", places.get(i)); e.put("Item", x.save(registryAccess())); list.add(e); }
        for (var x : trinketsKept) list.add(x.copy());
        if (!list.isEmpty()) tag.put("Trinkets", list);
        if (!trinketsKept.isEmpty()) tag.putBoolean("TrinketsKept", true);
    }
    private void loadTrinkets(CompoundTag tag) {
        trinketsKept = new ListTag();
        var list = tag.getList("Trinkets", Tag.TAG_COMPOUND);
        // With Curios installed but not in use here, it keeps them itself. Nothing may be in two places.
        if (CompatManager.trinkets() == null) { if (!net.neoforged.fml.ModList.get().isLoaded("curios")) trinketsKept = list.copy(); return; }
        if (tag.getBoolean("TrinketsKept")) trinketsKept = list.copy();
        else for (var x : list) { var item = ((CompoundTag) x).getCompound("Item"); if (unreadable(item)) lost.add(item.copy()); }
    }
    /** Curios is back: each thing goes where it was, or into the pack. */
    private void wearAgain() {
        var t = CompatManager.trinkets();
        if (t == null || trinketsKept.isEmpty()) return;
        var places = t.places(this);
        for (var x : trinketsKept) {
            var e = (CompoundTag) x; var raw = e.getCompound("Item");
            if (unreadable(raw)) { lost.add(raw.copy()); continue; }
            var item = ItemStack.parseOptional(registryAccess(), raw);
            for (int i = 0; i < places.size() && !item.isEmpty(); i++) if (places.get(i).equals(e.getString("Place")) && t.get(this, i).isEmpty() && t.fits(this, i, item)) { t.set(this, i, item); item = ItemStack.EMPTY; }
            var rest = item.isEmpty() ? item : pack.addItem(item);
            if (!rest.isEmpty()) spawnAtLocation(rest);
        }
        trinketsKept = new ListTag();
    }

    public boolean hasQuarantinedGear() { return !quarantine.isEmpty(); }

    // ---- goals ----

    /** Moves to a sensible distance. The controller does the fighting. */
    private final class FightGoal extends Goal {
        private int repath, stuck;
        FightGoal() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }
        @Override public boolean canUse() { return getTarget() != null && !isStunned(); }
        @Override public boolean requiresUpdateEveryTick() { return true; }
        @Override public void start() { repath = 0; stuck = 0; }
        @Override public void stop() { getNavigation().stop(); }
        @Override public void tick() {
            var t = getTarget();
            if (t == null) return;
            getLookControl().setLookAt(t, 30, 30);
            var c = controller.current();
            if (c != null && c.rooted()) { getNavigation().stop(); return; }
            double want = controller.preferredDistance();
            if (covering()) { getNavigation().stop(); return; }
            boolean kept = holding && slot != null && t != focus;
            if (MeleeAction.gap(Soldier.this, t) <= want && hasLineOfSight(t)) { if (!kept || slot.distanceToSqr(position()) < 9) getNavigation().stop(); stuck = 0; }
            // Whoever holds the line takes a step or two at most.
            else if (kept && (fightsAs() != Engagement.Kind.MELEE || slot.distanceToSqr(position()) > 6)) { if (--repath <= 0) { repath = 10; getNavigation().moveTo(slot.x, slot.y, slot.z, 1); } }
            else if (--repath <= 0) {
                repath = 10 + random.nextInt(6);
                getNavigation().moveTo(t, 1.1);
                var path = getNavigation().getPath();
                // Whoever cannot get to his enemy gives up the place to somebody who can.
                stuck = path == null || !path.canReach() ? stuck + 1 : 0;
                if (stuck >= 6) { unreachable.put(t, level().getGameTime() + 100); setTarget(null); }
            }
        }
    }

    /** Waits near an enemy whose places are all taken, ready to step in. Plans rarely and keeps to the plan. */
    private final class StandbyGoal extends Goal {
        @Nullable private BlockPos spot;
        @Nullable private LivingEntity enemy;
        private long again;
        StandbyGoal() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }
        @Override public boolean canUse() { return getTarget() == null && waitingFor != null && waitingFor.isAlive() && !covering() && !isStunned() && !(holding && ranked() && waitingFor != focus); }
        @Override public void start() { if (enemy != waitingFor) { spot = null; again = 0; } }
        @Override public void stop() { getNavigation().stop(); }
        @Override public void tick() {
            var e = waitingFor;
            if (e == null) return;
            getLookControl().setLookAt(e, 30, 30);
            long now = level().getGameTime();
            boolean moved = spot != null && e == enemy && spot.distToCenterSqr(e.position()) > (fightsAs() == Engagement.Kind.MELEE ? 64 : 256);
            if ((spot == null || e != enemy || moved || !mayGo(Vec3.atBottomCenterOf(spot))) && now >= again && Standby.mayPlan(level())) {
                enemy = e; spot = standby.place(Soldier.this, e); again = now + 40 + random.nextInt(20);
                if (spot != null && spot.distToCenterSqr(position()) > 2.25 && !getNavigation().moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, 1)) spot = null;
            }
        }
    }

    /** Keeps his place in the formation and looks where the squad looks. */
    private final class RankGoal extends Goal {
        private int repath, failed;
        RankGoal() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }
        @Override public boolean canUse() { return ranked() && getTarget() == null && !isStunned(); }
        @Override public boolean requiresUpdateEveryTick() { return true; }
        @Override public void start() { repath = 0; failed = 0; }
        @Override public void stop() { getNavigation().stop(); }
        @Override public void tick() {
            var to = slot;
            if (to == null) return;
            double dx = to.x - getX(), dz = to.z - getZ(), d = Math.sqrt(dx * dx + dz * dz);
            if ((d < 1.1 || d < 2.5 && getNavigation().isDone()) && Math.abs(to.y - getY()) < 0.6) {
                failed = 0;
                getNavigation().stop();
                if (d > 0.2) getMoveControl().setWantedPosition(to.x, to.y, to.z, d > 1 ? 1 : 0.7);
                else getLookControl().setLookAt(getX() + frontX * 8, getEyeY(), getZ() + frontZ * 8, 15, 30);
                return;
            }
            if (--repath > 0) return;
            repath = d > 12 ? 10 : 5;
            // The path leads to a block, so the last step is made without it.
            getNavigation().moveTo(to.x, to.y, to.z, (d > 5 ? 1.45 : d > 2 ? 1.25 : 1.05) * (1 + rank().cohesion() * 0.2));
            var path = getNavigation().getPath();
            failed = path == null || !path.canReach() ? failed + 1 : 0;
            if (failed >= 6) { failed = 0; outOfRanks = level().getGameTime() + Math.round(100 / (1 + rank().cohesion())); }
        }
    }

    private boolean busy() { return morale.fleeing() || covering() || round != null; }

    /** Runs to the rally point, to his leader, or just away. */
    private final class FleeGoal extends Goal {
        private int repath; @Nullable private Vec3 to;
        FleeGoal() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }
        @Override public boolean canUse() { return running() && !isStunned(); }
        @Override public void start() { repath = 0; to = null; }
        @Override public void stop() { getNavigation().stop(); }
        @Override public void tick() {
            if (--repath > 0 && !(getNavigation().isDone() && to != null && distanceToSqr(to) > 9)) return;
            repath = 15; to = morale.refuge();
            if (to != null && distanceToSqr(to) > 9) getNavigation().moveTo(to.x, to.y, to.z, 1.4);
        }
    }

    /** Goes round the enemy without looking at him. */
    private final class RoundGoal extends Goal {
        private int repath;
        RoundGoal() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }
        @Override public boolean canUse() { return round != null && !isStunned(); }
        @Override public void start() { repath = 0; }
        @Override public void stop() { getNavigation().stop(); }
        @Override public void tick() {
            if (round == null) return;
            if (distanceToSqr(round) < 4) { getNavigation().stop(); getLookControl().setLookAt(roundFoe, 30, 30); }
            else if (--repath <= 0) { repath = 5; getNavigation().moveTo(round.x, round.y, round.z, 1.35); }
        }
    }

    private final class PostGoal extends Goal {
        private int repath;
        PostGoal() { setFlags(EnumSet.of(Flag.MOVE)); }
        @Override public boolean canUse() { return order.kind() == Order.Kind.GUARD && !busy() && !ranked() && here() && !morale.avoids(order.pos().getCenter()) && getTarget() == null && order.pos().distToCenterSqr(position()) > 2.25; }
        @Override public void start() { repath = 0; }
        @Override public void tick() { if (--repath <= 0) { repath = 20; var p = order.pos(); getNavigation().moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, breakingOff ? 1.35 : 1); } }
        @Override public void stop() { getNavigation().stop(); }
    }

    /** Walks after the leader. Never teleports. */
    private final class FollowGoal extends Goal {
        private int repath;
        FollowGoal() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }
        @Nullable private Player leader() { return order.kind() == Order.Kind.FOLLOW ? level().getPlayerByUUID(order.leader()) : null; }
        @Override public boolean canUse() { var p = leader(); return p != null && !busy() && !ranked() && getTarget() == null && distanceToSqr(p) > 25; }
        @Override public boolean canContinueToUse() { var p = leader(); return p != null && !busy() && !ranked() && getTarget() == null && distanceToSqr(p) > 9; }
        @Override public void start() { repath = 0; }
        @Override public void tick() { var p = leader(); if (p == null) return; getLookControl().setLookAt(p, 10, 40); if (--repath <= 0) { repath = 10; getNavigation().moveTo(p, breakingOff || distanceToSqr(p) > 144 ? 1.35 : 1.1); } }
        @Override public void stop() { getNavigation().stop(); }
    }
}
