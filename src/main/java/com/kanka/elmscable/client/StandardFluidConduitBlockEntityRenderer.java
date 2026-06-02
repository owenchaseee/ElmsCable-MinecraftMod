package com.kanka.elmscable.client;

import com.kanka.elmscable.StandardFluidConduitBlock;
import com.kanka.elmscable.StandardFluidConduitBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.fluids.FluidStack;

public class StandardFluidConduitBlockEntityRenderer implements BlockEntityRenderer<StandardFluidConduitBlockEntity> {

    public StandardFluidConduitBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(StandardFluidConduitBlockEntity entity, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, int packedOverlay) {

        // Sadece gerçek tankın içinde sıvı varsa çiz!
        FluidStack fluidStack = entity.transportBuffer.getFluid();
        if (fluidStack.isEmpty()) return;

        BlockState state = entity.getBlockState();
        if (!(state.getBlock() instanceof StandardFluidConduitBlock)) return;

        IClientFluidTypeExtensions clientFluid = IClientFluidTypeExtensions.of(fluidStack.getFluid());
        ResourceLocation fluidTexture = clientFluid.getStillTexture(fluidStack);
        TextureAtlasSprite sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(fluidTexture);

        int color = clientFluid.getTintColor(fluidStack);
        float a = ((color >> 24) & 0xFF) / 255.0f;
        float r = ((color >> 16) & 0xFF) / 255.0f;
        float g = ((color >> 8) & 0xFF) / 255.0f;
        float b = (color & 0xFF) / 255.0f;

        if (a < 0.1f) a = 1.0f;

        VertexConsumer buffer = bufferSource.getBuffer(RenderType.translucent());

        float min = 6.2f / 16f;
        float max = 9.8f / 16f;

        drawBox(poseStack, buffer, sprite, min, min, min, max, max, max, r, g, b, a, packedLight, packedOverlay);

        if (isConnected(state, Direction.DOWN)) drawBox(poseStack, buffer, sprite, min, 0.0f, min, max, min, max, r, g, b, a, packedLight, packedOverlay);
        if (isConnected(state, Direction.UP)) drawBox(poseStack, buffer, sprite, min, max, min, max, 1.0f, max, r, g, b, a, packedLight, packedOverlay);
        if (isConnected(state, Direction.NORTH)) drawBox(poseStack, buffer, sprite, min, min, 0.0f, max, max, min, r, g, b, a, packedLight, packedOverlay);
        if (isConnected(state, Direction.SOUTH)) drawBox(poseStack, buffer, sprite, min, min, max, max, max, 1.0f, r, g, b, a, packedLight, packedOverlay);
        if (isConnected(state, Direction.WEST)) drawBox(poseStack, buffer, sprite, 0.0f, min, min, min, max, max, r, g, b, a, packedLight, packedOverlay);
        if (isConnected(state, Direction.EAST)) drawBox(poseStack, buffer, sprite, max, min, min, 1.0f, max, max, r, g, b, a, packedLight, packedOverlay);
    }

    private boolean isConnected(BlockState state, Direction dir) {
        StandardFluidConduitBlock.ConnectionState conn = state.getValue(StandardFluidConduitBlock.getPropertyForDirection(dir));
        return conn == StandardFluidConduitBlock.ConnectionState.CABLE || conn == StandardFluidConduitBlock.ConnectionState.MACHINE;
    }

