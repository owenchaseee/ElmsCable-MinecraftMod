package com.kanka.elmscable;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.SlotItemHandler;

public class ItemConduitMenu extends AbstractContainerMenu {
    public final ItemConduitBlockEntity blockEntity;
    public final ContainerData data;

    // Ekranda hangi sekmenin açık olduğunu tutacak değişken
    public int activeTab = 0;

    public ItemConduitMenu(int containerId, Inventory playerInventory, ItemConduitBlockEntity blockEntity, ContainerData data) {
        super(ElmsCable.ITEM_CONDUIT_MENU.get(), containerId);
        this.blockEntity = blockEntity;
        this.data = data;
        this.addDataSlots(this.data);

        // Slot 0 ve 1 (Upgrades - SADECE TAB 1'DE AKTİF)
        this.addSlot(new SlotItemHandler(blockEntity.upgradeInventory, 0, 44, 35) {
            @Override public boolean isActive() { return activeTab == 1; }
        });
        this.addSlot(new SlotItemHandler(blockEntity.upgradeInventory, 1, 116, 35) {
            @Override public boolean isActive() { return activeTab == 1; }
        });

        // Slot 2'den 10'a kadar (Filtreler - SADECE TAB 0'DA AKTİF)
        for (int i = 0; i < 3; ++i) {
            for (int j = 0; j < 3; ++j) {
                this.addSlot(new SlotItemHandler(blockEntity.filterInventory, j + i * 3, 62 + j * 18, 18 + i * 18) {
                    @Override public boolean isActive() { return activeTab == 0; }
                });
            }
        }

        // Slot 11'den itibaren (Oyuncu Envanteri - HER ZAMAN AKTİF)
        for (int i = 0; i < 3; ++i) {
            for (int j = 0; j < 9; ++j) {
                this.addSlot(new Slot(playerInventory, j + i * 9 + 9, 8 + j * 18, 84 + i * 18));
            }
        }
        for (int k = 0; k < 9; ++k) {
            this.addSlot(new Slot(playerInventory, k, 8 + k * 18, 142));
        }
    }

    public ItemConduitMenu(int containerId, Inventory playerInventory, ItemConduitBlockEntity blockEntity) {
        this(containerId, playerInventory, blockEntity, new ContainerData() {
            @Override public int get(int index) {
                if (index == 0) return blockEntity.ioMode;
                if (index == 1) return blockEntity.filterMode;
                return blockEntity.redstoneMode;
            }
            @Override public void set(int index, int value) {
                if (index == 0) blockEntity.ioMode = value;
                else if (index == 1) blockEntity.filterMode = value;
                else blockEntity.redstoneMode = value;
                blockEntity.setChanged();
            }
            @Override public int getCount() { return 3; }
        });
    }

    public ItemConduitMenu(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf extraData) {
        this(containerId, playerInventory, (ItemConduitBlockEntity) playerInventory.player.level().getBlockEntity(extraData.readBlockPos()), new SimpleContainerData(3));
    }

    @Override
    public void clicked(int slotId, int button, ClickType clickType, Player player) {
        // Eğer tıklanan slot bizim 3x3 Filtre slotlarımızdan biriyse (Index 2 ile 10 arası)
        if (slotId >= 2 && slotId <= 10) {
            Slot slot = this.slots.get(slotId);

            // Eğer o an o sekmede değilsek, hayalet slot işlemini de iptal et
            if (!slot.isActive()) return;

            ItemStack carried = this.getCarried();

            if (!carried.isEmpty()) {
                ItemStack ghostItem = carried.copy();
                ghostItem.setCount(1);
                slot.set(ghostItem);
            } else {
                slot.set(ItemStack.EMPTY);
            }
            return;
        }
        super.clicked(slotId, button, clickType, player);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id == 0) { data.set(0, (data.get(0) + 1) % 4); return true; }
        else if (id == 1) { data.set(1, (data.get(1) + 1) % 2); return true; }
        else if (id == 2) { data.set(2, (data.get(2) + 1) % 3); return true; }
        return false;
    }

    @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(ContainerLevelAccess.create(blockEntity.getLevel(), blockEntity.getBlockPos()), player, ElmsCable.STANDARD_ITEM_CONDUIT.get());
    }
}