package li.cil.scannable.common.item;

import li.cil.scannable.common.config.Constants;
import li.cil.scannable.common.config.Settings;

/**
 * Range module: increases the scan radius.
 */
public final class ItemScannerModuleRange extends AbstractItemScannerModule {
    @Override
    public int getEnergyCost() {
        return Settings.getEnergyCostModuleRange();
    }

    @Override
    protected String getTooltipKey() {
        return Constants.TOOLTIP_MODULE_RANGE;
    }
}
