package com.kanka.elmscable.client;

import com.kanka.elmscable.CableBlock;
import com.kanka.elmscable.CableBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;

public class CableBlockEntityRenderer implements BlockEntityRenderer<CableBlockEntity> {

    // Yeşil enerjinin png dosyasının yolu. Karanlıkta parlayacak olan doku bu.
    private static final ResourceLocation ENERGY_TEXTURE = ResourceLocation.fromNamespaceAndPath("elms_cable", "textures/block/elms_standard_econduit_energy.png");

    public CableBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(CableBlockEntity entity, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        // Eğer içinde enerji yoksa hiçbir şey çizme (sıvı kaybolsun)
        if (entity.clientEnergy <= 0) return;

        BlockState state = entity.getBlockState();
        if (!(state.getBlock() instanceof CableBlock)) return;

        // Saydamlık (translucent) desteğiyle fırçamızı alıyoruz
        VertexConsumer buffer = bufferSource.getBuffer(RenderType.entityTranslucent(ENERGY_TEXTURE));

        // Borunun iç kalınlığı (Blockbench'teki energy_core ölçüleri: 7 ile 9 arası)
        float min = 7f / 16f;
        float max = 9f / 16f;

        // 1. Merkezdeki Enerji Çekirdeği (Her zaman çizilir)
        drawBox(poseStack, buffer, min, min, min, max, max, max, packedOverlay);

        // 2. Kollar (Eğer o yöne bağlantı varsa sıvı oraya doğru uzasın)
        if (isConnected(state, CableBlock.UP)) drawBox(poseStack, buffer, min, max, min, max, 1f, max, packedOverlay);
        if (isConnected(state, CableBlock.DOWN)) drawBox(poseStack, buffer, min, 0f, min, max, min, max, packedOverlay);
        if (isConnected(state, CableBlock.NORTH)) drawBox(poseStack, buffer, min, min, 0f, max, max, min, packedOverlay);
        if (isConnected(state, CableBlock.SOUTH)) drawBox(poseStack, buffer, min, min, max, max, max, 1f, packedOverlay);
        if (isConnected(state, CableBlock.EAST)) drawBox(poseStack, buffer, max, min, min, 1f, max, max, packedOverlay);
        if (isConnected(state, CableBlock.WEST)) drawBox(poseStack, buffer, 0f, min, min, min, max, max, packedOverlay);
    }

    private boolean isConnected(BlockState state, net.minecraft.world.level.block.state.properties.EnumProperty<CableBlock.ConnectionState> prop) {
        return state.getValue(prop) == CableBlock.ConnectionState.CABLE || state.getValue(prop) == CableBlock.ConnectionState.MACHINE;
    }

    // Bu metot bizim için 3 boyutlu yeşil sıvı küpleri çizer
    private void drawBox(PoseStack poseStack, VertexConsumer buffer, float minX, float minY, float minZ, float maxX, float maxY, float maxZ, int overlay) {
        // Alt (Y-)
        addVertex(poseStack, buffer, minX, minY, minZ, 0, 0, 0, -1, 0, overlay);
        addVertex(poseStack, buffer, maxX, minY, minZ, 1, 0, 0, -1, 0, overlay);
        addVertex(poseStack, buffer, maxX, minY, maxZ, 1, 1, 0, -1, 0, overlay);
        addVertex(poseStack, buffer, minX, minY, maxZ, 0, 1, 0, -1, 0, overlay);
        // Üst (Y+)
        addVertex(poseStack, buffer, minX, maxY, maxZ, 0, 1, 0, 1, 0, overlay);
        addVertex(poseStack, buffer, maxX, maxY, maxZ, 1, 1, 0, 1, 0, overlay);
        addVertex(poseStack, buffer, maxX, maxY, minZ, 1, 0, 0, 1, 0, overlay);
        addVertex(poseStack, buffer, minX, maxY, minZ, 0, 0, 0, 1, 0, overlay);
        // Kuzey (Z-)
        addVertex(poseStack, buffer, minX, maxY, minZ, 0, 0, 0, 0, -1, overlay);
        addVertex(poseStack, buffer, maxX, maxY, minZ, 1, 0, 0, 0, -1, overlay);
        addVertex(poseStack, buffer, maxX, minY, minZ, 1, 1, 0, 0, -1, overlay);
        addVertex(poseStack, buffer, minX, minY, minZ, 0, 1, 0, 0, -1, overlay);
        // Güney (Z+)
        addVertex(poseStack, buffer, minX, minY, maxZ, 0, 1, 0, 0, 1, overlay);
        addVertex(poseStack, buffer, maxX, minY, maxZ, 1, 1, 0, 0, 1, overlay);
        addVertex(poseStack, buffer, maxX, maxY, maxZ, 1, 0, 0, 0, 1, overlay);
        addVertex(poseStack, buffer, minX, maxY, maxZ, 0, 0, 0, 0, 1, overlay);
        // Batı (X-)
        addVertex(poseStack, buffer, minX, minY, minZ, 0, 1, -1, 0, 0, overlay);
        addVertex(poseStack, buffer, minX, minY, maxZ, 1, 1, -1, 0, 0, overlay);
        addVertex(poseStack, buffer, minX, maxY, maxZ, 1, 0, -1, 0, 0, overlay);
        addVertex(poseStack, buffer, minX, maxY, minZ, 0, 0, -1, 0, 0, overlay);
        // Doğu (X+)
        addVertex(poseStack, buffer, maxX, maxY, minZ, 0, 0, 1, 0, 0, overlay);
        addVertex(poseStack, buffer, maxX, maxY, maxZ, 1, 0, 1, 0, 0, overlay);
        addVertex(poseStack, buffer, maxX, minY, maxZ, 1, 1, 1, 0, 0, overlay);
        addVertex(poseStack, buffer, maxX, minY, minZ, 0, 1, 1, 0, 0, overlay);
    }

    private void addVertex(PoseStack poseStack, VertexConsumer buffer, float x, float y, float z, float u, float v, float nx, float ny, float nz, int overlay) {
        buffer.addVertex(poseStack.last().pose(), x, y, z)
                .setColor(255, 255, 255, 255) // Rengi bozma, tam geçir
                .setUv(u, v)
                .setOverlay(overlay)
                .setLight(15728880) // KRİTİK: 0xF000F0 değeri (Karanlıkta parlamasını sağlar!)
                .setNormal(poseStack.last(), nx, ny, nz);
    }
}