package li.cil.scannable.common.item;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import li.cil.scannable.common.config.Constants;
import li.cil.scannable.common.config.Settings;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;

import java.util.List;

/**
 * Base class for all scanner modules.
 * <p>
 * 1.7.10 port note: the 1.10 implementation derived a module's energy cost and
 * its "is this a usable module" status from the {@code ScanResultProvider}
 * capability. Providers are client-only (they render and walk the world), so
 * server code — which also validates the container and consumes energy — cannot
 * consult them without crashing with a {@code NoClassDefFoundError} /
 * {@code SideOnly} error. Those two facts are therefore properties of the item
 * itself here, and only the actual scanning stays on the client.
 */
public abstract class AbstractItemScannerModule extends Item {
    public AbstractItemScannerModule() {
        setMaxStackSize(64);
    }

    /**
     * The energy cost of one scan with this module, in RF.
     * <p>
     * Called on both sides, so this must not touch any client-only class.
     */
    public abstract int getEnergyCost();

    /**
     * Whether this module takes part in a scan.
     * <p>
     * The blank module is a crafting component only and contributes nothing.
     */
    public boolean hasScanningComponent() {
        return true;
    }

    @SuppressWarnings("unchecked")
    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(final ItemStack stack, final EntityPlayer player, final List tooltip, final boolean advanced) {
        final String tooltipKey = getTooltipKey();
        if (tooltipKey != null) {
            tooltip.add(StatCollector.translateToLocal(tooltipKey));
        }

        if (Settings.useEnergy() && hasScanningComponent()) {
            final int cost = getEnergyCost();
            if (cost > 0) {
                tooltip.add(StatCollector.translateToLocalFormatted(Constants.TOOLTIP_MODULE_ENERGY_COST, cost));
            }
        }
    }

    /**
     * The translation key of this module's tooltip, or {@code null} for none.
     */
    protected abstract String getTooltipKey();
}
