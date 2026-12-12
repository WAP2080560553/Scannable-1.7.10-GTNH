package ic2.api.item;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

/**
 * Compile-time stand-in for IndustrialCraft 2's electric item interface.
 * <p>
 * Never shipped in the jar; see {@code cofh/api/energy/IEnergyContainerItem}
 * for the reasoning. The real interface is provided at runtime by IC2.
 */
public interface IElectricItem {

    boolean canProvideEnergy(ItemStack itemStack);

    Item getChargedItem(ItemStack itemStack);

    Item getEmptyItem(ItemStack itemStack);

    double getMaxCharge(ItemStack itemStack);

    int getTier(ItemStack itemStack);

    double getTransferLimit(ItemStack itemStack);
}
