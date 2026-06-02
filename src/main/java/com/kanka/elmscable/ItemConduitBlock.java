package com.kanka.elmscable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.capabilities.Capabilities;

public class ItemConduitBlock extends Block implements EntityBlock {

    public enum ConnectionState implements StringRepresentable {
        NONE("none"), CABLE("cable"), MACHINE("machine"), DISCONNECTED("disconnected");
        private final String name;
        ConnectionState(String name) { this.name = name; }
        @Override public String getSerializedName() { return this.name; }
    }

    public static final EnumProperty<ConnectionState> NORTH = EnumProperty.create("north", ConnectionState.class);
    public static final EnumProperty<ConnectionState> EAST = EnumProperty.create("east", ConnectionState.class);
    public static final EnumProperty<ConnectionState> SOUTH = EnumProperty.create("south", ConnectionState.class);
    public static final EnumProperty<ConnectionState> WEST = EnumProperty.create("west", ConnectionState.class);
    public static final EnumProperty<ConnectionState> UP = EnumProperty.create("up", ConnectionState.class);
    public static final EnumProperty<ConnectionState> DOWN = EnumProperty.create("down", ConnectionState.class);

    // --- YENİ REVİZE EDİLMİŞ HİTBOXLAR ---
    private static final VoxelShape CORE = Block.box(6.0D, 6.0D, 6.0D, 10.0D, 10.0D, 10.0D);
    private static final VoxelShape UP_ARM = Block.box(6.0D, 10.0D, 6.0D, 10.0D, 16.0D, 10.0D);
    private static final VoxelShape DOWN_ARM = Block.box(6.0D, 0.0D, 6.0D, 10.0D, 6.0D, 10.0D);
    private static final VoxelShape NORTH_ARM = Block.box(6.0D, 6.0D, 0.0D, 10.0D, 10.0D, 6.0D);
    private static final VoxelShape SOUTH_ARM = Block.box(6.0D, 6.0D, 10.0D, 10.0D, 10.0D, 16.0D);
    private static final VoxelShape EAST_ARM = Block.box(10.0D, 6.0D, 6.0D, 16.0D, 10.0D, 10.0D);
    private static final VoxelShape WEST_ARM = Block.box(0.0D, 6.0D, 6.0D, 6.0D, 10.0D, 10.0D);

