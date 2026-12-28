// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.compat.bountiful;

import com.kuroneko87.bannerhost.Config;
import com.kuroneko87.bannerhost.allegiance.Allegiance;
import com.kuroneko87.bannerhost.soldier.Soldier;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

/** Which deaths Bountiful does not hear about. */
public final class BountyCredit {
    private BountyCredit() {}
    /** For tests: how often a death was kept from Bountiful. */
    public static int kept;

    /** A soldier made the kill and no player had struck the victim in the last 5 seconds. */
    public static boolean withheld(LivingDeathEvent e) {
        if (Config.BOUNTY_CREDIT.get() || !(Allegiance.principal(e.getSource().getEntity()) instanceof Soldier) || e.getEntity().getKillCredit() instanceof Player) return false;
        kept++;
        return true;
    }
}
