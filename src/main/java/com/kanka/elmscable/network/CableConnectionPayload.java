package com.kanka.elmscable.network;

import com.kanka.elmscable.CableBlock;
import com.kanka.elmscable.ItemConduitBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record CableConnectionPayload(BlockPos pos, int dirIndex, boolean disconnect) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<CableConnectionPayload> TYPE = new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath("elms_cable", "cable_connection"));

    public static final StreamCodec<FriendlyByteBuf, CableConnectionPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, CableConnectionPayload::pos,
            ByteBufCodecs.INT, CableConnectionPayload::dirIndex,
            ByteBufCodecs.BOOL, CableConnectionPayload::disconnect,
            CableConnectionPayload::new
    );

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public void handle(IPayloadContext context) {
        context.enqueueWork(() -> {
            Player player = context.player();
            if (player == null) return;

            Level level = player.level();
            if (level != null && level.hasChunkAt(pos)) {
                BlockState state = level.getBlockState(pos);
                Direction dir = Direction.from3DDataValue(dirIndex);

                if (state.getBlock() instanceof CableBlock) {
                    EnumProperty<CableBlock.ConnectionState> prop = CableBlock.getPropertyForDirection(dir);
                    // Önce durumu ayarla (Kopuk veya Boş)
                    CableBlock.ConnectionState newState = disconnect ? CableBlock.ConnectionState.DISCONNECTED : CableBlock.ConnectionState.NONE;
                    level.setBlock(pos, state.setValue(prop, newState), 3);

                    // EĞER GERİ BAĞLANIYORSAK, BLOĞA ETRAFINI KONTROL ETMESİNİ SÖYLE!
                    if (!disconnect) {
                        BlockState updated = level.getBlockState(pos);
                        BlockState fixed = updated.updateShape(dir, level.getBlockState(pos.relative(dir)), level, pos, pos.relative(dir));
                        level.setBlock(pos, fixed, 3);
                    }
                }
                else if (state.getBlock() instanceof ItemConduitBlock) {
                    EnumProperty<ItemConduitBlock.ConnectionState> prop = ItemConduitBlock.getPropertyForDirection(dir);
                    ItemConduitBlock.ConnectionState newState = disconnect ? ItemConduitBlock.ConnectionState.DISCONNECTED : ItemConduitBlock.ConnectionState.NONE;
                    level.setBlock(pos, state.setValue(prop, newState), 3);

                    if (!disconnect) {
                        BlockState updated = level.getBlockState(pos);
                        BlockState fixed = updated.updateShape(dir, level.getBlockState(pos.relative(dir)), level, pos, pos.relative(dir));
                        level.setBlock(pos, fixed, 3);
                    }
                }
            }
        });
    }
}