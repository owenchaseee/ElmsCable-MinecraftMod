package com.kanka.elmscable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

public class StandardFluidConduitBlockEntity extends BlockEntity {

    private int tickCounter = 0;
    public Direction lastReceivedFrom = null;

    public FluidStack visualFluid = FluidStack.EMPTY;
    public int visualTimer = 0;
    public long lastSyncTime = 0;

    public final FluidTank transportBuffer = new FluidTank(4000) {
        @Override
        protected void onContentsChanged() {
            setChanged();
        }
    };

    public int ioMode = 0;
    public int redstoneMode = 0;

    public StandardFluidConduitBlockEntity(BlockPos pos, BlockState state) {
        super(ElmsCable.STANDARD_FLUID_CONDUIT_BLOCK_ENTITY_TYPE.get(), pos, state);
    }

    public void setVisualFluid(FluidStack fluid) {
        boolean wasEmpty = visualFluid.isEmpty() || !visualFluid.is(fluid.getFluid());
        visualFluid = fluid.copy();
        visualTimer = 40;

        if (level != null && !level.isClientSide) {
            long currentTime = level.getGameTime();
            if (wasEmpty || currentTime - lastSyncTime >= 10) {
                lastSyncTime = currentTime;
                setChanged();
                level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), 3);
            }
        }
    }

    private final IFluidHandler exposedHandler = new IFluidHandler() {
        @Override public int getTanks() { return transportBuffer.getTanks(); }
        @Override public FluidStack getFluidInTank(int tank) { return transportBuffer.getFluidInTank(tank); }
        @Override public int getTankCapacity(int tank) { return transportBuffer.getTankCapacity(tank); }
        @Override public boolean isFluidValid(int tank, FluidStack stack) { return true; }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            if (ioMode == 2 || ioMode == 3) return 0;
            return transportBuffer.fill(resource, action);
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            if (ioMode == 1 || ioMode == 3) return FluidStack.EMPTY;
            return transportBuffer.drain(resource, action);
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            if (ioMode == 1 || ioMode == 3) return FluidStack.EMPTY;
            return transportBuffer.drain(maxDrain, action);
        }
    };

    public IFluidHandler getFluidHandler(Direction side) {
        if (side != null && this.level != null) {
            BlockState state = this.getBlockState();
            if (state.getBlock() instanceof StandardFluidConduitBlock) {
                EnumProperty<StandardFluidConduitBlock.ConnectionState> prop = StandardFluidConduitBlock.getPropertyForDirection(side);
                if (state.getValue(prop) == StandardFluidConduitBlock.ConnectionState.DISCONNECTED) {
                    return null;
                }
            }
        }
        return exposedHandler;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("transportBuffer", transportBuffer.writeToNBT(registries, new CompoundTag()));
        tag.putInt("ioMode", ioMode);
        tag.putInt("redstoneMode", redstoneMode);
        if (lastReceivedFrom != null) {
            tag.putInt("lastReceivedFrom", lastReceivedFrom.get3DDataValue());
        }
        if (!visualFluid.isEmpty()) {
            FluidTank dummy = new FluidTank(1000);
            dummy.fill(visualFluid, IFluidHandler.FluidAction.EXECUTE);
            tag.put("visualDummy", dummy.writeToNBT(registries, new CompoundTag()));
        }
        tag.putInt("visualTimer", visualTimer);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("transportBuffer")) transportBuffer.readFromNBT(registries, tag.getCompound("transportBuffer"));
        ioMode = tag.getInt("ioMode");
        if (tag.contains("redstoneMode")) redstoneMode = tag.getInt("redstoneMode");
        if (tag.contains("lastReceivedFrom")) {
            lastReceivedFrom = Direction.from3DDataValue(tag.getInt("lastReceivedFrom"));
        } else {
            lastReceivedFrom = null;
        }

        visualTimer = tag.getInt("visualTimer");
        if (tag.contains("visualDummy")) {
            FluidTank dummy = new FluidTank(1000);
            dummy.readFromNBT(registries, tag.getCompound("visualDummy"));
            visualFluid = dummy.getFluid();
            visualTimer = 40;
        } else {
            visualFluid = FluidStack.EMPTY;
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        saveAdditional(tag, registries);
        return tag;
    }

    @Override
    public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider lookupProvider) {
        super.handleUpdateTag(tag, lookupProvider);
        loadAdditional(tag, lookupProvider);
    }

    private static boolean isDisconnected(BlockState state, Direction dir) {
        if (state.getBlock() instanceof StandardFluidConduitBlock) {
            EnumProperty<StandardFluidConduitBlock.ConnectionState> prop = StandardFluidConduitBlock.getPropertyForDirection(dir);
            return state.getValue(prop) == StandardFluidConduitBlock.ConnectionState.DISCONNECTED || state.getValue(prop) == StandardFluidConduitBlock.ConnectionState.NONE;
        }
        return false;
    }

    public static void tick(Level level, BlockPos pos, BlockState state, StandardFluidConduitBlockEntity entity) {
        if (entity.visualTimer > 0) {
            entity.visualTimer--;
            if (entity.visualTimer <= 0) {
                entity.visualFluid = FluidStack.EMPTY;
                if (!level.isClientSide) {
                    entity.setChanged();
                    level.sendBlockUpdated(pos, state, state, 3);
                }
            }
        }

        if (level.isClientSide) return;

        boolean isPowered = level.hasNeighborSignal(pos);
        boolean canOperate = true;

        if (entity.redstoneMode == 1 && !isPowered) canOperate = false;
        if (entity.redstoneMode == 2 && isPowered) canOperate = false;

        if (!canOperate) return;

        entity.tickCounter++;
        int speed = 5;
        if (entity.tickCounter % speed != 0) return;

        int currentCapacity = 100;

        // 1. ADIM: MAKİNEYE İT (INSERT) - Sıralama değişti!
        if (entity.ioMode == 0 || entity.ioMode == 2) {
            if (!entity.transportBuffer.isEmpty()) {
                for (Direction dir : Direction.values()) {
                    if (isDisconnected(state, dir)) continue;
                    BlockPos extPos = pos.relative(dir);
                    BlockEntity be = level.getBlockEntity(extPos);

                    if (be != null && !(be instanceof StandardFluidConduitBlockEntity)) {
                        IFluidHandler handler = level.getCapability(Capabilities.FluidHandler.BLOCK, extPos, level.getBlockState(extPos), be, dir.getOpposite());
                        if (handler != null) {
                            FluidStack pushStack = entity.transportBuffer.getFluid().copy();
                            pushStack.setAmount(Math.min(currentCapacity, pushStack.getAmount()));
                            int filled = handler.fill(pushStack, IFluidHandler.FluidAction.EXECUTE);
                            if (filled > 0) {
                                entity.transportBuffer.drain(filled, IFluidHandler.FluidAction.EXECUTE);
                                entity.setVisualFluid(pushStack);
                            }
                        }
                    }
                }
            }
        }

        // 2. ADIM: BORUDAN DİĞER BORUYA İLERLET (FİZİKSEL AKIŞ)
        if (!entity.transportBuffer.isEmpty()) {
            for (Direction dir : Direction.values()) {
                if (dir == entity.lastReceivedFrom) continue;
                if (isDisconnected(state, dir)) continue;

                BlockPos extPos = pos.relative(dir);
                BlockEntity be = level.getBlockEntity(extPos);

                if (be instanceof StandardFluidConduitBlockEntity neighborConduit) {
                    FluidStack pushStack = entity.transportBuffer.getFluid().copy();
                    pushStack.setAmount(Math.min(currentCapacity, pushStack.getAmount()));

                    int filled = neighborConduit.transportBuffer.fill(pushStack, IFluidHandler.FluidAction.EXECUTE);
                    if (filled > 0) {
                        entity.transportBuffer.drain(filled, IFluidHandler.FluidAction.EXECUTE);
                        neighborConduit.lastReceivedFrom = dir.getOpposite();

                        entity.setVisualFluid(pushStack);
                        neighborConduit.setVisualFluid(pushStack);
                        break;
                    }
                }
            }
        } else {
            entity.lastReceivedFrom = null;
        }

        // 3. ADIM: MAKİNEDEN ÇEK (EXTRACT) - En sona aldık! Artık sıvı fiilen boruda bekleyecek.
        if (entity.ioMode == 0 || entity.ioMode == 1) {
            if (entity.transportBuffer.getSpace() > 0) {
                for (Direction dir : Direction.values()) {
                    if (isDisconnected(state, dir)) continue;
                    BlockPos extPos = pos.relative(dir);
                    BlockEntity be = level.getBlockEntity(extPos);

                    if (be != null && !(be instanceof StandardFluidConduitBlockEntity)) {
                        IFluidHandler handler = level.getCapability(Capabilities.FluidHandler.BLOCK, extPos, level.getBlockState(extPos), be, dir.getOpposite());
                        if (handler != null) {
                            FluidStack extractSim = handler.drain(Math.min(currentCapacity, entity.transportBuffer.getSpace()), IFluidHandler.FluidAction.SIMULATE);
                            if (!extractSim.isEmpty()) {
                                FluidStack realExtracted = handler.drain(extractSim.getAmount(), IFluidHandler.FluidAction.EXECUTE);
                                entity.transportBuffer.fill(realExtracted, IFluidHandler.FluidAction.EXECUTE);
                                entity.setVisualFluid(realExtracted);
                                break;
                            }
                        }
                    }
                }
            }
        }
    }
}