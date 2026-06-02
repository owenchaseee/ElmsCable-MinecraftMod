package com.kanka.elmscable;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class StandardFluidConduitMenu extends AbstractContainerMenu {
    public final StandardFluidConduitBlockEntity blockEntity;
    public final ContainerData data;

    // Ekranda hangi sekmenin açık olduğunu tutacak değişken (GUI kısmında kullanacağız)
    public int activeTab = 0;

    public StandardFluidConduitMenu(int containerId, Inventory playerInventory, StandardFluidConduitBlockEntity blockEntity, ContainerData data) {
        // DİKKAT: ElmsCable sınıfında STANDARD_FLUID_CONDUIT_MENU'yü kaydettiğinden emin ol
        super(ElmsCable.STANDARD_FLUID_CONDUIT_MENU.get(), containerId);
        this.blockEntity = blockEntity;
        this.data = data;
        this.addDataSlots(this.data);

        // Filtre ve Yükseltme (Upgrade) slotları tamamen silindi!
        // Sadece 36'lık standart oyuncu envanteri slotları kaldı.

        // Oyuncu Envanteri (3x9)
        for (int i = 0; i < 3; ++i) {
            for (int j = 0; j < 9; ++j) {
                this.addSlot(new Slot(playerInventory, j + i * 9 + 9, 8 + j * 18, 84 + i * 18));
            }
        }
        // Oyuncu Hotbar (1x9)
        for (int k = 0; k < 9; ++k) {
            this.addSlot(new Slot(playerInventory, k, 8 + k * 18, 142));
        }
    }

    public StandardFluidConduitMenu(int containerId, Inventory playerInventory, StandardFluidConduitBlockEntity blockEntity) {
        this(containerId, playerInventory, blockEntity, new ContainerData() {
            @Override public int get(int index) {
                return index == 0 ? blockEntity.ioMode : blockEntity.redstoneMode;
            }
            @Override public void set(int index, int value) {
                if (index == 0) blockEntity.ioMode = value;
                else blockEntity.redstoneMode = value;
                blockEntity.setChanged();
            }
            @Override public int getCount() { return 2; } // Sadece IO ve Redstone verisi
        });
    }

    public StandardFluidConduitMenu(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf extraData) {
        this(containerId, playerInventory, (StandardFluidConduitBlockEntity) playerInventory.player.level().getBlockEntity(extraData.readBlockPos()), new SimpleContainerData(2));
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        // id 0: I/O Butonu (0=In/Out, 1=Extract, 2=Insert, 3=Off)
        if (id == 0) { data.set(0, (data.get(0) + 1) % 4); return true; }
        // id 1: Redstone Butonu (Filtre silindiği için id'si 1 oldu)
        else if (id == 1) { data.set(1, (data.get(1) + 1) % 3); return true; }
        return false;
    }

    @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }

    @Override
    public boolean stillValid(Player player) {
        // DİKKAT: ElmsCable sınıfında STANDARD_FLUID_CONDUIT bloğunun isminin tam uyuştuğundan emin ol
        return stillValid(ContainerLevelAccess.create(blockEntity.getLevel(), blockEntity.getBlockPos()), player, ElmsCable.STANDARD_FLUID_CONDUIT.get());
    }
}