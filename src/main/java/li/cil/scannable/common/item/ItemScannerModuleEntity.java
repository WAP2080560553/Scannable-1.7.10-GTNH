package li.cil.scannable.common.item;

import li.cil.scannable.common.config.Constants;
import li.cil.scannable.common.config.Settings;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.StatCollector;

import java.util.List;

/**
 * Entity module: scans for one specific entity type chosen by the player.
 */
public final class ItemScannerModuleEntity extends AbstractItemScannerModule {
    @Override
    public int getEnergyCost() {
        return Settings.getEnergyCostModuleEntity();
    }
    private static final String TAG_ENTITY = "entity";

    @Override
    protected String getTooltipKey() {
        return Constants.TOOLTIP_MODULE_ENTITY;
    }

    @SuppressWarnings("unchecked")
    @Override
    public void addInformation(final ItemStack stack, final EntityPlayer player, final List tooltip, final boolean advanced) {
        super.addInformation(stack, player, tooltip, advanced);

        final String entity = getConfiguredEntity(stack);
        if (entity != null) {
            tooltip.add(StatCollector.translateToLocalFormatted(Constants.TOOLTIP_MODULE_ENTITY_NAME, entity));
        }
    }

    @Override
    public boolean itemInteractionForEntity(final ItemStack stack, final EntityPlayer player, final EntityLivingBase target) {
        if (player.worldObj.isRemote) {
            return true;
        }

        final ItemStack held = player.getHeldItem();
        if (held == null) {
            return false;
        }

        final String entityName = EntityList.getEntityString(target);
        if (entityName == null) {
            return false;
        }

        setConfiguredEntity(held, entityName);
        player.inventory.markDirty();
        return true;
    }

    // --------------------------------------------------------------------- //

    public static void setConfiguredEntity(final ItemStack stack, final String entityName) {
        if (stack == null) {
            return;
        }
        if (!stack.hasTagCompound()) {
            stack.setTagCompound(new NBTTagCompound());
        }
        stack.getTagCompound().setString(TAG_ENTITY, entityName);
    }

    public static String getConfiguredEntity(final ItemStack stack) {
        if (stack == null || !stack.hasTagCompound() || !stack.getTagCompound().hasKey(TAG_ENTITY)) {
            return null;
        }
        return stack.getTagCompound().getString(TAG_ENTITY);
    }
}
