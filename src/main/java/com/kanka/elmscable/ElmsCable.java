package com.kanka.elmscable;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;

@Mod(ElmsCable.MODID)
public class ElmsCable {
    public static final String MODID = "elms_cable";

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MODID);
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, MODID);

    // --- ENERJİ KABLOSU ---
    public static final DeferredBlock<Block> STANDARD_ECONDUIT = BLOCKS.register("standard_econduit",
            () -> new CableBlock(BlockBehaviour.Properties.of().strength(2.0f).noOcclusion()));

    public static final DeferredItem<BlockItem> STANDARD_ECONDUIT_ITEM = ITEMS.register("standard_econduit",
            () -> new BlockItem(STANDARD_ECONDUIT.get(), new Item.Properties()) {
                @Override
                public Component getName(ItemStack stack) {
                    return Component.translatable(this.getDescriptionId(stack))
                            .withStyle(Style.EMPTY.withColor(TextColor.parseColor("#2c728a").getOrThrow()));
                }

                @Override
                public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
                    if (Screen.hasShiftDown()) {
                        tooltip.add(Component.literal("Capacity: ").withStyle(Style.EMPTY.withColor(TextColor.parseColor("#956ccf").getOrThrow()))
                                .append(Component.literal("8 kFe").withStyle(ChatFormatting.GRAY))
                                .append(Component.literal("/t").withStyle(Style.EMPTY.withColor(TextColor.parseColor("#956ccf").getOrThrow()))));
                    } else {
                        tooltip.add(Component.literal("Hold ").withStyle(ChatFormatting.GRAY)
                                .append(Component.literal("Left Shift").withStyle(ChatFormatting.AQUA))
                                .append(Component.literal(" for details.").withStyle(ChatFormatting.GRAY)));
                    }
                }
            });

    // --- EŞYA KABLOSU (ITEM CONDUIT) ---
    public static final DeferredBlock<Block> STANDARD_ITEM_CONDUIT = BLOCKS.register("standard_item_conduit",
            () -> new ItemConduitBlock(BlockBehaviour.Properties.of().strength(2.0f).noOcclusion()));

    public static final DeferredItem<BlockItem> STANDARD_ITEM_CONDUIT_ITEM = ITEMS.register("standard_item_conduit",
            () -> new BlockItem(STANDARD_ITEM_CONDUIT.get(), new Item.Properties()) {
                @Override
                public Component getName(ItemStack stack) {
                    return Component.translatable(this.getDescriptionId(stack))
                            .withStyle(Style.EMPTY.withColor(TextColor.parseColor("#dff219").getOrThrow()));
                }

                @Override
                public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
                    if (Screen.hasShiftDown()) {
                        tooltip.add(Component.literal("Extract Rate: ").withStyle(Style.EMPTY.withColor(TextColor.parseColor("#956ccf").getOrThrow()))
                                .append(Component.literal("1 Item").withStyle(ChatFormatting.GRAY))
                                .append(Component.literal("/12t").withStyle(Style.EMPTY.withColor(TextColor.parseColor("#956ccf").getOrThrow()))));
                    } else {
                        tooltip.add(Component.literal("Hold ").withStyle(ChatFormatting.GRAY)
                                .append(Component.literal("Left Shift").withStyle(ChatFormatting.AQUA))
                                .append(Component.literal(" for details.").withStyle(ChatFormatting.GRAY)));
                    }
                }
            });

    // --- SIVI KABLOSU (FLUID CONDUIT) ---
    public static final DeferredBlock<Block> STANDARD_FLUID_CONDUIT = BLOCKS.register("standard_fluid_conduit",
            () -> new StandardFluidConduitBlock(BlockBehaviour.Properties.of().strength(2.0f).noOcclusion()));

    public static final DeferredItem<BlockItem> STANDARD_FLUID_CONDUIT_ITEM = ITEMS.register("standard_fluid_conduit",
            () -> new BlockItem(STANDARD_FLUID_CONDUIT.get(), new Item.Properties()) {
                @Override
                public Component getName(ItemStack stack) {
                    return Component.translatable(this.getDescriptionId(stack))
                            .withStyle(Style.EMPTY.withColor(TextColor.parseColor("#33b72b").getOrThrow())); // Senin seçtiğin efsane sıvı yeşili
                }

                @Override
                public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
                    if (Screen.hasShiftDown()) {
                        tooltip.add(Component.literal("Extract Rate: ").withStyle(Style.EMPTY.withColor(TextColor.parseColor("#956ccf").getOrThrow()))
                                .append(Component.literal("50 mB").withStyle(ChatFormatting.GRAY))
                                .append(Component.literal("/12t").withStyle(Style.EMPTY.withColor(TextColor.parseColor("#956ccf").getOrThrow()))));
                    } else {
                        tooltip.add(Component.literal("Hold ").withStyle(ChatFormatting.GRAY)
                                .append(Component.literal("Left Shift").withStyle(ChatFormatting.AQUA))
                                .append(Component.literal(" for details.").withStyle(ChatFormatting.GRAY)));
                    }
                }
            });

    // --- UPGRADE KİTLERİ ---
    public static final DeferredItem<Item> SPEED_UPGRADE = ITEMS.register("speed_upgrade",
            () -> new Item(new Item.Properties().stacksTo(4)));

    public static final DeferredItem<Item> CAPACITY_UPGRADE = ITEMS.register("capacity_upgrade",
            () -> new Item(new Item.Properties().stacksTo(4)));

    // --- WRENCH ---
    public static final DeferredItem<Item> ELM_WRENCH = ITEMS.register("elm_wrench",
            () -> new ElmWrenchItem(new Item.Properties().stacksTo(1)));

    // --- BLOCK ENTITIES ---
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CableBlockEntity>> CABLE_BLOCK_ENTITY_TYPE = BLOCK_ENTITIES.register("standard_econduit",
            () -> BlockEntityType.Builder.of(CableBlockEntity::new, STANDARD_ECONDUIT.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ItemConduitBlockEntity>> ITEM_CONDUIT_BLOCK_ENTITY_TYPE = BLOCK_ENTITIES.register("standard_item_conduit",
            () -> BlockEntityType.Builder.of(ItemConduitBlockEntity::new, STANDARD_ITEM_CONDUIT.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<StandardFluidConduitBlockEntity>> STANDARD_FLUID_CONDUIT_BLOCK_ENTITY_TYPE = BLOCK_ENTITIES.register("standard_fluid_conduit",
            () -> BlockEntityType.Builder.of(StandardFluidConduitBlockEntity::new, STANDARD_FLUID_CONDUIT.get()).build(null));

    // --- MENÜLER ---
    public static final DeferredHolder<MenuType<?>, MenuType<CableMenu>> CABLE_MENU = MENUS.register("standard_econduit",
            () -> IMenuTypeExtension.create(CableMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<ItemConduitMenu>> ITEM_CONDUIT_MENU = MENUS.register("standard_item_conduit",
            () -> IMenuTypeExtension.create(ItemConduitMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<StandardFluidConduitMenu>> STANDARD_FLUID_CONDUIT_MENU = MENUS.register("standard_fluid_conduit",
            () -> IMenuTypeExtension.create(StandardFluidConduitMenu::new));


    public ElmsCable(IEventBus modEventBus, ModContainer modContainer) {
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        BLOCK_ENTITIES.register(modEventBus);
        MENUS.register(modEventBus);

        modEventBus.addListener(this::registerCapabilities);

        if (FMLEnvironment.dist == Dist.CLIENT) {
            modEventBus.addListener(this::registerScreens);
        }
    }

    private void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, CABLE_BLOCK_ENTITY_TYPE.get(), (be, side) -> be.getEnergyStorage(side));
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ITEM_CONDUIT_BLOCK_ENTITY_TYPE.get(), (be, side) -> be.getItemHandler(side));

        // Yeni sıvı kapasitesi eklendi
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, STANDARD_FLUID_CONDUIT_BLOCK_ENTITY_TYPE.get(), (be, side) -> be.getFluidHandler(side));
    }

    private void registerScreens(RegisterMenuScreensEvent event) {
        event.register(CABLE_MENU.get(), CableScreen::new);
        event.register(ITEM_CONDUIT_MENU.get(), ItemConduitScreen::new);
        event.register(STANDARD_FLUID_CONDUIT_MENU.get(), StandardFluidConduitScreen::new);
    }


    // Sadece Client (Oyuncu) tarafında çalışacak render kayıt işlemleri
    @net.neoforged.fml.common.EventBusSubscriber(modid = "elms_cable", value = net.neoforged.api.distmarker.Dist.CLIENT)
    public static class ClientModEvents {
        @net.neoforged.bus.api.SubscribeEvent
        public static void registerRenderers(net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers event) {
            event.registerBlockEntityRenderer(CABLE_BLOCK_ENTITY_TYPE.get(), com.kanka.elmscable.client.CableBlockEntityRenderer::new);
            // Sıvı Renderer'ı Kaydedildi!
            event.registerBlockEntityRenderer(STANDARD_FLUID_CONDUIT_BLOCK_ENTITY_TYPE.get(), com.kanka.elmscable.client.StandardFluidConduitBlockEntityRenderer::new);
        }
    }
}