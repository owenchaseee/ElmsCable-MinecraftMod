package com.kanka.elmscable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;

import java.util.HashSet;
import java.util.LinkedList;
import java.util.Queue;
import java.util.Set;

public class ItemConduitBlockEntity extends BlockEntity {

    private int tickCounter = 0;
    public Direction lastReceivedFrom = null;

    public int lastExtractedSlot = 0;

    public final ItemStackHandler transportBuffer = new ItemStackHandler(1) {
        @Override protected void onContentsChanged(int slot) { setChanged(); }
    };
    public final ItemStackHandler upgradeInventory = new ItemStackHandler(2) {
        @Override protected void onContentsChanged(int slot) { setChanged(); }
        @Override public boolean isItemValid(int slot, ItemStack stack) {
            if (slot == 0) return stack.getItem() == ElmsCable.SPEED_UPGRADE.get();
            return slot == 1 && stack.getItem() == ElmsCable.CAPACITY_UPGRADE.get();
        }
    };
    public final ItemStackHandler filterInventory = new ItemStackHandler(9) {
        @Override protected void onContentsChanged(int slot) { setChanged(); }
    };

    public int ioMode = 0;
    public int filterMode = 0;

    // --- YENİ: REDSTONE MODU EKLENDİ ---
    // 0 = Sürekli Çalış (Ignore), 1 = Sinyal Varsa Çalış (High), 2 = Sinyal Yoksa Çalış (Low)
    public int redstoneMode = 0;

    public ItemConduitBlockEntity(BlockPos pos, BlockState state) {
        super(ElmsCable.ITEM_CONDUIT_BLOCK_ENTITY_TYPE.get(), pos, state);
    }

    private final IItemHandler exposedHandler = new IItemHandler() {
        @Override public int getSlots() { return 1; }
        @Override public ItemStack getStackInSlot(int slot) { return transportBuffer.getStackInSlot(slot); }
        @Override public ItemStack insertItem(int slot, ItemStack stack, boolean sim) {
            if (ioMode == 2 || ioMode == 3 || !passesFilter(stack)) return stack;
            if (level == null) return stack;

            ItemStack leftoverSim = routeItemInNetwork(level, getBlockPos(), stack, true);
            int accepted = stack.getCount() - leftoverSim.getCount();

            if (accepted > 0) {
                if (!sim) {
                    ItemStack toRoute = stack.copy();
                    toRoute.setCount(accepted);
                    routeItemInNetwork(level, getBlockPos(), toRoute, false);
                }
                return leftoverSim;
            }
            return stack;
        }
        @Override public ItemStack extractItem(int slot, int amount, boolean sim) {
            if (ioMode == 1 || ioMode == 3) return ItemStack.EMPTY;
            return transportBuffer.extractItem(slot, amount, sim);
        }
        @Override public int getSlotLimit(int slot) { return 64; }
        @Override public boolean isItemValid(int slot, ItemStack stack) { return passesFilter(stack); }
    };

    public IItemHandler getItemHandler(Direction side) {
        if (side != null && this.level != null) {
            BlockState state = this.getBlockState();
            if (state.getBlock() instanceof ItemConduitBlock) {
                EnumProperty<ItemConduitBlock.ConnectionState> prop = ItemConduitBlock.getPropertyForDirection(side);
                if (state.getValue(prop) == ItemConduitBlock.ConnectionState.DISCONNECTED) {
                    return null;
                }
            }
        }
        return exposedHandler;
    }