    public ItemConduitBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(NORTH, ConnectionState.NONE).setValue(EAST, ConnectionState.NONE)
                .setValue(SOUTH, ConnectionState.NONE).setValue(WEST, ConnectionState.NONE)
                .setValue(UP, ConnectionState.NONE).setValue(DOWN, ConnectionState.NONE));
    }

    public static EnumProperty<ConnectionState> getPropertyForDirection(Direction dir) {
        return switch (dir) {
            case NORTH -> NORTH;
            case SOUTH -> SOUTH;
            case EAST -> EAST;
            case WEST -> WEST;
            case UP -> UP;
            case DOWN -> DOWN;
        };
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, net.minecraft.world.level.Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
        if (stack.getItem() == ElmsCable.ELM_WRENCH.get()) {
            if (!player.isShiftKeyDown()) {
                // BAĞLANTI ŞARTI TAMAMEN KALDIRILDI! Arayüz her zaman açılır.
                if (!level.isClientSide) {
                    BlockEntity be = level.getBlockEntity(pos);
                    if (be instanceof ItemConduitBlockEntity conduit) {
                        player.openMenu(new MenuProvider() {
                            @Override public Component getDisplayName() { return Component.literal("Standard Item Conduit"); }
                            @Override public AbstractContainerMenu createMenu(int id, Inventory inv, Player p) { return new ItemConduitMenu(id, inv, conduit); }
                        }, pos);
                    }
                }
                return ItemInteractionResult.SUCCESS;
            }
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(NORTH, EAST, SOUTH, WEST, UP, DOWN); }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        LevelAccessor level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        return this.defaultBlockState()
                .setValue(DOWN, getConnectionState(level, pos, Direction.DOWN))
                .setValue(UP, getConnectionState(level, pos, Direction.UP))
                .setValue(NORTH, getConnectionState(level, pos, Direction.NORTH))
                .setValue(SOUTH, getConnectionState(level, pos, Direction.SOUTH))
                .setValue(WEST, getConnectionState(level, pos, Direction.WEST))
                .setValue(EAST, getConnectionState(level, pos, Direction.EAST));
    }

    @Override
    public BlockState updateShape(BlockState state, Direction facing, BlockState facingState, LevelAccessor level, BlockPos currentPos, BlockPos facingPos) {
        EnumProperty<ConnectionState> prop = getPropertyForDirection(facing);
        if (state.getValue(prop) == ConnectionState.DISCONNECTED) {
            return state;
        }
        return state.setValue(prop, getConnectionState(level, currentPos, facing));
    }

    // --- YENİ EKLENTİ: KARŞILIKLI RIZA MANTIĞI ---
    private ConnectionState getConnectionState(LevelAccessor level, BlockPos pos, Direction dir) {
        BlockPos targetPos = pos.relative(dir);
        BlockState targetState = level.getBlockState(targetPos);

        // ZIRH EKLENDİ VE SADECE İTEM KABLOSUNA BAKIYOR
        EnumProperty<ConnectionState> oppositeProp = getPropertyForDirection(dir.getOpposite());
        if (targetState.getBlock() instanceof ItemConduitBlock && targetState.hasProperty(oppositeProp)) {
            if (targetState.getValue(oppositeProp) == ConnectionState.DISCONNECTED) {
                return ConnectionState.NONE;
            }
            return ConnectionState.CABLE;
        }

        if (level instanceof net.minecraft.world.level.Level realLevel) {
            BlockEntity be = realLevel.getBlockEntity(targetPos);
            // DİKKAT: ItemHandler.BLOCK olarak kontrol ediliyor, doğru!
            if (be != null && realLevel.getCapability(Capabilities.ItemHandler.BLOCK, targetPos, targetState, be, dir.getOpposite()) != null) {
                return ConnectionState.MACHINE;
            }
        }
        return ConnectionState.NONE;
    }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new ItemConduitBlockEntity(pos, state); }
    @Override public float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) { return 1.0f; }
    @Override public boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) { return true; }

    @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        VoxelShape shape = CORE;
        if (state.getValue(UP) == ConnectionState.CABLE || state.getValue(UP) == ConnectionState.MACHINE) shape = Shapes.or(shape, UP_ARM);
        if (state.getValue(DOWN) == ConnectionState.CABLE || state.getValue(DOWN) == ConnectionState.MACHINE) shape = Shapes.or(shape, DOWN_ARM);
        if (state.getValue(NORTH) == ConnectionState.CABLE || state.getValue(NORTH) == ConnectionState.MACHINE) shape = Shapes.or(shape, NORTH_ARM);
        if (state.getValue(SOUTH) == ConnectionState.CABLE || state.getValue(SOUTH) == ConnectionState.MACHINE) shape = Shapes.or(shape, SOUTH_ARM);
        if (state.getValue(EAST) == ConnectionState.CABLE || state.getValue(EAST) == ConnectionState.MACHINE) shape = Shapes.or(shape, EAST_ARM);
        if (state.getValue(WEST) == ConnectionState.CABLE || state.getValue(WEST) == ConnectionState.MACHINE) shape = Shapes.or(shape, WEST_ARM);
        return shape;
    }

    @Override public <T extends BlockEntity> net.minecraft.world.level.block.entity.BlockEntityTicker<T> getTicker(net.minecraft.world.level.Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide()) return null;
        return (lvl, p, st, be) -> { if (be instanceof ItemConduitBlockEntity conduit) { ItemConduitBlockEntity.tick(lvl, p, st, conduit); } };
    }
}