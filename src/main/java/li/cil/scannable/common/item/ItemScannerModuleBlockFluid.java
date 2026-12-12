package li.cil.scannable.common.item;

import li.cil.scannable.common.config.Constants;
import li.cil.scannable.common.config.Settings;

/**
 * Fluid module: scans for fluids.
 */
public final class ItemScannerModuleBlockFluid extends AbstractItemScannerModule {
    @Override
    public int getEnergyCost() {
        return Settings.getEnergyCostModuleFluid();
    }

    @Override
    protected String getTooltipKey() {
        return Constants.TOOLTIP_MODULE_FLUID;
    }
}
