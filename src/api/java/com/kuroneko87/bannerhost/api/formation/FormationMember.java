// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.api.formation;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Optional. Without it a unit in a squad walks to the squad's place, but not in step. */
public interface FormationMember<T extends LivingEntity> {
    enum Role { SHIELD, MELEE, LONG_WEAPON, RANGED, CASTER }

    /** @param room how wide its place must be, in blocks. A soldier takes 1.5 */
    record Shape(Role role, double room) {}

    Shape shape(T unit);

    /**
     * Its place now. Called when the place has moved, at most four times a second. The unit walks there by its own means.
     *
     * @param facing where the squad looks
     * @param hold   whether it should fight only what it can reach from there
     */
    void place(T unit, Vec3 at, Vec3 facing, boolean hold);

    /** There is no place for it at the moment. Its order still counts. */
    void leave(T unit);
}
