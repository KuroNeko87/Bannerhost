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
import com.kuroneko87.bannerhost.item.HornCall;
import com.kuroneko87.bannerhost.item.MusterBannerItem;
import com.kuroneko87.bannerhost.menu.ArmyMenu;
import com.kuroneko87.bannerhost.menu.CommandMenu;
import com.kuroneko87.bannerhost.menu.SoldierMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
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
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.slf4j.Logger;

@Mod(Bannerhost.ID)
public final class Bannerhost {
    public static final String ID = "bannerhost";
    public static final Logger LOG = LogUtils.getLogger();

    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, ID);

    public static final DeferredHolder<EntityType<?>, EntityType<Soldier>> SOLDIER = ENTITIES.register("soldier",
            () -> EntityType.Builder.<Soldier>of(Soldier::new, MobCategory.MISC)
                    .sized(0.6F, 1.8F).clientTrackingRange(8).build(ID + ":soldier"));

    /** Standalone long weapons, so Spearman, Pikeman and Halberdier need no other mod. */
    public static final DeferredHolder<Item, Item> IRON_SPEAR = ITEMS.register("iron_spear",
            () -> new PolearmItem(Tiers.IRON, 3, -2.8F, 1.0, new Item.Properties()));
    public static final DeferredHolder<Item, Item> STONE_SPEAR = ITEMS.register("stone_spear",
            () -> new PolearmItem(Tiers.STONE, 3, -2.8F, 1.0, new Item.Properties()));
    public static final DeferredHolder<Item, Item> IRON_PIKE = ITEMS.register("iron_pike",
            () -> new PolearmItem(Tiers.IRON, 4, -3.1F, 2.0, new Item.Properties()));
    /** Shorter than a pike and harder. */
    public static final DeferredHolder<Item, Item> IRON_HALBERD = ITEMS.register("iron_halberd",
            () -> new PolearmItem(Tiers.IRON, 6, -3.2F, 0.75, new Item.Properties()));

    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(Registries.BLOCK, ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ID);
    public static final DeferredHolder<Block, Block> BOARD = BLOCKS.register("recruitment_board",
            () -> new RecruitmentBoardBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.5F).sound(SoundType.WOOD).noOcclusion().ignitedByLava().pushReaction(PushReaction.BLOCK)));
    @SuppressWarnings("DataFlowIssue") // Minecraft's own block entities pass null here too
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RecruitmentBoard>> BOARD_ENTITY = BLOCK_ENTITIES.register("recruitment_board", () -> BlockEntityType.Builder.of(RecruitmentBoard::new, BOARD.get()).build(null));
    public static final DeferredHolder<Item, Item> BOARD_ITEM = ITEMS.register("recruitment_board", () -> new BlockItem(BOARD.get(), new Item.Properties().stacksTo(16)));

    public static final DeferredHolder<Item, Item> MUSTER_BANNER = ITEMS.register("muster_banner", () -> new MusterBannerItem(new Item.Properties().stacksTo(16)));
    public static final DeferredHolder<Item, Item> COMMAND_HORN = ITEMS.register("command_horn", () -> new CommandHornItem(new Item.Properties().stacksTo(1)));

    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, ID);
    public static final DeferredHolder<MenuType<?>, MenuType<SoldierMenu>> SOLDIER_MENU = MENUS.register("soldier", () -> IMenuTypeExtension.create(SoldierMenu::new));
    public static final DeferredHolder<MenuType<?>, MenuType<BoardMenu>> BOARD_MENU = MENUS.register("recruitment_board", () -> IMenuTypeExtension.create(BoardMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<CommandMenu>> COMMAND_MENU = MENUS.register("command", () -> IMenuTypeExtension.create((id, inv, b) -> new CommandMenu(id, b)));
    public static final DeferredHolder<MenuType<?>, MenuType<ArmyMenu>> ARMY_MENU = MENUS.register("army", () -> IMenuTypeExtension.create((id, inv, b) -> new ArmyMenu(id)));

    private static final DeferredRegister<StructureType<?>> STRUCTURES = DeferredRegister.create(Registries.STRUCTURE_TYPE, ID);
    public static final DeferredHolder<StructureType<?>, StructureType<LevelGroundStructure>> LEVEL_GROUND = STRUCTURES.register("level_ground", () -> (StructureType<LevelGroundStructure>) () -> LevelGroundStructure.CODEC);

    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ID);
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder().title(Component.translatable("itemGroup.bannerhost")).icon(() -> new ItemStack(BOARD_ITEM.get()))
            .displayItems((p, out) -> ITEMS.getEntries().forEach(i -> out.accept(i.get()))).build());

    public Bannerhost(IEventBus bus, ModContainer mod) {
        ENTITIES.register(bus);
        BLOCKS.register(bus);
        BLOCK_ENTITIES.register(bus);
        ITEMS.register(bus);
        MENUS.register(bus);
        TABS.register(bus);
        STRUCTURES.register(bus);
        HornCall.Sounds.register(bus);
        mod.registerConfig(ModConfig.Type.SERVER, Config.SPEC);
        mod.registerConfig(ModConfig.Type.CLIENT, ClientConfig.SPEC);
        bus.addListener((EntityAttributeCreationEvent e) -> e.put(SOLDIER.get(), Soldier.attributes().build()));
        bus.addListener((FMLCommonSetupEvent e) -> e.enqueueWork(CompatManager::load));
        com.kuroneko87.bannerhost.api.BannerhostApi.Holder.install(new com.kuroneko87.bannerhost.foreign.ApiAccess());
        bus.addListener((FMLCommonSetupEvent e) -> e.enqueueWork(com.kuroneko87.bannerhost.foreign.Adapters::collect));
        bus.addListener(Net::register);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }
}
