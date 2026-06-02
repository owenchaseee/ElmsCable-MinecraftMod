package com.kanka.elmscable;

import com.kanka.elmscable.network.CableConnectionPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.network.PacketDistributor;

public class CableScreen extends AbstractContainerScreen<CableMenu> {

    private static final ResourceLocation TEXTURE = ResourceLocation.parse("minecraft:textures/gui/container/dispenser.png");

    private boolean isConfigMode = false;
    private Button redstoneButton;
    private Button ioButton;
    private Button tabButton;

    private static final Direction[] DIRS = {Direction.UP, Direction.WEST, Direction.NORTH, Direction.EAST, Direction.DOWN, Direction.SOUTH};
    private static final int[][] OFFSETS = {
            {0, -22}, {-22, 0}, {0, 0}, {22, 0}, {-22, 22}, {0, 22}
    };

    public CableScreen(CableMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
    }

    @Override
    protected void init() {
        super.init();
        int x = (this.width - this.imageWidth) / 2;
        int y = (this.height - this.imageHeight) / 2;

        this.redstoneButton = this.addRenderableWidget(Button.builder(Component.literal("Redstone"), b -> {
            this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, 0);
        }).bounds(x + 8, y + 20, 160, 20).build());

        this.ioButton = this.addRenderableWidget(Button.builder(Component.literal("Mode"), b -> {
            this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, 1);
        }).bounds(x + 8, y + 45, 160, 20).build());

        this.tabButton = this.addRenderableWidget(Button.builder(Component.empty(), b -> {
            this.isConfigMode = !this.isConfigMode;
            this.redstoneButton.visible = !this.isConfigMode;
            this.ioButton.visible = !this.isConfigMode;
        }).bounds(x - 26, y + 10, 26, 26).build());
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (this.isConfigMode && this.minecraft.level != null) {
            int x = getGuiLeft();
            int y = getGuiTop();
            int centerX = x + 88;
            int centerY = y + 35;

            BlockState state = this.minecraft.level.getBlockState(this.menu.blockEntity.getBlockPos());

            for (int i = 0; i < DIRS.length; i++) {
                int bx = centerX + OFFSETS[i][0];
                int by = centerY + OFFSETS[i][1];

                if (mouseX >= bx && mouseX < bx + 20 && mouseY >= by && mouseY < by + 20) {
                    Direction dir = DIRS[i];
                    boolean isDisconnected = state.getValue(CableBlock.getPropertyForDirection(dir)) == CableBlock.ConnectionState.DISCONNECTED;

                    PacketDistributor.sendToServer(new CableConnectionPayload(this.menu.blockEntity.getBlockPos(), dir.get3DDataValue(), !isDisconnected));
                    this.minecraft.player.playSound(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK.value(), 1.0F, 1.0F);
                    return true;
                }
            }

            // TIKLAMA ZIRHI
            if (mouseY >= y + 15 && mouseY <= y + 77 && mouseX >= x + 6 && mouseX <= x + 170) {
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        int x = (width - imageWidth) / 2;
        int y = (height - imageHeight) / 2;
        guiGraphics.blit(TEXTURE, x, y, 0, 0, imageWidth, imageHeight);

        // UNUTTUĞUMUZ BETON ASTAR BURADA KANKA! Arkadaki 3x3 Dispenser yuvalarını tamamen gizler.
        guiGraphics.fill(x + 7, y + 15, x + 169, y + 75, 0xFFC6C6C6);
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        guiGraphics.drawString(this.font, this.isConfigMode ? "Connections" : this.title.getString(), this.titleLabelX, this.titleLabelY, 4210752, false);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        int rs = this.menu.data.get(0);
        this.redstoneButton.setMessage(Component.literal("RS: " + (rs == 0 ? "Ignored" : rs == 1 ? "Required" : "Disabled")));
        int io = this.menu.data.get(1);
        this.ioButton.setMessage(Component.literal("IO: " + (io == 0 ? "In/Out" : io == 1 ? "In Only" : io == 2 ? "Out Only" : "Disabled")));

        super.render(guiGraphics, mouseX, mouseY, partialTick);

        int x = (width - imageWidth) / 2;
        int y = (height - imageHeight) / 2;
        boolean customTooltipDrawn = false;

        if (this.isConfigMode && this.minecraft.level != null) {
            guiGraphics.pose().pushPose();
            guiGraphics.pose().translate(0, 0, 300);

            guiGraphics.fill(x + 6, y + 15, x + 170, y + 77, 0xFFC6C6C6);

            int centerX = x + 88;
            int centerY = y + 35;
            BlockPos centerPos = this.menu.blockEntity.getBlockPos();
            BlockState centerState = this.minecraft.level.getBlockState(centerPos);

            for (int i = 0; i < DIRS.length; i++) {
                Direction dir = DIRS[i];
                int bx = centerX + OFFSETS[i][0];
                int by = centerY + OFFSETS[i][1];

                boolean isDisconnected = centerState.getValue(CableBlock.getPropertyForDirection(dir)) == CableBlock.ConnectionState.DISCONNECTED;
                int bgColor = isDisconnected ? 0xFF8B0000 : 0xFF2A52BE;

                guiGraphics.fill(bx, by, bx + 20, by + 20, 0xFF000000);
                guiGraphics.fill(bx + 1, by + 1, bx + 19, by + 19, bgColor);

                BlockPos neighborPos = centerPos.relative(dir);
                BlockState neighborState = this.minecraft.level.getBlockState(neighborPos);

                if (!neighborState.isAir()) {
                    guiGraphics.renderItem(new ItemStack(neighborState.getBlock()), bx + 2, by + 2);
                }

                if (mouseX >= bx && mouseX < bx + 20 && mouseY >= by && mouseY < by + 20) {
                    guiGraphics.fill(bx + 1, by + 1, bx + 19, by + 19, 0x60FFFFFF);

                    // ÇOK SATIRLI VE İNGİLİZCE TOOLTIP
                    java.util.List<Component> tooltipLines = new java.util.ArrayList<>();
                    String statusText = isDisconnected ? "Disconnected (Click to Connect)" : "Connected (Click to Disconnect)";
                    tooltipLines.add(Component.literal(statusText).withStyle(net.minecraft.ChatFormatting.GRAY));

                    if (!neighborState.isAir()) {
                        tooltipLines.add(new ItemStack(neighborState.getBlock()).getHoverName().copy().withStyle(net.minecraft.ChatFormatting.YELLOW));
                    }

                    guiGraphics.renderComponentTooltip(this.font, tooltipLines, mouseX, mouseY);
                    customTooltipDrawn = true;
                }
            }
            guiGraphics.pose().popPose();
        }

        if (this.tabButton != null && this.tabButton.visible) {
            int cx = this.tabButton.getX() + 13;
            int cy = this.tabButton.getY() + 13;
            int color = 0xFF555555;
            guiGraphics.fill(cx - 1, cy - 1, cx + 2, cy + 2, color);
            guiGraphics.fill(cx - 5, cy - 1, cx - 2, cy + 2, color);
            guiGraphics.fill(cx + 3, cy - 1, cx + 6, cy + 2, color);
            guiGraphics.fill(cx - 1, cy - 5, cx + 2, cy - 2, color);
            guiGraphics.fill(cx - 1, cy + 3, cx + 2, cy + 6, color);
        }

        if (!customTooltipDrawn) {
            if (this.isConfigMode && mouseY >= getGuiTop() + 15 && mouseY <= getGuiTop() + 77 && mouseX >= getGuiLeft() + 6 && mouseX <= getGuiLeft() + 170) {
                // Tıklanmayan kısımların ipuçları gizlenir
            } else {
                this.renderTooltip(guiGraphics, mouseX, mouseY);
            }
        }
    }
}