package li.cil.scannable.common.energy;

import li.cil.scannable.common.config.Settings;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagInt;

import javax.annotation.Nullable;

/**
 * Energy storage for the scanner, persisted in the item stack's NBT.
 * Replaces the 1.10 Forge Energy capability.
 */
public final class EnergyStorageScanner {
    public static final String TAG_ENERGY = "energy";

    private int energy;
    private int capacity;
    private int maxReceive;

    public EnergyStorageScanner(final int capacity, final int maxReceive) {
        this.capacity = capacity;
        this.maxReceive = maxReceive;
    }

    public EnergyStorageScanner() {
        this(Settings.getEnergyCapacityScanner(), Settings.getEnergyCapacityScanner());
    }

    // --------------------------------------------------------------------- //

    public int getEnergyStored() {
        return energy;
    }

    public int getMaxEnergyStored() {
        return capacity;
    }

    public int receiveEnergy(final int maxReceive, final boolean simulate) {
        final int received = Math.min(capacity - energy, Math.min(this.maxReceive, maxReceive));
        if (!simulate) {
            energy += received;
        }
        return received;
    }

    public int extractEnergy(final int maxExtract, final boolean simulate) {
        final int extracted = Math.min(energy, maxExtract);
        if (!simulate) {
            energy -= extracted;
        }
        return extracted;
    }

    public void setEnergyStored(final int value) {
        energy = Math.max(0, Math.min(capacity, value));
    }

    public void setCapacity(final int value) {
        capacity = value;
    }

    // --------------------------------------------------------------------- //

    public void readFromNBT(@Nullable final ItemStack stack) {
        energy = 0;
        if (stack == null || !stack.hasTagCompound()) {
            return;
        }
        if (stack.getTagCompound().hasKey(TAG_ENERGY)) {
            energy = stack.getTagCompound().getInteger(TAG_ENERGY);
        }
    }

    public void writeToNBT(@Nullable final ItemStack stack) {
        if (stack == null) {
            return;
        }
        stack.setTagInfo(TAG_ENERGY, new NBTTagInt(energy));
    }
}
