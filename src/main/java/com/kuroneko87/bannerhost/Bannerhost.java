// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost;

import com.kuroneko87.bannerhost.board.BoardMenu;
import com.kuroneko87.bannerhost.board.RecruitmentBoard;
import com.kuroneko87.bannerhost.board.RecruitmentBoardBlock;
import com.kuroneko87.bannerhost.compat.CompatManager;
import com.kuroneko87.bannerhost.net.Net;
import com.kuroneko87.bannerhost.soldier.PolearmItem;
import com.kuroneko87.bannerhost.soldier.Soldier;
import com.kuroneko87.bannerhost.world.LevelGroundStructure;
import com.mojang.logging.LogUtils;
import com.kuroneko87.bannerhost.item.CommandHornItem;
import com.kuroneko87.bannerhost.item.MusterBannerItem;
import com.kuroneko87.bannerhost.menu.CommandMenu;
import com.kuroneko87.bannerhost.menu.SoldierMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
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

    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, ID);
    public static final RegistryObject<Block> BOARD = BLOCKS.register("recruitment_board",
            () -> new RecruitmentBoardBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.5F).sound(SoundType.WOOD).noOcclusion().ignitedByLava().pushReaction(PushReaction.BLOCK)));
    @SuppressWarnings("DataFlowIssue") // Minecraft's own block entities pass null here too
    public static final RegistryObject<BlockEntityType<RecruitmentBoard>> BOARD_ENTITY = BLOCK_ENTITIES.register("recruitment_board", () -> BlockEntityType.Builder.of(RecruitmentBoard::new, BOARD.get()).build(null));
    public static final RegistryObject<Item> BOARD_ITEM = ITEMS.register("recruitment_board", () -> new BlockItem(BOARD.get(), new Item.Properties().stacksTo(16)));

    public static final RegistryObject<Item> MUSTER_BANNER = ITEMS.register("muster_banner", () -> new MusterBannerItem(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> COMMAND_HORN = ITEMS.register("command_horn", () -> new CommandHornItem(new Item.Properties().stacksTo(1)));

    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, ID);
    public static final RegistryObject<MenuType<SoldierMenu>> SOLDIER_MENU = MENUS.register("soldier", () -> IForgeMenuType.create(SoldierMenu::new));
    public static final RegistryObject<MenuType<BoardMenu>> BOARD_MENU = MENUS.register("recruitment_board", () -> IForgeMenuType.create(BoardMenu::new));

    public static final RegistryObject<MenuType<CommandMenu>> COMMAND_MENU = MENUS.register("command", () -> IForgeMenuType.create((id, inv, b) -> new CommandMenu(id)));

    private static final DeferredRegister<StructureType<?>> STRUCTURES = DeferredRegister.create(Registries.STRUCTURE_TYPE, ID);
    public static final RegistryObject<StructureType<LevelGroundStructure>> LEVEL_GROUND = STRUCTURES.register("level_ground", () -> () -> LevelGroundStructure.CODEC);

    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ID);
    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder().title(Component.translatable("itemGroup.bannerhost")).icon(() -> new ItemStack(BOARD_ITEM.get()))
            .displayItems((p, out) -> ITEMS.getEntries().forEach(i -> out.accept(i.get()))).build());

    public Bannerhost() {
        var bus = FMLJavaModLoadingContext.get().getModEventBus();
        ENTITIES.register(bus);
        BLOCKS.register(bus);
        BLOCK_ENTITIES.register(bus);
        ITEMS.register(bus);
        MENUS.register(bus);
        TABS.register(bus);
        STRUCTURES.register(bus);
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, Config.SPEC);
        bus.addListener((EntityAttributeCreationEvent e) -> e.put(SOLDIER.get(), Soldier.attributes().build()));
        bus.addListener((FMLCommonSetupEvent e) -> e.enqueueWork(CompatManager::load));
        Net.register();
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(ID, path);
    }
}
