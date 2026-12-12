package cofh.api.energy;

import net.minecraft.item.ItemStack;

/**
 * Compile-time stand-in for CoFH Core's Redstone Flux item interface.
 * <p>
 * This file is <b>never</b> shipped in the jar. It exists so the mod can be
 * compiled on a machine - and in CI - that does not have the CoFH Core jar,
 * which is not published to any public Maven repository. The real interface is
 * supplied at runtime by CoFH Core, and Forge's {@code @Optional.Interface}
 * annotation on {@code ItemScanner} strips the interface from the class when
 * CoFH Core is absent.
 * <p>
 * The method set matches CoFH Core 3.1.4 exactly; a mismatch would surface as
 * either a compile error in {@code ItemScanner} or a runtime
 * {@code AbstractMethodError}, both of which are caught by the build and by
 * the first in-game test.
 */
public interface IEnergyContainerItem {

    int receiveEnergy(ItemStack container, int maxReceive, boolean simulate);

    int extractEnergy(ItemStack container, int maxExtract, boolean simulate);

    int getEnergyStored(ItemStack container);

    int getMaxEnergyStored(ItemStack container);
}
