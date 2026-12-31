// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost_example;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** He looks like a zombie in the wrong company, which is enough to tell him apart in pictures. */
final class ExampleClient {
    private ExampleClient() {}
    private static final ResourceLocation SKIN = ResourceLocation.withDefaultNamespace("textures/entity/zombie/husk.png");
    static void register(IEventBus bus) {
        bus.addListener((EntityRenderersEvent.RegisterRenderers e) -> e.registerEntityRenderer(Mercenary.TYPE.get(), c -> new HumanoidMobRenderer<Mercenary, HumanoidModel<Mercenary>>(c, new HumanoidModel<>(c.bakeLayer(ModelLayers.HUSK)), 0.5F) {
            @Override public ResourceLocation getTextureLocation(Mercenary m) { return SKIN; }
        }));
    }
}
