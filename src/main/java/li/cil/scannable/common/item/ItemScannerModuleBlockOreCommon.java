package li.cil.scannable.common.item;

import li.cil.scannable.common.config.Constants;
import li.cil.scannable.common.config.Settings;

/**
 * Common ore module: scans for commonly occurring ores.
 */
public final class ItemScannerModuleBlockOreCommon extends AbstractItemScannerModule {
    @Override
    public int getEnergyCost() {
        return Settings.getEnergyCostModuleOreCommon();
    }

    @Override
    protected String getTooltipKey() {
        return Constants.TOOLTIP_MODULE_ORE_COMMON;
    }
}
