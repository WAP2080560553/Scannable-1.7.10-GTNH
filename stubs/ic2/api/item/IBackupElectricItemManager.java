package ic2.api.item;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;

/**
 * Compile-time stand-in for IndustrialCraft 2's backup electric item manager.
 * <p>
 * Never shipped in the jar; see {@code cofh/api/energy/IEnergyContainerItem}
 * for the reasoning. The method set matches the IC2 API this mod was written
 * against.
 */
public interface IBackupElectricItemManager {

    boolean handles(ItemStack stack);

    double charge(ItemStack stack, double amount, int tier, boolean ignoreTransferLimit, boolean simulate);

    double discharge(ItemStack stack, double amount, int tier, boolean ignoreTransferLimit, boolean externally, boolean simulate);

    double getCharge(ItemStack stack);

    boolean canUse(ItemStack stack, double amount);

    boolean use(ItemStack stack, double amount, EntityLivingBase entity);

    void chargeFromArmor(ItemStack stack, EntityLivingBase entity);

    String getToolTip(ItemStack stack);
}
