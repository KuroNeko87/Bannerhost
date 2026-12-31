// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost_example;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;

/** A mod with soldiers of its own that can serve in Bannerhost's army. It runs without Bannerhost as well. */
@Mod(ExampleMod.ID)
public final class ExampleMod {
    public static final String ID = "bannerhost_example";
    public ExampleMod(IEventBus bus) {
        Mercenary.register(bus);
        if (net.neoforged.fml.loading.FMLEnvironment.dist.isClient()) ExampleClient.register(bus);
        // Only a class that is not loaded otherwise may mention the API.
        if (ModList.get().isLoaded("bannerhost")) ForBannerhost.register(bus);
    }
}