    public boolean passesFilter(ItemStack stack) {
        boolean hasFilterItem = false;
        boolean matched = false;
        for (int i = 0; i < filterInventory.getSlots(); i++) {
            ItemStack fStack = filterInventory.getStackInSlot(i);
            if (!fStack.isEmpty()) {
                hasFilterItem = true;
                if (ItemStack.isSameItem(stack, fStack)) { matched = true; break; }
            }
        }
        if (!hasFilterItem) return true;
        return filterMode == 1 ? matched : !matched;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("transportBuffer", transportBuffer.serializeNBT(registries));
        tag.put("upgradeInventory", upgradeInventory.serializeNBT(registries));
        tag.put("filterInventory", filterInventory.serializeNBT(registries));
        tag.putInt("ioMode", ioMode);
        tag.putInt("filterMode", filterMode);
        tag.putInt("lastExtractedSlot", lastExtractedSlot);
        tag.putInt("redstoneMode", redstoneMode); // Redstone verisi kaydedildi
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("transportBuffer")) transportBuffer.deserializeNBT(registries, tag.getCompound("transportBuffer"));
        if (tag.contains("upgradeInventory")) upgradeInventory.deserializeNBT(registries, tag.getCompound("upgradeInventory"));
        if (tag.contains("filterInventory")) filterInventory.deserializeNBT(registries, tag.getCompound("filterInventory"));
        ioMode = tag.getInt("ioMode");
        filterMode = tag.getInt("filterMode");
        if (tag.contains("lastExtractedSlot")) lastExtractedSlot = tag.getInt("lastExtractedSlot");
        if (tag.contains("redstoneMode")) redstoneMode = tag.getInt("redstoneMode"); // Redstone verisi yüklendi
    }

    private static ItemStack routeItemInNetwork(Level level, BlockPos startPos, ItemStack stack, boolean simulate) {
        Set<BlockPos> visited = new HashSet<>();
        Queue<BlockPos> queue = new LinkedList<>();
        queue.add(startPos);
        visited.add(startPos);

        ItemStack remaining = stack.copy();

        while (!queue.isEmpty()) {
            BlockPos currentPos = queue.poll();
            BlockEntity currentBe = level.getBlockEntity(currentPos);
            if (!(currentBe instanceof ItemConduitBlockEntity)) continue;

            for (Direction dir : Direction.values()) {
                BlockState currentState = level.getBlockState(currentPos);
                if (currentState.getBlock() instanceof ItemConduitBlock) {
                    EnumProperty<ItemConduitBlock.ConnectionState> prop = ItemConduitBlock.getPropertyForDirection(dir);
                    if (currentState.getValue(prop) == ItemConduitBlock.ConnectionState.DISCONNECTED || currentState.getValue(prop) == ItemConduitBlock.ConnectionState.NONE) {
                        continue;
                    }
                }

                BlockPos neighborPos = currentPos.relative(dir);
                if (visited.contains(neighborPos)) continue;

                BlockEntity neighborBe = level.getBlockEntity(neighborPos);
                if (neighborBe == null) continue;

                if (neighborBe instanceof ItemConduitBlockEntity) {
                    queue.add(neighborPos);
                    visited.add(neighborPos);
                } else {
                    ItemConduitBlockEntity currentCable = (ItemConduitBlockEntity) currentBe;
                    if (currentCable.ioMode == 0 || currentCable.ioMode == 2) {

                        // --- YAPAY ZEKALI FIRIN PROTOKOLÜ (NeoForge 1.20.4+ Uyumlu) ---
                        if (neighborBe instanceof net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity) {
                            boolean isFuel = remaining.getBurnTime(net.minecraft.world.item.crafting.RecipeType.SMELTING) > 0;
                            boolean hasRecipe = false;

                            net.minecraft.world.item.crafting.SingleRecipeInput input = new net.minecraft.world.item.crafting.SingleRecipeInput(remaining);

                            if (neighborBe instanceof net.minecraft.world.level.block.entity.SmokerBlockEntity) {
                                hasRecipe = level.getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.SMOKING, input, level).isPresent();
                            } else if (neighborBe instanceof net.minecraft.world.level.block.entity.BlastFurnaceBlockEntity) {
                                hasRecipe = level.getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.BLASTING, input, level).isPresent();
                            } else {
                                hasRecipe = level.getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.SMELTING, input, level).isPresent();
                            }

                            if (!isFuel && !hasRecipe) {
                                visited.add(neighborPos);
                                continue;
                            }

                            if (isFuel) {
                                IItemHandler fuelHandler = level.getCapability(Capabilities.ItemHandler.BLOCK, neighborPos, level.getBlockState(neighborPos), neighborBe, Direction.NORTH);
                                if (fuelHandler != null) {
                                    remaining = ItemHandlerHelper.insertItem(fuelHandler, remaining, simulate);
                                    if (remaining.isEmpty()) return ItemStack.EMPTY;
                                }
                            }
                            if (hasRecipe) {
                                IItemHandler inputHandler = level.getCapability(Capabilities.ItemHandler.BLOCK, neighborPos, level.getBlockState(neighborPos), neighborBe, Direction.UP);
                                if (inputHandler != null) {
                                    remaining = ItemHandlerHelper.insertItem(inputHandler, remaining, simulate);
                                    if (remaining.isEmpty()) return ItemStack.EMPTY;
                                }
                            }

                        } else {
                            for (Direction checkDir : Direction.values()) {
                                IItemHandler handler = level.getCapability(Capabilities.ItemHandler.BLOCK, neighborPos, level.getBlockState(neighborPos), neighborBe, checkDir);
                                if (handler != null) {
                                    remaining = ItemHandlerHelper.insertItem(handler, remaining, simulate);
                                    if (remaining.isEmpty()) return ItemStack.EMPTY;
                                }
                            }
                        }
                    }
                    visited.add(neighborPos);
                }
            }
        }
        return remaining;
    }

    public static void tick(Level level, BlockPos pos, BlockState state, ItemConduitBlockEntity entity) {
        if (level.isClientSide) return;

        // --- YENİ: REDSTONE ÇALIŞMA KONTROLÜ ---
        boolean isPowered = level.hasNeighborSignal(pos);
        boolean canOperate = true;

        if (entity.redstoneMode == 1 && !isPowered) canOperate = false; // High modu (Sinyal istiyor ama sinyal yok)
        if (entity.redstoneMode == 2 && isPowered) canOperate = false;  // Low modu (Sinyal istemiyor ama sinyal var)

        // Eğer çalışma izni yoksa metodu iptal et, eşya çekme!
        if (!canOperate) return;

        entity.tickCounter++;
        int speed = entity.upgradeInventory.getStackInSlot(0).isEmpty() ? 12 : 4;
        if (entity.tickCounter % speed != 0) return;

        int currentCapacity = entity.upgradeInventory.getStackInSlot(1).isEmpty() ? 1 : 64;

        ItemStack bufferStack = entity.transportBuffer.getStackInSlot(0);
        if (!bufferStack.isEmpty()) {
            ItemStack remaining = routeItemInNetwork(level, pos, bufferStack, false);
            entity.transportBuffer.setStackInSlot(0, remaining);
        }

        if (entity.ioMode == 0 || entity.ioMode == 1) {
            for (Direction dir : Direction.values()) {
                EnumProperty<ItemConduitBlock.ConnectionState> prop = ItemConduitBlock.getPropertyForDirection(dir);
                if (state.getValue(prop) == ItemConduitBlock.ConnectionState.DISCONNECTED || state.getValue(prop) == ItemConduitBlock.ConnectionState.NONE) {
                    continue;
                }

                BlockPos extPos = pos.relative(dir);
                BlockEntity be = level.getBlockEntity(extPos);

                if (be != null && !(be instanceof ItemConduitBlockEntity)) {
                    IItemHandler handler = level.getCapability(Capabilities.ItemHandler.BLOCK, extPos, level.getBlockState(extPos), be, dir.getOpposite());
                    if (handler != null) {
                        int slots = handler.getSlots();

                        for (int j = 0; j < slots; j++) {
                            int i = (entity.lastExtractedSlot + 1 + j) % slots;

                            ItemStack extractSim = handler.extractItem(i, currentCapacity, true);
                            if (extractSim.isEmpty() || !entity.passesFilter(extractSim)) continue;

                            ItemStack remainingAfterSim = routeItemInNetwork(level, pos, extractSim.copy(), true);
                            int acceptedCount = extractSim.getCount() - remainingAfterSim.getCount();

                            if (acceptedCount > 0) {
                                ItemStack realExtracted = handler.extractItem(i, acceptedCount, false);
                                routeItemInNetwork(level, pos, realExtracted, false);

                                entity.lastExtractedSlot = i;
                                return;
                            }
                        }
                    }
                }
            }
        }
    }
}