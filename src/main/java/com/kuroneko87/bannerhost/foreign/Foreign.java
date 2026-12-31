// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.foreign;

import com.kuroneko87.bannerhost.allegiance.Standing;
import com.kuroneko87.bannerhost.api.formation.FormationMember;
import com.kuroneko87.bannerhost.api.order.MilitaryOrder;
import com.kuroneko87.bannerhost.combat.Engagement;
import com.kuroneko87.bannerhost.host.Member;
import com.kuroneko87.bannerhost.host.Order;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;

/**
 * Somebody else's soldier as the command side sees him, for as long as this body counts. He turns Bannerhost's orders into
 * offers to his mod. What he cannot do he leaves out, and his mod's answer is what he did.
 */
public final class Foreign implements Member {
    final Unit unit; private final ForeignUnits all; private final LivingEntity e;
    @Nullable private Vec3 slot; private double fx, fz; private boolean hold;
    /** What his mod was told last about his place. */
    @Nullable private Vec3 told; private double toldX, toldZ; private boolean toldHold;
    /** On the way round an enemy: the order for it, and whom it is about. */
    @Nullable private MilitaryOrder round; @Nullable private LivingEntity foe;
    /** What he refused, so that a duty does not ask every second. */
    @Nullable private Order refused; private long askAgain;

    Foreign(ForeignUnits all, Unit unit, LivingEntity e) { this.all = all; this.unit = unit; this.e = e; }

    public Unit unit() { return unit; }
    private boolean here() { return unit.entity == e; }
    @Override public int getId() { return e.getId(); }
    @Override public Level level() { return e.level(); }
    @Override public boolean isAlive() { return here() && e.isAlive(); }
    @Override public boolean isRemoved() { return !here() || e.isRemoved(); }
    @Override public Vec3 position() { return e.position(); }
    @Override public double getX() { return e.getX(); }
    @Override public double getY() { return e.getY(); }
    @Override public double getZ() { return e.getZ(); }
    @Override public double distanceToSqr(Entity x) { return e.distanceToSqr(x); }
    @Override public double distanceToSqr(Vec3 at) { return e.distanceToSqr(at); }
    @Override public double distanceToSqr(double x, double y, double z) { return e.distanceToSqr(x, y, z); }

    @Override public UUID memberId() { return unit.member; }
    @Override public Standing standing() { return unit.side; }
    @Override public boolean mayOrder(UUID player) { return player.equals(unit.owner) || all.lent(unit, player); }

    // ---- orders ----

    static Order plain(@Nullable MilitaryOrder o) {
        if (o == null) return Order.FREE;
        return o.kind().equals(MilitaryOrder.FOLLOW) && o.leader() != null ? Order.follow(o.leader()) : o.post() == null ? Order.FREE : Order.guard(o.post().dimension().location().toString(), o.post().pos());
    }
    static MilitaryOrder make(net.minecraft.resources.ResourceLocation kind, MilitaryOrder.Urgency how, @Nullable UUID leader, @Nullable GlobalPos post, @Nullable UUID target) { return new MilitaryOrder(UUID.randomUUID(), kind, how, null, leader, post, target); }
    @Nullable private MilitaryOrder military(Order o, MilitaryOrder.Urgency how) {
        if (o.kind() == Order.Kind.FOLLOW) return make(MilitaryOrder.FOLLOW, how, o.leader(), null, null);
        var l = all.level(o.dimension()); return l == null ? null : make(MilitaryOrder.GUARD, how, null, GlobalPos.of(l.dimension(), o.pos()), null);
    }
    @Override public Order order() { if (unit.plainOf != unit.standing) { unit.plainOf = unit.standing; unit.plain = plain(unit.standing); } return unit.plain; }

    @Override public void command(Order o) {
        if (!here()) return;
        if (o.kind() == Order.Kind.FREE) { leaveRanks(); all.free(unit); return; }
        boolean duty = all.speaker() == null; long now = e.level().getGameTime();
        if (duty && (unit.revoked || unit.held != null && unit.held == unit.standing && o.equals(order()) || o.equals(refused) && now < askAgain)) return;
        var m = military(o, duty ? MilitaryOrder.Urgency.ROUTINE : MilitaryOrder.Urgency.COMMAND); if (m == null) return;
        leaveRanks();
        var said = all.tell(unit, m, true);
        boolean yes = said == ForeignUnits.Outcome.OBEYS || said == ForeignUnits.Outcome.WAITS && unit.standing != null && o.equals(order());
        refused = yes ? null : o; askAgain = now + 200;
    }
    @Override public void guardHere() { command(Order.guard(e.level().dimension().location().toString(), e.blockPosition())); }
    @Override public void attack(LivingEntity x) {
        if (!here() || x == e || all.speaker() == null && unit.revoked) return;
        all.tell(unit, make(MilitaryOrder.ATTACK, all.speaker() == null ? MilitaryOrder.Urgency.ROUTINE : MilitaryOrder.Urgency.COMMAND, null, null, x.getUUID()), false);
    }
    /** The order he has, once more and at once. */
    @Override public void breakOff() {
        if (!here() || unit.standing == null || all.refusedNow(unit)) return;
        var s = unit.standing;
        all.tell(unit, make(s.kind(), MilitaryOrder.Urgency.AT_ONCE, s.leader(), s.post(), null), true);
    }
    @Override public boolean breakingOff() { return false; }
    /** Only soldiers know how to cover a retreat. */
    @Override public void cover(List<? extends Member> whom, Vec3 to) { breakOff(); }
    @Override public boolean covering() { return false; }

