package net.ekotsk.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.ekotsk.ASOIAFMod;
import net.ekotsk.recipe.QohoryAnvilRecipe;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public class QohoryAnvilScreen extends AbstractContainerScreen<QohoryAnvilMenu> {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(ASOIAFMod.MOD_ID, "textures/gui/qohory_anvil.png");

    // Сетка рецептов (слева)
    private static final int GRID_X = 12;
    private static final int GRID_Y = 17;
    private static final int CELL_SIZE = 14;

    // Скроллбар (по образу Loom: 12×15 на дорожке высотой 56)
    private static final int SCROLLER_WIDTH = 12;
    private static final int SCROLLER_HEIGHT = 15;
    private static final int SCROLLER_X = 74;
    private static final int SCROLLER_TRACK_Y = 17;
    private static final int SCROLLER_TRACK_HEIGHT = 56;

    // Превью (в центре, 44×44)
    private static final int PREV_X = 68;
    private static final int PREV_Y = 18;
    private static final int PREV_SIZE = 44;

    private float scrollOffs = 0.0F;
    private boolean scrolling = false;
    private Button forgeButton;

    public QohoryAnvilScreen(QohoryAnvilMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.titleLabelX += 2;
        this.titleLabelY -= 2;
    }

    @Override
    protected void init() {
        this.imageWidth = QohoryAnvilMenu.GUI_WIDTH;
        this.imageHeight = QohoryAnvilMenu.GUI_HEIGHT;
        super.init();

        this.forgeButton = this.addRenderableWidget(
                Button.builder(Component.translatable("gui.ekotsk.forge"), b -> {
                            Minecraft.getInstance().gameMode.handleInventoryButtonClick(
                                    this.menu.containerId, Integer.MIN_VALUE);
                        })
                        .bounds(this.leftPos + PREV_X, this.topPos + PREV_Y + PREV_SIZE + 4, PREV_SIZE, 14)
                        .build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        // Обновляем состояние кнопки каждый кадр:
        // активна, только если выбран рецепт И в слотах достаточно материалов
        QohoryAnvilRecipe selected = this.menu.getSelectedRecipe();
        this.forgeButton.active = selected != null && this.menu.hasMaterials(selected);

        super.render(g, mouseX, mouseY, delta);
        renderTooltip(g, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos, y = this.topPos;
        g.blit(TEXTURE, x, y, 0, 0, this.imageWidth, this.imageHeight);

        renderRecipeGrid(g, x, y, mouseX, mouseY);
        renderScroller(g, x, y);
        renderPreview(g, x, y);
        renderMaterialGhosts(g, x, y);
    }

    private int totalRowCount() {
        return Mth.positiveCeilDiv(this.menu.getRecipes().size(), QohoryAnvilMenu.GRID_COLS);
    }

    private void renderRecipeGrid(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        List<QohoryAnvilRecipe> recipes = this.menu.getRecipes();
        if (recipes.isEmpty()) return;

        int maxStartRow = Math.max(0, totalRowCount() - QohoryAnvilMenu.GRID_ROWS);
        int startRow = (int) (this.scrollOffs * (float) maxStartRow + 0.5F);
        startRow = Mth.clamp(startRow, 0, maxStartRow);

        int selectedIdx = this.menu.getSelectedRecipeIndex();

        for (int row = 0; row < QohoryAnvilMenu.GRID_ROWS; row++) {
            for (int col = 0; col < QohoryAnvilMenu.GRID_COLS; col++) {
                int absRow = startRow + row;
                int idx = absRow * QohoryAnvilMenu.GRID_COLS + col;
                if (idx >= recipes.size()) return;

                int cellX = x + GRID_X + col * CELL_SIZE;
                int cellY = y + GRID_Y + row * CELL_SIZE;

                boolean isHovered = mouseX >= cellX && mouseY >= cellY
                        && mouseX < cellX + CELL_SIZE && mouseY < cellY + CELL_SIZE;
                boolean isSelected = idx == selectedIdx;

                // Три варианта фона, как в Loom: обычный / hover / selected
                int bgV;
                if (isSelected) bgV = this.imageHeight + CELL_SIZE * 2;
                else if (isHovered) bgV = this.imageHeight + CELL_SIZE;
                else bgV = this.imageHeight;

                g.blit(TEXTURE, cellX, cellY, 0, bgV, CELL_SIZE, CELL_SIZE);

                // Иконка результата в клетке
                ItemStack result = recipes.get(idx).getResultItem(this.minecraft.level.registryAccess());
                int iconX = cellX + (CELL_SIZE - 16) / 2;
                int iconY = cellY + (CELL_SIZE - 16) / 2;
                // Масштаб уменьшаем до 10×10, чтобы поместить 16px итем в 14px клетку
                PoseStack pose = g.pose();
                pose.pushPose();
                pose.translate(iconX + 1.5F, iconY + 1.5F, 0F);
                pose.scale(0.75F, 0.75F, 1F);
                g.renderItem(result, 0, 0);
                pose.popPose();
            }
        }
    }

    private void renderScroller(GuiGraphics g, int x, int y) {
        boolean canScroll = totalRowCount() > QohoryAnvilMenu.GRID_ROWS;
        int m = (int) ((SCROLLER_TRACK_HEIGHT - SCROLLER_HEIGHT) * this.scrollOffs);
        // В текстуре: imageWidth+0 = обычный скроллер, imageWidth+12 = отключенный
        int u = canScroll ? this.imageWidth : this.imageWidth + SCROLLER_WIDTH;
        g.blit(TEXTURE, x + SCROLLER_X, y + SCROLLER_TRACK_Y + m, u, 0, SCROLLER_WIDTH, SCROLLER_HEIGHT);
    }

    private void renderPreview(GuiGraphics g, int x, int y) {
        g.fill(x + PREV_X, y + PREV_Y, x + PREV_X + PREV_SIZE, y + PREV_Y + PREV_SIZE, 0xFF44443A);
        QohoryAnvilRecipe recipe = this.menu.getSelectedRecipe();
        if (recipe == null) return;

        ItemStack stack = recipe.getResultItem(this.minecraft.level.registryAccess());
        PoseStack pose = g.pose();
        pose.pushPose();
        pose.translate(x + PREV_X + (PREV_SIZE - 32) / 2F, y + PREV_Y + (PREV_SIZE - 32) / 2F, 100F);
        pose.scale(2F, 2F, 2F);
        g.renderItem(stack, 0, 0);
        pose.popPose();
    }

    private void renderMaterialGhosts(GuiGraphics g, int x, int y) {
        QohoryAnvilRecipe recipe = this.menu.getSelectedRecipe();
        if (recipe == null) return;

        int ghosts = Math.min(recipe.getMaterialCount(), QohoryAnvilMenu.MAT_SLOTS);
        ItemStack[] options = recipe.getMaterial().getItems();
        if (options.length > 0) {
            for (int i = 0; i < ghosts; i++) {
                if (this.menu.getSlot(i).hasItem()) continue;
                int sx = x + QohoryAnvilMenu.MAT_X + (i % 2) * QohoryAnvilMenu.MAT_DX;
                int sy = y + QohoryAnvilMenu.MAT_Y + (i / 2) * QohoryAnvilMenu.MAT_DY;
                RenderSystem.enableBlend();
                RenderSystem.setShaderColor(1F, 1F, 1F, 0.35F);
                if (recipe != null && !this.menu.hasMaterials(recipe)) {
                    // Красноватый оттенок при нехватке материалов
                    RenderSystem.setShaderColor(1F, 0.6F, 0.6F, 0.35F);
                }
                g.renderItem(options[0], sx, sy);
                RenderSystem.setShaderColor(1F, 1F, 1F, 1F);
                RenderSystem.disableBlend();
            }
            // Сводка: "3 x Слиток"
            String text = recipe.getMaterialCount() + " x " + options[0].getHoverName().getString();
            int tx = x + QohoryAnvilMenu.MAT_X - 2;
            int ty = y + QohoryAnvilMenu.MAT_Y + 3 * QohoryAnvilMenu.MAT_DY + 4;
            g.drawString(this.font, text, tx - this.font.width(text), ty, 0xFFB8B0A0, false);
        }
    }

    // ===== Ввод: клик по сетке, клик по скроллбару, перетаскивание, колесо =====
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        this.scrolling = false;

        // Клик по сетке рецептов
        int gridAbsX = this.leftPos + GRID_X;
        int gridAbsY = this.topPos + GRID_Y;
        if (button == 0 && mouseX >= gridAbsX && mouseY >= gridAbsY
                && mouseX < gridAbsX + QohoryAnvilMenu.GRID_COLS * CELL_SIZE
                && mouseY < gridAbsY + QohoryAnvilMenu.GRID_ROWS * CELL_SIZE) {
            int col = (int) ((mouseX - gridAbsX) / CELL_SIZE);
            int row = (int) ((mouseY - gridAbsY) / CELL_SIZE);
            int startRow = (int) (this.scrollOffs * Math.max(0, totalRowCount() - QohoryAnvilMenu.GRID_ROWS) + 0.5F);
            int idx = (startRow + row) * QohoryAnvilMenu.GRID_COLS + col;
            if (idx < this.menu.getRecipes().size()
                    && this.menu.clickMenuButton(this.minecraft.player, idx)) {
                Minecraft.getInstance().getSoundManager().play(
                        SimpleSoundInstance.forUI(SoundEvents.UI_LOOM_SELECT_PATTERN, 1.0F));
                this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, idx);
                return true;
            }
        }

        // Клик по дорожке скроллбара — начинаем тянуть
        int scAbsX = this.leftPos + SCROLLER_X;
        int scAbsY = this.topPos + SCROLLER_TRACK_Y;
        if (button == 0 && mouseX >= scAbsX && mouseX < scAbsX + SCROLLER_WIDTH
                && mouseY >= scAbsY && mouseY < scAbsY + SCROLLER_TRACK_HEIGHT) {
            this.scrolling = true;
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        int maxRows = totalRowCount() - QohoryAnvilMenu.GRID_ROWS;
        if (this.scrolling && maxRows > 0) {
            float top = this.topPos + SCROLLER_TRACK_Y;
            float bottom = top + SCROLLER_TRACK_HEIGHT;
            this.scrollOffs = ((float) mouseY - top - 7.5F) / (bottom - top - SCROLLER_HEIGHT);
            this.scrollOffs = Mth.clamp(this.scrollOffs, 0.0F, 1.0F);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        int maxRows = totalRowCount() - QohoryAnvilMenu.GRID_ROWS;
        if (maxRows > 0) {
            float step = (float) delta / (float) maxRows;
            this.scrollOffs = Mth.clamp(this.scrollOffs - step, 0.0F, 1.0F);
        }
        return true;
    }

    @Override
    protected boolean hasClickedOutside(double mouseX, double mouseY, int guiLeft, int guiTop, int slotCount) {
        return mouseX < (double) guiLeft || mouseY < (double) guiTop
                || mouseX >= (double) (guiLeft + this.imageWidth) || mouseY >= (double) (guiTop + this.imageHeight);
    }

    // ===== Тултипы для клеток сетки и превью =====
    @Override
    protected void renderTooltip(GuiGraphics g, int mouseX, int mouseY) {
        super.renderTooltip(g, mouseX, mouseY);

        // Тултип превью
        QohoryAnvilRecipe recipe = this.menu.getSelectedRecipe();
        if (recipe != null) {
            int x = this.leftPos + PREV_X;
            int y = this.topPos + PREV_Y;
            if (mouseX >= x && mouseX < x + PREV_SIZE && mouseY >= y && mouseY < y + PREV_SIZE) {
                g.renderTooltip(this.font,
                        recipe.getResultItem(this.minecraft.level.registryAccess()), mouseX, mouseY);
                return;
            }
        }

        // Тултип клетки сетки
        List<QohoryAnvilRecipe> recipes = this.menu.getRecipes();
        int gridAbsX = this.leftPos + GRID_X;
        int gridAbsY = this.topPos + GRID_Y;
        if (mouseX >= gridAbsX && mouseY >= gridAbsY
                && mouseX < gridAbsX + QohoryAnvilMenu.GRID_COLS * CELL_SIZE
                && mouseY < gridAbsY + QohoryAnvilMenu.GRID_ROWS * CELL_SIZE) {
            int col = (int) ((mouseX - gridAbsX) / CELL_SIZE);
            int row = (int) ((mouseY - gridAbsY) / CELL_SIZE);
            int startRow = (int) (this.scrollOffs * Math.max(0, totalRowCount() - QohoryAnvilMenu.GRID_ROWS) + 0.5F);
            int idx = (startRow + row) * QohoryAnvilMenu.GRID_COLS + col;
            if (idx < recipes.size()) {
                g.renderTooltip(this.font,
                        recipes.get(idx).getResultItem(this.minecraft.level.registryAccess()), mouseX, mouseY);
            }
        }
    }
}