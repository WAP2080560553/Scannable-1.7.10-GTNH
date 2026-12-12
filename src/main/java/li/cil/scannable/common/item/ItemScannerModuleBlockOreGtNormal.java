package li.cil.scannable.common.item;

import li.cil.scannable.common.config.Constants;
import li.cil.scannable.common.config.Settings;

/**
 * GregTech normal ore module: scans for regular GregTech ores, i.e. the ore
 * blocks that make up an actual vein.
 * <p>
 * GregTech packs all of its ores into a handful of blocks and encodes material
 * and stone type into the metadata, so they are invisible to the generic ore
 * dictionary based ore modules. This module uses the dedicated
 * {@code GregTechOreAdapter} instead.
 */
public final class ItemScannerModuleBlockOreGtNormal extends AbstractItemScannerModule {
    @Override
    public int getEnergyCost() {
        return Settings.getEnergyCostModuleOreGtNormal();
    }

    @Override
    protected String getTooltipKey() {
        return Constants.TOOLTIP_MODULE_ORE_GT_NORMAL;
    }
}