    @Override public void goRound(LivingEntity x, Vec3 by) {
        if (!here()) return;
        var m = make(MilitaryOrder.GUARD, MilitaryOrder.Urgency.AT_ONCE, null, GlobalPos.of(e.level().dimension(), BlockPos.containing(by.x, by.y + 0.1, by.z)), null);
        round = null; foe = null;
        var said = all.abilities(unit).contains(MilitaryOrder.ATTACK) ? all.tell(unit, m, false) : all.cannot(unit);
        if (said == ForeignUnits.Outcome.OBEYS) { round = unit.held; foe = x; }
    }
    @Override @Nullable public Vec3 goingRound() { return round != null && round == unit.held && here() ? Vec3.atBottomCenterOf(round.post().pos()) : null; }
    @Override @Nullable public LivingEntity goingRoundWhom() { return goingRound() == null ? null : foe; }

    // ---- what he is busy with ----

    @Override @Nullable public LivingEntity getTarget() { return here() ? all.target(unit) : null; }
    @Override @Nullable public LivingEntity focus() { var o = unit.held; return here() && o != null && o.target() != null && ((net.minecraft.server.level.ServerLevel) e.level()).getEntity(o.target()) instanceof LivingEntity x ? x : null; }
    @Override @Nullable public LivingEntity waitingFor() { return null; }
    @Override public boolean listens() { return here() && !unit.revoked; }
    @Override public boolean marches() { return here() && unit.held != null && unit.held == unit.standing && !unit.paused && !fleeing(); }

    // ---- ranks ----

    @Nullable private FormationMember.Shape shape() { return here() ? all.shape(unit) : null; }
    @Override public boolean formed() { return shape() != null; }
    @Override public Engagement.Kind fightsAs() { return switch (row()) { case ARCHERS -> Engagement.Kind.RANGED; case CASTERS -> Engagement.Kind.MAGIC; default -> Engagement.Kind.MELEE; }; }
    @Override public int row() { var s = shape(); return s == null ? CLOSE : switch (all.role(unit, s.role())) { case SHIELD -> SHIELDS; case MELEE -> CLOSE; case LONG_WEAPON -> LONG; case RANGED -> ARCHERS; case CASTER -> CASTERS; }; }
    /** The mod says how much room he needs, but nobody gets less than his own width. */
    @Override public double room() { var s = shape(); double own = Math.max(e.getBbWidth() + 0.5, all.room(unit)); return s == null || !(s.room() < 16) ? Math.max(1.5, own) : Math.max(Math.max(1.5, own), s.room()); }
    @Override public AABB box(Vec3 at) { return e.getDimensions(net.minecraft.world.entity.Pose.STANDING).makeBoundingBox(at); }
    @Override @Nullable public Vec3 slot() { return slot; }
    @Override public void takeRank(Vec3 at, double x, double z, boolean hold) {
        slot = at; fx = x; fz = z; this.hold = hold;
        if (!marches() && !(unit.paused && unit.held == unit.standing)) return;
        if (told != null && told.distanceToSqr(at) < 0.06 && toldX * x + toldZ * z > 0.99 && toldHold == hold) return;
        told = at; toldX = x; toldZ = z; toldHold = hold;
        all.place(unit, at, new Vec3(x, 0, z), hold);
    }
    @Override public void leaveRanks() { slot = null; if (told != null) { told = null; if (here()) all.leave(unit); } }
    /** His mod has a new order for him and has forgotten his place with the one before. */
    void ordered() { told = null; }

    // ---- his courage is his mod's affair, which hears what happens ----

    @Override public boolean fleeing() { return here() && all.fleeing(unit); }
    @Override public boolean afraid() { return fleeing(); }
    @Override public void takeHeart() { feel(com.kuroneko87.bannerhost.api.unit.MoraleMember.Occasion.RALLIED, com.kuroneko87.bannerhost.military.MoraleRules.get().events().rally()); }
    @Override public void feel(com.kuroneko87.bannerhost.api.unit.MoraleMember.Occasion what, float by) { if (here()) all.feel(unit, what, by); }
}
