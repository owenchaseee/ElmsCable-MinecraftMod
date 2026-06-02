package com.kanka.elmscable;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;

import java.util.List;

public class ElmWrenchItem extends Item {

    public ElmWrenchItem(Properties properties) {
        super(properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable(this.getDescriptionId(stack))
                .withStyle(Style.EMPTY.withColor(TextColor.parseColor("#dff219").getOrThrow()));
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        if (Screen.hasShiftDown()) {
            tooltip.add(Component.literal("Right Click: ").withStyle(Style.EMPTY.withColor(TextColor.parseColor("#956ccf").getOrThrow()))
                    .append(Component.literal("Open Interface").withStyle(ChatFormatting.GRAY)));

            tooltip.add(Component.literal("Shift + Right Click: ").withStyle(Style.EMPTY.withColor(TextColor.parseColor("#956ccf").getOrThrow()))
                    .append(Component.literal("Dismantle (Universal)").withStyle(ChatFormatting.GRAY)));
        } else {
            tooltip.add(Component.literal("Hold ").withStyle(ChatFormatting.GRAY)
                    .append(Component.literal("Left Shift").withStyle(ChatFormatting.AQUA))
                    .append(Component.literal(" for details.").withStyle(ChatFormatting.GRAY)));
        }
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);
        Block block = state.getBlock();
        BlockEntity be = level.getBlockEntity(pos);

        // KABLO MU YOKSA YABANCI MAKİNE Mİ KONTROLÜ
        boolean isOurCable = (block instanceof CableBlock || block instanceof ItemConduitBlock);
        boolean isEnergyDevice = (be != null && level.getCapability(Capabilities.EnergyStorage.BLOCK, pos, state, be, null) != null);

        // YABANCI KABLO ZIRHI: İsminde kablo geçenleri makine sanıp NBT kopyalamasını engelle
        boolean isForeignCable = false;
        if (!isOurCable) {
            String blockName = BuiltInRegistries.BLOCK.getKey(block).getPath().toLowerCase();
            isForeignCable = blockName.contains("cable") || blockName.contains("wire") || blockName.contains("pipe") || blockName.contains("conduit");
        }

        if (player != null && player.isShiftKeyDown()) {

            if (isOurCable || isEnergyDevice) {
                if (!level.isClientSide) {
                    ItemStack dropStack = new ItemStack(block);

                    // SADECE yabancı MAKİNELERDE (kablo olmayanlarda) hafıza kopyala
                    if (isEnergyDevice && !isOurCable && !isForeignCable) {
                        be.saveToItem(dropStack, level.registryAccess());
                    }

                    // Bloğu kır ve efekti oynat
                    level.levelEvent(2001, pos, Block.getId(state));
                    level.removeBlock(pos, false);

                    // Eşyayı fiziksel olarak kucağına fırlat
                    ItemEntity dropEntity = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, dropStack);
                    dropEntity.setDefaultPickUpDelay();
                    level.addFreshEntity(dropEntity);
                }
                return InteractionResult.sidedSuccess(level.isClientSide);
            }
        }

        return InteractionResult.PASS;
    }
}