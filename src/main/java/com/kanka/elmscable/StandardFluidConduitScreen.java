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
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.network.PacketDistributor;

public class StandardFluidConduitScreen extends AbstractContainerScreen<StandardFluidConduitMenu> {

    private static final ResourceLocation TEXTURE = ResourceLocation.parse("minecraft:textures/gui/container/dispenser.png");

    // 0 = Ana Menü (I/O), 1 = Bağlantılar, 2 = Redstone
    private int currentTab = 0;

    private Button ioButton;

    private Button tabMainButton;
    private Button tabConnButton;
    private Button tabRsButton;

    private Button redstoneModeButton;

    private static final Direction[] DIRS = {Direction.UP, Direction.WEST, Direction.NORTH, Direction.EAST, Direction.DOWN, Direction.SOUTH};
    private static final int[][] OFFSETS = {
            {0, -22}, {-22, 0}, {0, 0}, {22, 0}, {-22, 22}, {0, 22}
    };

    public StandardFluidConduitScreen(StandardFluidConduitMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
    }

    @Override
    protected void init() {
        super.init();
        int x = (this.width - this.imageWidth) / 2;
        int y = (this.height - this.imageHeight) / 2;

        // I/O Butonunu tam ortaya aldım çünkü başka ayar kalmadı :)
        this.ioButton = this.addRenderableWidget(Button.builder(Component.literal("I/O"), b -> {
            this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, 0);
        }).bounds(x + 63, y + 35, 50, 20).build());

        // Sekmeler (Upgrade ve Filter silinince yukarı kaydılar)
        this.tabMainButton = this.addRenderableWidget(Button.builder(Component.empty(), b -> setTab(0)).bounds(x - 22, y + 8, 22, 22).build());
        this.tabConnButton = this.addRenderableWidget(Button.builder(Component.empty(), b -> setTab(1)).bounds(x - 22, y + 32, 22, 22).build());
        this.tabRsButton = this.addRenderableWidget(Button.builder(Component.empty(), b -> setTab(2)).bounds(x - 22, y + 56, 22, 22).build());

