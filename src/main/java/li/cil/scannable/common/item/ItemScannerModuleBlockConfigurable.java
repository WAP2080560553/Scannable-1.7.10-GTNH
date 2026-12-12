package li.cil.scannable.common.item;

import li.cil.scannable.common.config.Constants;
import li.cil.scannable.common.config.Settings;
import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import java.util.List;

/**
 * Configurable block module: scans for one specific block chosen by the player.
 */
public final class ItemScannerModuleBlockConfigurable extends AbstractItemScannerModule {
    @Override
    public int getEnergyCost() {
        return Settings.getEnergyCostModuleBlock();
    }
    private static final String TAG_BLOCK = "block";
    private static final String TAG_META = "meta";

    @Override
    protected String getTooltipKey() {
        return Constants.TOOLTIP_MODULE_BLOCK;
    }

    @SuppressWarnings("unchecked")
    @Override
    public void addInformation(final ItemStack stack, final EntityPlayer player, final List tooltip, final boolean advanced) {
        super.addInformation(stack, player, tooltip, advanced);

        final Block block = getConfiguredBlock(stack);
        if (block != null) {
            final int meta = getConfiguredMeta(stack);
            final ItemStack blockStack = li.cil.scannable.util.BlockUtils.getItemStackFromBlock(block, meta, player == null ? null : player.worldObj);
            final String name = blockStack != null ? blockStack.getDisplayName() : block.getLocalizedName();
            tooltip.add(StatCollector.translateToLocalFormatted(Constants.TOOLTIP_MODULE_BLOCK_NAME, name));
        }
    }

    @Override
    public boolean onItemUse(final ItemStack stack, final EntityPlayer player, final World world, final int x, final int y, final int z, final int side, final float hitX, final float hitY, final float hitZ) {
        if (world.isRemote) {
            return true;
        }

        final Block block = world.getBlock(x, y, z);
        if (Settings.isBlockBlacklisted(block)) {
            player.addChatComponentMessage(new ChatComponentTranslation(Constants.MESSAGE_BLOCK_BLACKLISTED));
            return true;
        }

        final int meta = world.getBlockMetadata(x, y, z);
        setConfiguredBlock(stack, block, meta);
        return true;
    }

    // --------------------------------------------------------------------- //

    public static void setConfiguredBlock(final ItemStack stack, final Block block, final int meta) {
        if (stack == null) {
            return;
        }
        if (!stack.hasTagCompound()) {
            stack.setTagCompound(new NBTTagCompound());
        }
        final String name = Settings.getBlockName(block);
        stack.getTagCompound().setString(TAG_BLOCK, name);
        stack.getTagCompound().setInteger(TAG_META, meta);
    }

    public static Block getConfiguredBlock(final ItemStack stack) {
        if (stack == null || !stack.hasTagCompound() || !stack.getTagCompound().hasKey(TAG_BLOCK)) {
            return null;
        }
        return Block.getBlockFromName(stack.getTagCompound().getString(TAG_BLOCK));
    }

    public static int getConfiguredMeta(final ItemStack stack) {
        if (stack == null || !stack.hasTagCompound()) {
            return 0;
        }
        return stack.getTagCompound().getInteger(TAG_META);
    }
}
