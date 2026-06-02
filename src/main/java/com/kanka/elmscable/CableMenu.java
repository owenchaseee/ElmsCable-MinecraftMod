package com.kanka.elmscable;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;

public class CableMenu extends AbstractContainerMenu {
    public final CableBlockEntity blockEntity;
    public final ContainerData data;

    // ANA KURUCU
    public CableMenu(int containerId, Inventory playerInventory, CableBlockEntity blockEntity, ContainerData data) {
        super(ElmsCable.CABLE_MENU.get(), containerId);
        this.blockEntity = blockEntity;
        this.data = data;
        this.addDataSlots(this.data); // Sunucu ve İstemci verilerini senkronize eder
    }

    // SUNUCU (Server) TARAFINDA AÇILIRKEN
    public CableMenu(int containerId, Inventory playerInventory, CableBlockEntity blockEntity) {
        this(containerId, playerInventory, blockEntity, new ContainerData() {
            @Override public int get(int index) { return index == 0 ? blockEntity.redstoneMode : blockEntity.ioMode; }
            @Override public void set(int index, int value) {
                if (index == 0) blockEntity.redstoneMode = value;
                else blockEntity.ioMode = value;
                blockEntity.setChanged();
            }
            @Override public int getCount() { return 2; }
        });
    }

    // İSTEMCİ (Görüntü) TARAFINDA AÇILIRKEN
    public CableMenu(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf extraData) {
        this(containerId, playerInventory, (CableBlockEntity) playerInventory.player.level().getBlockEntity(extraData.readBlockPos()), new SimpleContainerData(2));
    }

    // --- GUI'DEKİ BUTONLARA TIKLANDIĞINDA ÇALIŞACAK KISIM ---
    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id == 0) { // Redstone Butonu (0, 1, 2 döngüsü)
            this.data.set(0, (this.data.get(0) + 1) % 3);
            return true;
        } else if (id == 1) { // I/O Butonu (0, 1, 2, 3 döngüsü)
            this.data.set(1, (this.data.get(1) + 1) % 4);
            return true;
        }
        return false;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(ContainerLevelAccess.create(blockEntity.getLevel(), blockEntity.getBlockPos()), player, ElmsCable.STANDARD_ECONDUIT.get());
    }
}