        this.redstoneModeButton = this.addRenderableWidget(Button.builder(Component.literal("Redstone: Ignore"), b -> {
            // DİKKAT: Redstone verisi artık 1. ID'de
            this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, 1);
        }).bounds(x + 38, y + 40, 100, 20).build());

        setTab(0);
    }

    private void setTab(int tab) {
        this.currentTab = tab;
        this.menu.activeTab = tab;

        this.ioButton.visible = (tab == 0);
        this.redstoneModeButton.visible = (tab == 2);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int x = getGuiLeft();
        int y = getGuiTop();

        if (this.currentTab == 1 && this.minecraft.level != null) {
            int centerX = x + 88;
            int centerY = y + 35;
            BlockState state = this.minecraft.level.getBlockState(this.menu.blockEntity.getBlockPos());

            for (int i = 0; i < DIRS.length; i++) {
                int bx = centerX + OFFSETS[i][0];
                int by = centerY + OFFSETS[i][1];

                if (mouseX >= bx && mouseX < bx + 20 && mouseY >= by && mouseY < by + 20) {
                    Direction dir = DIRS[i];
                    boolean isDisconnected = state.getValue(StandardFluidConduitBlock.getPropertyForDirection(dir)) == StandardFluidConduitBlock.ConnectionState.DISCONNECTED;

                    PacketDistributor.sendToServer(new CableConnectionPayload(this.menu.blockEntity.getBlockPos(), dir.get3DDataValue(), !isDisconnected));
                    this.minecraft.player.playSound(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK.value(), 1.0F, 1.0F);
                    return true;
                }
            }
        }

        // Boşluğa tıklama engeli (Bağlantı ve Redstone ekranlarındayken)
        if ((this.currentTab == 1 || this.currentTab == 2) && mouseY >= y + 15 && mouseY <= y + 77 && mouseX >= x + 6 && mouseX <= x + 170) {
            if (this.currentTab == 2 && this.redstoneModeButton.isMouseOver(mouseX, mouseY)) {
                return super.mouseClicked(mouseX, mouseY, button);
            }
            return true;
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        int x = (width - imageWidth) / 2;
        int y = (height - imageHeight) / 2;
        guiGraphics.blit(TEXTURE, x, y, 0, 0, imageWidth, imageHeight);

        // Sekme 0'da slot kalmadığı için o alanı gri ile kapatıyoruz ki temiz dursun
        guiGraphics.fill(x + 6, y + 15, x + 170, y + 77, 0xFFC6C6C6);
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        if (this.currentTab == 1) {
            guiGraphics.drawString(this.font, "Connections", this.titleLabelX, this.titleLabelY, 4210752, false);
        } else if (this.currentTab == 2) {
            guiGraphics.drawString(this.font, "Redstone", this.titleLabelX, this.titleLabelY, 4210752, false);
        } else {
            guiGraphics.drawString(this.font, "Configuration", 8, 7, 4210752, false);
        }
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        int io = this.menu.data.get(0);
        this.ioButton.setMessage(Component.literal(io == 0 ? "In/Out" : io == 1 ? "Extract" : io == 2 ? "Insert" : "Off"));

        // Redstone verisi artık 1 numaralı datadan geliyor
        int rs = this.menu.data.get(1);
        this.redstoneModeButton.setMessage(Component.literal(rs == 0 ? "Ignore" : rs == 1 ? "High (Needs Signal)" : "Low (No Signal)"));

        super.render(guiGraphics, mouseX, mouseY, partialTick);

        int x = (width - imageWidth) / 2;
        int y = (height - imageHeight) / 2;
        boolean customTooltipDrawn = false;

        if ((this.currentTab == 1 || this.currentTab == 2) && this.minecraft.level != null) {
            guiGraphics.pose().pushPose();
            guiGraphics.pose().translate(0, 0, 300);

            if (this.currentTab == 1) {
                int centerX = x + 88;
                int centerY = y + 35;
                BlockPos centerPos = this.menu.blockEntity.getBlockPos();
                BlockState centerState = this.minecraft.level.getBlockState(centerPos);

                for (int i = 0; i < DIRS.length; i++) {
                    Direction dir = DIRS[i];
                    int bx = centerX + OFFSETS[i][0];
                    int by = centerY + OFFSETS[i][1];

                    boolean isDisconnected = centerState.getValue(StandardFluidConduitBlock.getPropertyForDirection(dir)) == StandardFluidConduitBlock.ConnectionState.DISCONNECTED;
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
            } else if (this.currentTab == 2) {
                guiGraphics.drawCenteredString(this.font, "Redstone Activation", x + imageWidth / 2, y + 25, 0xFFFFFF);
                this.redstoneModeButton.render(guiGraphics, mouseX, mouseY, partialTick);
            }

            guiGraphics.pose().popPose();
        }

        // --- AKTİF SEKMEYİ BELİRLEME ---
        int activeTabY = this.currentTab == 0 ? this.tabMainButton.getY() : this.currentTab == 1 ? this.tabConnButton.getY() : this.tabRsButton.getY();
        guiGraphics.fill(x - 22, activeTabY, x - 20, activeTabY + 22, 0xFFFFFFFF);

        // İkonlar: Kova (Sıvı IO), İngiliz Anahtarı, Redstone
        guiGraphics.renderItem(new ItemStack(Items.BUCKET), this.tabMainButton.getX() + 3, this.tabMainButton.getY() + 3);
        guiGraphics.renderItem(new ItemStack(ElmsCable.ELM_WRENCH.get()), this.tabConnButton.getX() + 3, this.tabConnButton.getY() + 3);
        guiGraphics.renderItem(new ItemStack(Items.REDSTONE), this.tabRsButton.getX() + 3, this.tabRsButton.getY() + 3);

        if (!customTooltipDrawn) {
            if ((this.currentTab == 1 || this.currentTab == 2) && mouseY >= getGuiTop() + 15 && mouseY <= getGuiTop() + 77 && mouseX >= getGuiLeft() + 6 && mouseX <= getGuiLeft() + 170) {
            } else {
                this.renderTooltip(guiGraphics, mouseX, mouseY);
            }
        }
    }
}