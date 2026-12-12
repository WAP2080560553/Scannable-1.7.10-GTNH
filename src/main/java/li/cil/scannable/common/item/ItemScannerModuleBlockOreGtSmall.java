package li.cil.scannable.common.item;

import li.cil.scannable.common.config.Constants;
import li.cil.scannable.common.config.Settings;

/**
 * GregTech small ore module: scans for the small, low yield GregTech ores that
 * generate as a trace above a real vein.
 * <p>
 * GregTech packs all of its ores into a handful of blocks and encodes material
 * and stone type into the metadata, so they are invisible to the generic ore
 * dictionary based ore modules. This module uses the dedicated
 * {@code GregTechOreAdapter} instead, restricted to the small ore variant.
 */
public final class ItemScannerModuleBlockOreGtSmall extends AbstractItemScannerModule {
    @Override
    public int getEnergyCost() {
        return Settings.getEnergyCostModuleOreGtSmall();
    }

    @Override
    protected String getTooltipKey() {
        return Constants.TOOLTIP_MODULE_ORE_GT_SMALL;
    }
}
