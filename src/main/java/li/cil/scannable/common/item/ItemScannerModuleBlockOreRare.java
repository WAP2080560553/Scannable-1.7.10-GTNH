package li.cil.scannable.common.item;

import li.cil.scannable.common.config.Constants;
import li.cil.scannable.common.config.Settings;

/**
 * Rare ore module: scans for rare ores.
 */
public final class ItemScannerModuleBlockOreRare extends AbstractItemScannerModule {
    @Override
    public int getEnergyCost() {
        return Settings.getEnergyCostModuleOreRare();
    }

    @Override
    protected String getTooltipKey() {
        return Constants.TOOLTIP_MODULE_ORE_RARE;
    }
}
