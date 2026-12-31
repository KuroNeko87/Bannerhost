// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.host;

import com.kuroneko87.bannerhost.allegiance.Standing;
import com.kuroneko87.bannerhost.combat.Engagement;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;

/**
 * Somebody in a player's army, as the command side sees him: orders, ranks, patrols, flanks. A soldier is one himself.
 * What belongs to fighting, equipment or trade has no place here. Internal, not for other mods.
 */
public interface Member {
    // ---- who and where. An entity has these already. ----
    int getId();
    Level level();
    boolean isAlive();
    boolean isRemoved();
    Vec3 position();
    double getX();
    double getY();
    double getZ();
    double distanceToSqr(net.minecraft.world.entity.Entity e);
    double distanceToSqr(Vec3 at);
    double distanceToSqr(double x, double y, double z);

    UUID memberId();
    Standing standing();
    /** Whether this player may give him orders, by whatever right. */
    boolean mayOrder(UUID player);

    // ---- orders ----
    Order order();
    void command(Order o);
    void guardHere();
    /** Leave everything for this one enemy. */
    void attack(LivingEntity e);
    /** Leave the fight and go to one's place. */
    void breakOff();
    boolean breakingOff();
    /** Stay behind and shoot until the others have passed. */
    void cover(List<? extends Member> whom, Vec3 to);
    boolean covering();
    void goRound(LivingEntity foe, Vec3 by);
    @Nullable Vec3 goingRound();
    @Nullable LivingEntity goingRoundWhom();

    // ---- what he is busy with ----
    @Nullable LivingEntity getTarget();
    @Nullable LivingEntity focus();
    @Nullable LivingEntity waitingFor();
    default boolean fighting() { return getTarget() != null || waitingFor() != null; }
    default boolean occupied() { return fighting() || fleeing() || breakingOff() || goingRound() != null || focus() != null; }

    /** False if somebody else has him at the moment. He keeps his place in the squad, but it does not wait for him. */
    default boolean listens() { return true; }
    /** Whether he is really carrying out his standing order. */
    default boolean marches() { return true; }

    // ---- ranks ----
    /** False for somebody who cannot keep a place. He goes where the squad goes. */
    default boolean formed() { return true; }
    double ROOM = 1.5;
    /** How wide his place must be. */
    default double room() { return ROOM; }
    default net.minecraft.world.phys.AABB box(Vec3 at) { return com.kuroneko87.bannerhost.Bannerhost.SOLDIER.get().getSpawnAABB(at.x, at.y, at.z); }
    Engagement.Kind fightsAs();
    /** Lower numbers stand further forward: shields, other close fighters, long weapons, archers, casters. */
    int row();
    int SHIELDS = 0, CLOSE = 1, LONG = 2, ARCHERS = 3, CASTERS = 4;
    @Nullable Vec3 slot();
    void takeRank(Vec3 at, double fx, double fz, boolean hold);
    void leaveRanks();

    // ---- courage. Whoever has none to lose is never afraid. ----
    boolean fleeing();
    boolean afraid();
    void takeHeart();
    /** @param by for a soldier, in points of morale */
    void feel(com.kuroneko87.bannerhost.api.unit.MoraleMember.Occasion what, float by);
}
