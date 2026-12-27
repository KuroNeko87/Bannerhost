// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.compat;

import com.kuroneko87.bannerhost.combat.CombatAction;
import com.kuroneko87.bannerhost.military.SoldierClass;
import com.kuroneko87.bannerhost.soldier.Soldier;

import java.util.List;

public interface SpellSupport {
    List<CombatAction> actionsFor(Soldier soldier, SoldierClass type);
}