    private void drawBox(PoseStack poseStack, VertexConsumer buffer, TextureAtlasSprite sprite,
                         float x1, float y1, float z1, float x2, float y2, float z2,
                         float r, float g, float b, float a, int packedLight, int packedOverlay) {

        PoseStack.Pose pose = poseStack.last();

        float u1 = sprite.getU0();
        float u2 = sprite.getU1();
        float v1 = sprite.getV0();
        float v2 = sprite.getV1();

        addCustomVertex(pose, buffer, x2, y2, z1, u1, v1, r, g, b, a, packedLight, packedOverlay, 0, 0, -1);
        addCustomVertex(pose, buffer, x2, y1, z1, u1, v2, r, g, b, a, packedLight, packedOverlay, 0, 0, -1);
        addCustomVertex(pose, buffer, x1, y1, z1, u2, v2, r, g, b, a, packedLight, packedOverlay, 0, 0, -1);
        addCustomVertex(pose, buffer, x1, y2, z1, u2, v1, r, g, b, a, packedLight, packedOverlay, 0, 0, -1);

        addCustomVertex(pose, buffer, x1, y2, z2, u1, v1, r, g, b, a, packedLight, packedOverlay, 0, 0, 1);
        addCustomVertex(pose, buffer, x1, y1, z2, u1, v2, r, g, b, a, packedLight, packedOverlay, 0, 0, 1);
        addCustomVertex(pose, buffer, x2, y1, z2, u2, v2, r, g, b, a, packedLight, packedOverlay, 0, 0, 1);
        addCustomVertex(pose, buffer, x2, y2, z2, u2, v1, r, g, b, a, packedLight, packedOverlay, 0, 0, 1);

        addCustomVertex(pose, buffer, x2, y2, z2, u1, v1, r, g, b, a, packedLight, packedOverlay, 1, 0, 0);
        addCustomVertex(pose, buffer, x2, y1, z2, u1, v2, r, g, b, a, packedLight, packedOverlay, 1, 0, 0);
        addCustomVertex(pose, buffer, x2, y1, z1, u2, v2, r, g, b, a, packedLight, packedOverlay, 1, 0, 0);
        addCustomVertex(pose, buffer, x2, y2, z1, u2, v1, r, g, b, a, packedLight, packedOverlay, 1, 0, 0);

        addCustomVertex(pose, buffer, x1, y2, z1, u1, v1, r, g, b, a, packedLight, packedOverlay, -1, 0, 0);
        addCustomVertex(pose, buffer, x1, y1, z1, u1, v2, r, g, b, a, packedLight, packedOverlay, -1, 0, 0);
        addCustomVertex(pose, buffer, x1, y1, z2, u2, v2, r, g, b, a, packedLight, packedOverlay, -1, 0, 0);
        addCustomVertex(pose, buffer, x1, y2, z2, u2, v1, r, g, b, a, packedLight, packedOverlay, -1, 0, 0);

        addCustomVertex(pose, buffer, x1, y2, z1, u1, v1, r, g, b, a, packedLight, packedOverlay, 0, 1, 0);
        addCustomVertex(pose, buffer, x1, y2, z2, u1, v2, r, g, b, a, packedLight, packedOverlay, 0, 1, 0);
        addCustomVertex(pose, buffer, x2, y2, z2, u2, v2, r, g, b, a, packedLight, packedOverlay, 0, 1, 0);
        addCustomVertex(pose, buffer, x2, y2, z1, u2, v1, r, g, b, a, packedLight, packedOverlay, 0, 1, 0);

        addCustomVertex(pose, buffer, x1, y1, z2, u1, v1, r, g, b, a, packedLight, packedOverlay, 0, -1, 0);
        addCustomVertex(pose, buffer, x1, y1, z1, u1, v2, r, g, b, a, packedLight, packedOverlay, 0, -1, 0);
        addCustomVertex(pose, buffer, x2, y1, z1, u2, v2, r, g, b, a, packedLight, packedOverlay, 0, -1, 0);
        addCustomVertex(pose, buffer, x2, y1, z2, u2, v1, r, g, b, a, packedLight, packedOverlay, 0, -1, 0);
    }

    private void addCustomVertex(PoseStack.Pose pose, VertexConsumer buffer,
                                 float x, float y, float z, float u, float v,
                                 float r, float g, float b, float a,
                                 int packedLight, int packedOverlay,
                                 float nx, float ny, float nz) {
        buffer.addVertex(pose.pose(), x, y, z)
                .setColor(r, g, b, a)
                .setUv(u, v)
                .setOverlay(packedOverlay)
                .setLight(packedLight)
                .setNormal(pose, nx, ny, nz);
    }
}