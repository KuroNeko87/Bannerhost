// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.client;

import com.kuroneko87.bannerhost.soldier.Soldier;
import net.minecraft.client.model.HumanoidArmorModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.resources.ResourceLocation;

/** Placeholder look: Minecraft's own default skin, referenced rather than copied. */
public final class SoldierRenderer extends HumanoidMobRenderer<Soldier, SoldierRenderer.Model> {
    private static final ResourceLocation SKIN = new ResourceLocation("textures/entity/player/wide/steve.png");

    public SoldierRenderer(EntityRendererProvider.Context c) {
        super(c, new Model(c.bakeLayer(ModelLayers.PLAYER)), 0.5F);
        addLayer(new HumanoidArmorLayer<>(this, new HumanoidArmorModel<>(c.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)),
                new HumanoidArmorModel<>(c.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)), c.getModelManager()));
    }

    @Override public ResourceLocation getTextureLocation(Soldier s) { return SKIN; }

    public static final class Model extends HumanoidModel<Soldier> {
        public Model(ModelPart root) { super(root); }

        @Override
        public void setupAnim(Soldier s, float walk, float speed, float age, float yaw, float pitch) {
            if (s.isUsingItem() && s.getUseItem().getItem() instanceof net.minecraft.world.item.BowItem) rightArmPose = ArmPose.BOW_AND_ARROW;
            else rightArmPose = s.getMainHandItem().isEmpty() ? ArmPose.EMPTY : ArmPose.ITEM;
            leftArmPose = s.isBlocking() ? ArmPose.BLOCK : s.getOffhandItem().isEmpty() ? ArmPose.EMPTY : ArmPose.ITEM;
            super.setupAnim(s, walk, speed, age, yaw, pitch);
            var a = ClientHooks.animator();
            if (a != null) a.pose(s, this, age - (int) age);
        }
    }
}
