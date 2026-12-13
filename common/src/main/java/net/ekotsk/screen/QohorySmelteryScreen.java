package net.ekotsk.screen;

import net.ekotsk.ASOIAFMod;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public class QohorySmelteryScreen extends AbstractContainerScreen<QohorySmelteryMenu> {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(ASOIAFMod.MOD_ID, "textures/gui/qohory_smeltery.png");

    public QohorySmelteryScreen(QohorySmelteryMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos, y = this.topPos;
        g.blit(TEXTURE, x, y, 0, 0, imageWidth, imageHeight);
        renderProgressArrow(g, x, y);
        renderBurningFlame(g, x, y);
    }

    private void renderProgressArrow(GuiGraphics g, int x, int y) {
        if (menu.isCrafting()) {
            g.blit(TEXTURE, x + 53, y + 35, 176, 0, 22, menu.getScaledProgress());
        }
    }

    private void renderBurningFlame(GuiGraphics g, int x, int y) {
        if (menu.isBurning()) {
            int flameHeight = 14;
            int burnProgress = menu.getScaledBurnProgress();
            int yOffset = flameHeight - burnProgress;
            g.blit(TEXTURE, x + 95, y + 36 + yOffset, 198, yOffset, 14, burnProgress);
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        renderTooltip(g, mouseX, mouseY);
    }
}
