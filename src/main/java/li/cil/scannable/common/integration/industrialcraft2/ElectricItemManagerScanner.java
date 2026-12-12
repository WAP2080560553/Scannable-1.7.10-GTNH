package li.cil.scannable.common.integration.industrialcraft2;

import ic2.api.item.ElectricItem;
import ic2.api.item.IBackupElectricItemManager;
import li.cil.scannable.common.energy.EnergyStorageScanner;
import li.cil.scannable.common.init.Items;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;

/**
 * Lets IC2 charge the scanner by treating its RF buffer as EU storage.
 * <p>
 * Conversion is 4 RF per EU, mirroring the RF-to-EU ratio used by the Redstone
 * Flux API. The transfer limit is 128 EU per operation, i.e. tier 1.
 */
public enum ElectricItemManagerScanner implements IBackupElectricItemManager {
    INSTANCE;

    /** RF per EU. */
    private static final int RF_PER_EU = 4;
    private static final int TRANSFER_LIMIT = 128;

    public static void init() {
        ElectricItem.registerBackupManager(INSTANCE);
    }

    // --------------------------------------------------------------------- //
    // IBackupElectricItemManager

    @Override
    public boolean handles(final ItemStack stack) {
        return Items.isScanner(stack);
    }

    // --------------------------------------------------------------------- //
    // IElectricItemManager

    @Override
    public double charge(final ItemStack stack, double amount, final int tier, final boolean ignoreTransferLimit, final boolean simulate) {
        final EnergyStorageScanner storage = getStorage(stack);
        if (storage == null) {
            return 0;
        }
        if (!ignoreTransferLimit) {
            amount = Math.min(amount, TRANSFER_LIMIT);
        }
        final int received = storage.receiveEnergy((int) Math.floor(amount * RF_PER_EU), simulate);
        if (!simulate && received > 0) {
            storage.writeToNBT(stack);
        }
        return received / (double) RF_PER_EU;
    }

    @Override
    public double discharge(final ItemStack stack, double amount, final int tier, final boolean ignoreTransferLimit, final boolean externally, final boolean simulate) {
        final EnergyStorageScanner storage = getStorage(stack);
        if (storage == null) {
            return 0;
        }
        if (!ignoreTransferLimit) {
            amount = Math.min(amount, TRANSFER_LIMIT);
        }
        final int extracted = storage.extractEnergy((int) Math.floor(amount * RF_PER_EU), simulate);
        if (!simulate && extracted > 0) {
            storage.writeToNBT(stack);
        }
        return extracted / (double) RF_PER_EU;
    }

    @Override
    public double getCharge(final ItemStack stack) {
        final EnergyStorageScanner storage = getStorage(stack);
        return storage == null ? 0 : storage.getEnergyStored() / (double) RF_PER_EU;
    }

    @Override
    public boolean canUse(final ItemStack stack, final double amount) {
        return false;
    }

    @Override
    public boolean use(final ItemStack stack, final double amount, final EntityLivingBase entity) {
        return false;
    }

    @Override
    public void chargeFromArmor(final ItemStack stack, final EntityLivingBase entity) {
    }

    @Override
    public String getToolTip(final ItemStack stack) {
        return null;
    }

    // --------------------------------------------------------------------- //

    private static EnergyStorageScanner getStorage(final ItemStack stack) {
        if (!Items.isScanner(stack)) {
            return null;
        }
        final EnergyStorageScanner storage = new EnergyStorageScanner();
        storage.readFromNBT(stack);
        return storage;
    }
}
