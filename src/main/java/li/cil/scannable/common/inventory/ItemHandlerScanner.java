package li.cil.scannable.common.inventory;

import li.cil.scannable.common.config.Constants;
import li.cil.scannable.common.item.AbstractItemScannerModule;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The scanner's nine module slots, persisted in the item stack's NBT.
 * Replaces the 1.10 {@code IItemHandler} based implementation.
 */
public final class ItemHandlerScanner {
    public static final String TAG_ITEMS = "items";

    private final ItemStack[] stacks = new ItemStack[Constants.SCANNER_TOTAL_MODULE_COUNT];
    private ItemStack container;

    public ItemHandlerScanner(@Nullable final ItemStack container) {
        this.container = container;
        readFromNBT();
    }

    // --------------------------------------------------------------------- //

    public int getSlots() {
        return stacks.length;
    }

    @Nullable
    public ItemStack getStackInSlot(final int slot) {
        if (slot < 0 || slot >= stacks.length) {
            return null;
        }
        return stacks[slot];
    }

    public void setStackInSlot(final int slot, @Nullable final ItemStack stack) {
        if (slot < 0 || slot >= stacks.length) {
            return;
        }
        stacks[slot] = stack;
        onContentsChanged();
    }

    public int getStackLimit(final int slot, @Nullable final ItemStack stack) {
        if (stack == null || stack.getItem() == null) {
            return 0;
        }
        if (stack.getItem() instanceof AbstractItemScannerModule) {
            return stack.getMaxStackSize();
        }
        return 0;
    }

    /**
     * The active modules, i.e. those used for the next scan.
     */
    public List<ItemStack> getActiveModules() {
        return getModules(0, Constants.SCANNER_ACTIVE_MODULE_COUNT);
    }

    /**
     * The stored modules, i.e. those not currently in use.
     */
    public List<ItemStack> getInactiveModules() {
        return getModules(Constants.SCANNER_ACTIVE_MODULE_COUNT, Constants.SCANNER_TOTAL_MODULE_COUNT);
    }

    private List<ItemStack> getModules(final int from, final int to) {
        final List<ItemStack> result = new ArrayList<>();
        for (int i = from; i < to; i++) {
            if (stacks[i] != null) {
                result.add(stacks[i]);
            }
        }
        return Collections.unmodifiableList(result);
    }

    public void setContainer(@Nullable final ItemStack container) {
        this.container = container;
        readFromNBT();
    }

    // --------------------------------------------------------------------- //

    public void readFromNBT() {
        for (int i = 0; i < stacks.length; i++) {
            stacks[i] = null;
        }
        if (container == null || !container.hasTagCompound()) {
            return;
        }
        if (!container.getTagCompound().hasKey(TAG_ITEMS)) {
            return;
        }
        final NBTTagList list = container.getTagCompound().getTagList(TAG_ITEMS, 10);
        for (int i = 0; i < list.tagCount() && i < stacks.length; i++) {
            final NBTTagCompound tag = list.getCompoundTagAt(i);
            final int slot = tag.getByte("Slot") & 0xFF;
            if (slot < stacks.length && tag.hasKey("id")) {
                stacks[slot] = ItemStack.loadItemStackFromNBT(tag);
            }
        }
    }

    public void writeToNBT() {
        if (container == null) {
            return;
        }
        final NBTTagList list = new NBTTagList();
        for (int i = 0; i < stacks.length; i++) {
            if (stacks[i] == null) {
                continue;
            }
            final NBTTagCompound tag = new NBTTagCompound();
            tag.setByte("Slot", (byte) i);
            stacks[i].writeToNBT(tag);
            list.appendTag(tag);
        }
        container.setTagInfo(TAG_ITEMS, list);
    }

    private void onContentsChanged() {
        writeToNBT();
    }
}
