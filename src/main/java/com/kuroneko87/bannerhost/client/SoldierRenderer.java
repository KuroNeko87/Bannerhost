// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.client;

import com.kuroneko87.bannerhost.Bannerhost;
import com.kuroneko87.bannerhost.soldier.Names;
import com.kuroneko87.bannerhost.soldier.Soldier;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.HumanoidArmorModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemDisplayContext;

/** Sixteen skins drawn for Bannerhost. A resource pack can replace them. */
public final class SoldierRenderer extends HumanoidMobRenderer<Soldier, SoldierRenderer.Model> {
    private static final ResourceLocation[] SKINS = new ResourceLocation[Names.LOOKS];
    static { for (int i = 0; i < SKINS.length; i++) SKINS[i] = Bannerhost.id("textures/entity/soldier/soldier_" + i + ".png"); }
    public static ResourceLocation skin(int look) { return SKINS[Math.floorMod(look, SKINS.length)]; }

    public SoldierRenderer(EntityRendererProvider.Context c) {
        super(c, new Model(c.bakeLayer(ModelLayers.PLAYER)), 0.5F);
        layers.removeIf(l -> l instanceof ItemInHandLayer); // ours can also follow weapon animations
        addLayer(new HeldItems(this, c.getItemInHandRenderer()));
        addLayer(new HumanoidArmorLayer<>(this, new HumanoidArmorModel<>(c.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)),
                new HumanoidArmorModel<>(c.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)), c.getModelManager()));
    }

    /** Set while a screen draws a portrait, which needs no name above the head. */
    static boolean portrait;
    @Override protected boolean shouldShowName(Soldier s) { return !portrait && super.shouldShowName(s); }

    @Override public ResourceLocation getTextureLocation(Soldier s) { return skin(s.look()); }

    private static final class HeldItems extends RenderLayer<Soldier, Model> {
        private final ItemInHandRenderer items;
        HeldItems(SoldierRenderer r, ItemInHandRenderer items) { super(r); this.items = items; }

        @Override
        public void render(PoseStack stack, MultiBufferSource buffers, int light, Soldier s, float walk, float speed, float partial, float age, float yaw, float pitch) {
            for (var arm : HumanoidArm.values()) {
                var item = arm == s.getMainArm() ? s.getMainHandItem() : s.getOffhandItem();
                if (item.isEmpty()) continue;
                boolean left = arm == HumanoidArm.LEFT;
                stack.pushPose();
                getParentModel().translateToHand(arm, stack);
                stack.mulPose(Axis.XP.rotationDegrees(-90));
                stack.mulPose(Axis.YP.rotationDegrees(180));
                stack.translate((left ? -1 : 1) / 16F, 0.125F, -0.625F);
                var a = ClientHooks.animator();
                if (a != null) a.heldItem(s, left, stack, partial);
                items.renderItem(s, item, left ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, left, stack, buffers, light);
                stack.popPose();
            }
        }
    }

    public static final class Model extends HumanoidModel<Soldier> {
        public Model(ModelPart root) { super(root); }

        @Override
        public void setupAnim(Soldier s, float walk, float speed, float age, float yaw, float pitch) {
            if (s.isUsingItem() && s.getUseItem().getItem() instanceof BowItem) rightArmPose = ArmPose.BOW_AND_ARROW;
            else if (s.getMainHandItem().getItem() instanceof CrossbowItem && s.isUsingItem()) rightArmPose = ArmPose.CROSSBOW_CHARGE;
            else if (s.getMainHandItem().getItem() instanceof CrossbowItem && CrossbowItem.isCharged(s.getMainHandItem())) rightArmPose = ArmPose.CROSSBOW_HOLD;
            else rightArmPose = s.getMainHandItem().isEmpty() ? ArmPose.EMPTY : ArmPose.ITEM;
            leftArmPose = s.isBlocking() ? ArmPose.BLOCK : s.getOffhandItem().isEmpty() ? ArmPose.EMPTY : ArmPose.ITEM;
            super.setupAnim(s, walk, speed, age, yaw, pitch);
            var a = ClientHooks.animator();
            if (a != null) a.pose(s, this, age - (int) age);
        }
    }
}
