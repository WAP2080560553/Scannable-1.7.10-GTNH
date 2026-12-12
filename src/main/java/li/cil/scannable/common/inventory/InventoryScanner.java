package li.cil.scannable.common.inventory;

import li.cil.scannable.common.config.Constants;
import li.cil.scannable.common.init.Items;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;

import javax.annotation.Nullable;

/**
 * The nine module slots of a scanner, exposed as an {@link IInventory} so that a
 * vanilla container/GUI can be used. Backed by the scanner stack's NBT.
 */
public final class InventoryScanner implements IInventory {
    private final ItemStack scanner;
    private final ItemHandlerScanner handler;

    public InventoryScanner(@Nullable final ItemStack scanner) {
        this.scanner = scanner;
        this.handler = new ItemHandlerScanner(scanner);
    }

    @Nullable
    public ItemStack getScanner() {
        return scanner;
    }

    @Override
    public int getSizeInventory() {
        return handler.getSlots();
    }

    @Override
    @Nullable
    public ItemStack getStackInSlot(final int slot) {
        return handler.getStackInSlot(slot);
    }

    @Override
    @Nullable
    public ItemStack decrStackSize(final int slot, final int amount) {
        final ItemStack stack = getStackInSlot(slot);
        if (stack == null) {
            return null;
        }
        if (stack.stackSize <= amount) {
            setInventorySlotContents(slot, null);
            return stack;
        }
        final ItemStack split = stack.splitStack(amount);
        if (stack.stackSize <= 0) {
            setInventorySlotContents(slot, null);
        } else {
            markDirty();
        }
        return split;
    }

    @Override
    @Nullable
    public ItemStack getStackInSlotOnClosing(final int slot) {
        final ItemStack stack = getStackInSlot(slot);
        setInventorySlotContents(slot, null);
        return stack;
    }

    @Override
    public void setInventorySlotContents(final int slot, @Nullable final ItemStack stack) {
        handler.setStackInSlot(slot, stack);
        markDirty();
    }

    @Override
    public String getInventoryName() {
        return StatCollector.translateToLocal(Constants.GUI_SCANNER_TITLE);
    }

    @Override
    public boolean hasCustomInventoryName() {
        return false;
    }

    @Override
    public int getInventoryStackLimit() {
        return 64;
    }

    @Override
    public void markDirty() {
        handler.writeToNBT();
    }

    @Override
    public boolean isUseableByPlayer(final EntityPlayer player) {
        return scanner != null && Items.isScanner(player.getHeldItem());
    }

    @Override
    public void openInventory() {
    }

    @Override
    public void closeInventory() {
        handler.writeToNBT();
    }

    @Override
    public boolean isItemValidForSlot(final int slot, final ItemStack stack) {
        return Items.isModule(stack);
    }
}
