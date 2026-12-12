package li.cil.scannable.common.container;

import li.cil.scannable.common.config.Constants;
import li.cil.scannable.common.init.Items;
import li.cil.scannable.common.inventory.InventoryScanner;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

/**
 * Container for the scanner's module inventory.
 */
public final class ContainerScanner extends Container {
    private final EntityPlayer player;
    private final InventoryScanner inventory;

    public ContainerScanner(final EntityPlayer player, final InventoryScanner inventory) {
        this.player = player;
        this.inventory = inventory;

        // Active modules.
        for (int i = 0; i < Constants.SCANNER_ACTIVE_MODULE_COUNT; i++) {
            addSlotToContainer(new SlotModule(inventory, i, 62 + i * 18, 20));
        }

        // Stored modules.
        for (int i = 0; i < Constants.SCANNER_INACTIVE_MODULE_COUNT; i++) {
            addSlotToContainer(new SlotModule(inventory, Constants.SCANNER_ACTIVE_MODULE_COUNT + i, 62 + i * 18, 46));
        }

        // Player inventory.
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlotToContainer(new Slot(player.inventory, col + row * 9 + 9, 8 + col * 18, 77 + row * 18));
            }
        }

        // Hotbar.
        for (int col = 0; col < 9; col++) {
            addSlotToContainer(new Slot(player.inventory, col, 8 + col * 18, 135));
        }
    }

    @Override
    public boolean canInteractWith(final EntityPlayer player) {
        return player == this.player && Items.isScanner(player.getHeldItem());
    }

    @Override
    public ItemStack transferStackInSlot(final EntityPlayer player, final int index) {
        ItemStack moved = null;
        final Slot slot = (Slot) inventorySlots.get(index);
        if (slot != null && slot.getHasStack()) {
            final ItemStack stack = slot.getStack();
            moved = stack.copy();

            final int moduleSlots = Constants.SCANNER_TOTAL_MODULE_COUNT;
            if (index < moduleSlots) {
                if (!mergeItemStack(stack, moduleSlots, moduleSlots + 36, true)) {
                    return null;
                }
            } else if (!mergeItemStack(stack, 0, moduleSlots, false)) {
                return null;
            }

            if (stack.stackSize == 0) {
                slot.putStack(null);
            } else {
                slot.onSlotChanged();
            }
        }
        return moved;
    }

    @Override
    public void onContainerClosed(final EntityPlayer player) {
        super.onContainerClosed(player);
        inventory.closeInventory();
    }

    /**
     * Slot that only accepts scanner modules.
     */
    private static final class SlotModule extends Slot {
        SlotModule(final InventoryScanner inventory, final int index, final int x, final int y) {
            super(inventory, index, x, y);
        }

        @Override
        public boolean isItemValid(final ItemStack stack) {
            return Items.isModule(stack);
        }

        @Override
        public int getSlotStackLimit() {
            // Modules stack to 64, so a slot holds a whole stack; the item
            // handler applies the same limit when the stack is written back.
            return 64;
        }
    }
}
