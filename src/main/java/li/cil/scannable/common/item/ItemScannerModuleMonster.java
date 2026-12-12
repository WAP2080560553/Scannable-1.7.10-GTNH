package li.cil.scannable.common.item;

import li.cil.scannable.common.config.Constants;
import li.cil.scannable.common.config.Settings;

/**
 * Monster module: scans for hostile mobs.
 */
public final class ItemScannerModuleMonster extends AbstractItemScannerModule {
    @Override
    public int getEnergyCost() {
        return Settings.getEnergyCostModuleMonster();
    }

    @Override
    protected String getTooltipKey() {
        return Constants.TOOLTIP_MODULE_MONSTER;
    }
}
