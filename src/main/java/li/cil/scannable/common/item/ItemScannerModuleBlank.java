package li.cil.scannable.common.item;

import li.cil.scannable.common.config.Constants;

/**
 * Blank module, used as a crafting ingredient.
 */
public final class ItemScannerModuleBlank extends AbstractItemScannerModule {
    @Override
    public int getEnergyCost() {
        return 0;
    }

    @Override
    public boolean hasScanningComponent() {
        return false;
    }

    @Override
    protected String getTooltipKey() {
        return null;
    }
}
