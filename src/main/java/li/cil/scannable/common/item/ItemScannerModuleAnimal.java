package li.cil.scannable.common.item;

import li.cil.scannable.common.config.Constants;
import li.cil.scannable.common.config.Settings;

/**
 * Animal module: scans for passive animals.
 */
public final class ItemScannerModuleAnimal extends AbstractItemScannerModule {
    @Override
    public int getEnergyCost() {
        return Settings.getEnergyCostModuleAnimal();
    }

    @Override
    protected String getTooltipKey() {
        return Constants.TOOLTIP_MODULE_ANIMAL;
    }
}
