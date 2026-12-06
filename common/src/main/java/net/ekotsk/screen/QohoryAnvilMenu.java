package net.ekotsk.screen;

import net.ekotsk.recipe.ModRecipes;
import net.ekotsk.recipe.QohoryAnvilRecipe;
import net.minecraft.core.NonNullList;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class QohoryAnvilMenu extends AbstractContainerMenu {
    public static final int MAT_SLOTS = 6;
    public static final int GRID_COLS = 4;
    public static final int GRID_ROWS = 3;

    public static final int GUI_WIDTH = 176;
    public static final int GUI_HEIGHT = 166;

    public static final int INV_X = 8;
    public static final int INV_Y = 84;
    public static final int HOTBAR_Y = 142;

    // Слоты материалов — справа (2 столбца × 3 ряда)
    public static final int MAT_X = 138;
    public static final int MAT_Y = 17;
    public static final int MAT_DX = 18;
    public static final int MAT_DY = 18;

    private static final int FORGE_BUTTON_ID = Integer.MIN_VALUE;

    private final Container materials;
    private final ContainerLevelAccess access;
    private final Level level;
    private final List<QohoryAnvilRecipe> recipes;
    private final ContainerData data; // хранит selectedRecipeIndex

    public QohoryAnvilMenu(int containerId, Inventory inv) {
        this(containerId, inv, new SimpleContainer(MAT_SLOTS),
                new SimpleContainerData(1), ContainerLevelAccess.NULL);
    }

    public QohoryAnvilMenu(int containerId, Inventory inv, Container materials,
                           ContainerData data, ContainerLevelAccess access) {
        super(ModMenuTypes.QOHORY_ANVIL_MENU.get(), containerId);
        checkContainerSize(materials, MAT_SLOTS);
        this.materials = materials;
        this.access = access;
        this.level = inv.player.level();
        this.data = data;

        List<QohoryAnvilRecipe> list = new ArrayList<>(
                level.getRecipeManager().getAllRecipesFor(ModRecipes.QOHORY_ANVIL_RECIPE.get()));
        list.sort(Comparator.comparing((QohoryAnvilRecipe r) -> r.getId().toString()));
        this.recipes = list;

        // Слоты материалов
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 2; col++) {
                this.addSlot(new Slot(materials, col + row * 2,
                        MAT_X + col * MAT_DX,
                        MAT_Y + row * MAT_DY));
            }
        }
        // Инвентарь
        for (int row = 0; row < 3; row++)
            for (int col = 0; col < 9; col++)
                this.addSlot(new Slot(inv, col + row * 9 + 9, INV_X + col * 18, INV_Y + row * 18));
        // Хотбар
        for (int col = 0; col < 9; col++)
            this.addSlot(new Slot(inv, col, INV_X + col * 18, HOTBAR_Y));

        // Синхронизация выбранного рецепта между клиентом и сервером
        this.addDataSlots(data);
        // Значение -1 означает "рецепт не выбран"
        if (this.data.get(0) == 0) this.data.set(0, -1);
    }

    public List<QohoryAnvilRecipe> getRecipes() { return recipes; }
    public int getSelectedRecipeIndex() { return this.data.get(0); }
    public QohoryAnvilRecipe getSelectedRecipe() {
        int idx = getSelectedRecipeIndex();
        return idx >= 0 && idx < recipes.size() ? recipes.get(idx) : null;
    }

    public boolean hasMaterials(QohoryAnvilRecipe recipe) {
        return recipe != null && recipe.matches(materials, level);
    }

    // ===== Обработка кликов по сетке и кнопке FORGE =====
    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id == FORGE_BUTTON_ID) {
            // Кнопка FORGE — выполняем только если материалы на месте
            // (серверная защита: даже если клиент обманет active-флаг)
            QohoryAnvilRecipe recipe = getSelectedRecipe();
            if (recipe != null && hasMaterials(recipe)) {
                forge(player);
                return true;
            }
            return false;
        }
        // Клик по сетке рецептов — ЛЮБОЙ рецепт выбирается независимо от наличия материалов
        if (id >= 0 && id < recipes.size()) {
            this.data.set(0, id);
            return true;
        }
        return false;
    }

    private void forge(Player player) {
        QohoryAnvilRecipe recipe = getSelectedRecipe();
        if (recipe == null || !recipe.matches(materials, player.level())) return;
        if (!consumeMaterials(recipe)) return;

        ItemStack result = recipe.assemble(materials, player.level().registryAccess());
        if (!player.getInventory().add(result)) player.drop(result, false);

        access.execute((lvl, pos) ->
                lvl.playSound(null, pos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 1.0F, 1.0F));
    }

    private boolean consumeMaterials(QohoryAnvilRecipe recipe) {
        NonNullList<Ingredient> ingredients = recipe.getIngredients();
        // Рецепт не влезает в сетку — нечего расходовать
        if (ingredients.size() > MAT_SLOTS) return false;

        // 1) Проверяем все слоты ДО того, как что-то удалить
        //    (иначе при неудаче на середине можно испортить инвентарь)
        for (int i = 0; i < ingredients.size(); i++) {
            ItemStack stack = materials.getItem(i);
            if (stack.isEmpty() || !ingredients.get(i).test(stack)) {
                return false;
            }
        }

        // 2) Слоты рецепта совпали — снимаем по одному предмету из каждого
        for (int i = 0; i < ingredients.size(); i++) {
            materials.removeItem(i, 1);
        }
        return true;
    }

    @Override
    public boolean stillValid(Player player) { return this.materials.stillValid(player); }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack stack = slot.getItem();
            result = stack.copy();
            if (index < MAT_SLOTS) {
                if (!this.moveItemStackTo(stack, MAT_SLOTS, this.slots.size(), true)) return ItemStack.EMPTY;
            } else {
                if (!this.moveItemStackTo(stack, 0, MAT_SLOTS, false)) return ItemStack.EMPTY;
            }
            if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
            if (stack.getCount() == result.getCount()) return ItemStack.EMPTY;
            slot.onTake(player, stack);
        }
        return result;
    }
}