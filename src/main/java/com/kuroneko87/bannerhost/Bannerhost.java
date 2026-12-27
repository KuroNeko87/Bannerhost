// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost;

import com.kuroneko87.bannerhost.compat.CompatManager;
import com.kuroneko87.bannerhost.net.Net;
import com.kuroneko87.bannerhost.soldier.PolearmItem;
import com.kuroneko87.bannerhost.soldier.Soldier;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Tiers;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.slf4j.Logger;

@Mod(Bannerhost.ID)
public final class Bannerhost {
    public static final String ID = "bannerhost";
    public static final Logger LOG = LogUtils.getLogger();

    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ID);

    public static final RegistryObject<EntityType<Soldier>> SOLDIER = ENTITIES.register("soldier",
            () -> EntityType.Builder.<Soldier>of(Soldier::new, MobCategory.MISC)
                    .sized(0.6F, 1.8F).clientTrackingRange(8).build(ID + ":soldier"));

    /** Standalone long weapons, so Spearman and Pikeman need no other mod. */
    public static final RegistryObject<Item> IRON_SPEAR = ITEMS.register("iron_spear",
            () -> new PolearmItem(Tiers.IRON, 3, -2.8F, 1.0, new Item.Properties()));
    public static final RegistryObject<Item> IRON_PIKE = ITEMS.register("iron_pike",
            () -> new PolearmItem(Tiers.IRON, 4, -3.1F, 2.0, new Item.Properties()));

    public Bannerhost() {
        var bus = FMLJavaModLoadingContext.get().getModEventBus();
        ENTITIES.register(bus);
        ITEMS.register(bus);
        bus.addListener((EntityAttributeCreationEvent e) -> e.put(SOLDIER.get(), Soldier.attributes().build()));
        bus.addListener((FMLCommonSetupEvent e) -> e.enqueueWork(CompatManager::load));
        Net.register();
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(ID, path);
    }
}
