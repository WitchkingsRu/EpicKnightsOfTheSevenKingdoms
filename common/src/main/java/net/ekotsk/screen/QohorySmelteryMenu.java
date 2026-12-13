package net.ekotsk.screen;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;

public class QohorySmelteryMenu extends AbstractContainerMenu {
    private final Level level;
    private final ContainerData data;
    private final Container container;

    public QohorySmelteryMenu(int containerId, Inventory inv) {
        this(containerId, inv, new SimpleContainer(3), new SimpleContainerData(4));
    }

    public QohorySmelteryMenu(int containerId, Inventory inv, Container container, ContainerData data) {
        super(ModMenuTypes.QOHORY_SMELTERY_MENU.get(), containerId);
        checkContainerSize(container, 3);
        checkContainerDataCount(data, 4);
        this.level = inv.player.level();
        this.container = container;
        this.data = data;

        this.addSlot(new Slot(container, 0, 56, 17));
        this.addSlot(new Slot(container, 1, 116, 35) {
            @Override public boolean mayPlace(ItemStack stack) { return AbstractFurnaceBlockEntity.isFuel(stack); }
        });
        this.addSlot(new Slot(container, 2, 56, 53) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        });

        addPlayerInventory(inv);
        addPlayerHotbar(inv);
        addDataSlots(data);
    }

    public boolean isCrafting() { return data.get(2) > 0; }

    public int getScaledProgress() {
        int progress = this.data.get(2);
        int maxProgress = this.data.get(3);
        int progressArrowSize = 37;
        return maxProgress != 0 && progress != 0 ? progress * progressArrowSize / maxProgress : 0;
    }

    public boolean isBurning() { return data.get(0) > 0; }

    public int getScaledBurnProgress() {
        int burnTime = this.data.get(0);
        int burnTotal = this.data.get(1);
        if (burnTotal == 0 || burnTime == 0) return 0;
        int flameHeight = 13;
        return burnTime * flameHeight / burnTotal;
    }

    private static final int TE_FIRST = 0;
    private static final int TE_COUNT = 3;
    private static final int TE_END = TE_FIRST + TE_COUNT;
    private static final int PLAYER_FIRST = TE_END;
    private static final int PLAYER_END = PLAYER_FIRST + 36;

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (slot == null || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();

        if (index < TE_END) {
            if (!this.moveItemStackTo(stack, PLAYER_FIRST, PLAYER_END, true)) return ItemStack.EMPTY;
        } else {
            if (!this.moveItemStackTo(stack, TE_FIRST, TE_END - 1, false)) return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        if (stack.getCount() == copy.getCount()) return ItemStack.EMPTY;
        slot.onTake(player, stack);
        return copy;
    }

    @Override public boolean stillValid(Player player) { return this.container.stillValid(player); }

    private void addPlayerInventory(Inventory inv) {
        for (int row = 0; row < 3; row++)
            for (int col = 0; col < 9; col++)
                this.addSlot(new Slot(inv, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
    }

    private void addPlayerHotbar(Inventory inv) {
        for (int col = 0; col < 9; col++)
            this.addSlot(new Slot(inv, col, 8 + col * 18, 142));
    }
}