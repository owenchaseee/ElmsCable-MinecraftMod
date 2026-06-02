package com.kanka.elmscable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.EnergyStorage;
import net.neoforged.neoforge.energy.IEnergyStorage;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;
import java.util.Set;

public class CableBlockEntity extends BlockEntity {

    public int redstoneMode = 0;
    public int ioMode = 0;
    public int clientEnergy = 0;

    private final EnergyStorage energyStorage = new EnergyStorage(64000, 8000, 8000) {
        @Override
        public int receiveEnergy(int maxReceive, boolean simulate) {
            int received = super.receiveEnergy(maxReceive, simulate);
            if (received > 0 && !simulate) {
                setChanged();
                syncToClient();
            }
            return received;
        }
        @Override
        public int extractEnergy(int maxExtract, boolean simulate) {
            int extracted = super.extractEnergy(maxExtract, simulate);
            if (extracted > 0 && !simulate) {
                setChanged();
                syncToClient();
            }
            return extracted;
        }
    };

    private final IEnergyStorage machineStorage = new IEnergyStorage() {
        @Override public int receiveEnergy(int maxReceive, boolean simulate) {
            if (ioMode == 2 || ioMode == 3) return 0;
            return energyStorage.receiveEnergy(maxReceive, simulate);
        }
        @Override public int extractEnergy(int maxExtract, boolean simulate) {
            if (ioMode == 1 || ioMode == 3) return 0;
            return energyStorage.extractEnergy(maxExtract, simulate);
        }
        @Override public int getEnergyStored() { return energyStorage.getEnergyStored(); }
        @Override public int getMaxEnergyStored() { return energyStorage.getMaxEnergyStored(); }
        @Override public boolean canExtract() { return ioMode != 1 && ioMode != 3 && energyStorage.canExtract(); }
        @Override public boolean canReceive() { return ioMode != 2 && ioMode != 3 && energyStorage.canReceive(); }
    };

    public CableBlockEntity(BlockPos pos, BlockState state) {
        super(ElmsCable.CABLE_BLOCK_ENTITY_TYPE.get(), pos, state);
    }

    public int getEnergyStored() { return this.energyStorage.getEnergyStored(); }

    public IEnergyStorage getEnergyStorage(Direction side) {
        if (side != null && this.level != null) {
            BlockState state = this.getBlockState();
            if (state.getBlock() instanceof CableBlock) {
                EnumProperty<CableBlock.ConnectionState> prop = CableBlock.getPropertyForDirection(side);
                if (state.getValue(prop) == CableBlock.ConnectionState.DISCONNECTED) return null;
            }
            BlockEntity neighbor = this.level.getBlockEntity(this.getBlockPos().relative(side));
            if (neighbor instanceof CableBlockEntity) return energyStorage;
            return machineStorage;
        }
        return energyStorage;
    }

    public static void tick(Level level, BlockPos pos, BlockState state, CableBlockEntity entity) {
        if (level.isClientSide) return;
        if (entity.redstoneMode == 1 && !level.hasNeighborSignal(pos)) return;
        if (entity.redstoneMode == 2) return;

        IEnergyStorage myEnergy = entity.energyStorage;

        if (entity.ioMode == 0 || entity.ioMode == 1) {
            for (Direction dir : Direction.values()) {
                if (state.getValue(CableBlock.getPropertyForDirection(dir)) == CableBlock.ConnectionState.DISCONNECTED) continue;
                BlockPos neighborPos = pos.relative(dir);
                BlockEntity neighborBe = level.getBlockEntity(neighborPos);
                if (neighborBe != null && !(neighborBe instanceof CableBlockEntity)) {
                    IEnergyStorage neighborEnergy = level.getCapability(Capabilities.EnergyStorage.BLOCK, neighborPos, level.getBlockState(neighborPos), neighborBe, dir.getOpposite());
                    if (neighborEnergy != null && neighborEnergy.canExtract()) {
                        int maxPull = myEnergy.receiveEnergy(8000, true);
                        if (maxPull > 0) {
                            int extracted = neighborEnergy.extractEnergy(maxPull, false);
                            if (extracted > 0) myEnergy.receiveEnergy(extracted, false);
                        }
                    }
                }
            }
        }

        if (myEnergy.getEnergyStored() <= 0) return;

        if (entity.ioMode == 0 || entity.ioMode == 2) {
            Set<BlockPos> visited = new HashSet<>();
            Queue<BlockPos> queue = new LinkedList<>();
            List<IEnergyStorage> validReceivers = new ArrayList<>();
            queue.add(pos);
            visited.add(pos);
            int maxCableLength = 64;
            int searched = 0;
            while (!queue.isEmpty() && searched < maxCableLength) {
                BlockPos currentPos = queue.poll();
                searched++;
                BlockState currentState = level.getBlockState(currentPos);
                for (Direction dir : Direction.values()) {
                    if (currentState.getBlock() instanceof CableBlock) {
                        if (currentState.getValue(CableBlock.getPropertyForDirection(dir)) == CableBlock.ConnectionState.DISCONNECTED) continue;
                    }
                    BlockPos nextPos = currentPos.relative(dir);
                    if (visited.contains(nextPos)) continue;
                    BlockEntity nextBe = level.getBlockEntity(nextPos);
                    if (nextBe == null) continue;
                    visited.add(nextPos);
                    if (nextBe instanceof CableBlockEntity) {
                        queue.add(nextPos);
                    } else {
                        IEnergyStorage receiverEnergy = level.getCapability(Capabilities.EnergyStorage.BLOCK, nextPos, level.getBlockState(nextPos), nextBe, dir.getOpposite());
                        if (receiverEnergy != null && receiverEnergy.canReceive()) validReceivers.add(receiverEnergy);
                    }
                }
            }
            if (!validReceivers.isEmpty()) {
                int totalEnergy = myEnergy.getEnergyStored();
                int energyPerMachine = totalEnergy / validReceivers.size();
                for (IEnergyStorage receiver : validReceivers) {
                    int maxPush = Math.min(energyPerMachine, 8000);
                    int accepted = receiver.receiveEnergy(maxPush, false);
                    myEnergy.extractEnergy(accepted, false);
                }
            }
        }
    }

    private void syncToClient() {
        if (this.level != null && !this.level.isClientSide) {
            this.level.sendBlockUpdated(this.getBlockPos(), this.getBlockState(), this.getBlockState(), 3);
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        saveAdditional(tag, registries);
        return tag;
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("energy", energyStorage.getEnergyStored());
        tag.putInt("redstoneMode", redstoneMode);
        tag.putInt("ioMode", ioMode);
    }

    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        energyStorage.receiveEnergy(tag.getInt("energy"), false);
        this.clientEnergy = tag.getInt("energy");
        this.redstoneMode = tag.getInt("redstoneMode");
        this.ioMode = tag.getInt("ioMode");
    }

    @Override
    public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider registries) {
        super.handleUpdateTag(tag, registries);
        if (tag != null) {
            this.clientEnergy = tag.getInt("energy");
        }
    }

}