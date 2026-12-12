package li.cil.scannable.common.item;

import cpw.mods.fml.common.Optional;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import li.cil.scannable.client.ScanManager;
import li.cil.scannable.client.SoundManager;
import li.cil.scannable.common.config.Constants;
import li.cil.scannable.common.config.Settings;
import li.cil.scannable.common.energy.EnergyStorageScanner;
import li.cil.scannable.common.gui.GuiId;
import li.cil.scannable.common.init.Items;
import li.cil.scannable.common.inventory.ItemHandlerScanner;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumAction;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;

/**
 * The scanner item itself.
 */
@Optional.InterfaceList({
    @Optional.Interface(iface = "cofh.api.energy.IEnergyContainerItem", modid = "CoFHCore"),
    @Optional.Interface(iface = "ic2.api.item.IElectricItem", modid = "IC2")
})
public class ItemScanner extends Item implements cofh.api.energy.IEnergyContainerItem, ic2.api.item.IElectricItem {
    /**
     * {@link net.minecraft.util.FoodStats} units per drumstick icon. The bar is
     * 20 units for ten icons, so one icon is two units.
     */
    private static final int FOOD_UNITS_PER_ICON = 2;

    public ItemScanner() {
        setMaxStackSize(1);
        setMaxDamage(0);
        setNoRepair();
    }

    // --------------------------------------------------------------------- //

    @SuppressWarnings("unchecked")
    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(final ItemStack stack, final EntityPlayer player, final List tooltip, final boolean advanced) {
        tooltip.add(StatCollector.translateToLocal(Constants.TOOLTIP_SCANNER));
        if (Settings.useEnergy()) {
            final EnergyStorageScanner energy = getEnergyStorage(stack);
            tooltip.add(StatCollector.translateToLocalFormatted(Constants.TOOLTIP_SCANNER_ENERGY, energy.getEnergyStored(), energy.getMaxEnergyStored()));
        } else {
            // Hunger is the cost, so show it where the energy bar would be. The
            // configured value is already in drumstick icons, which is the unit
            // the hunger bar is drawn in; health is stored in half hearts.
            final int food = Settings.getScanFoodCost();
            if (food > 0) {
                tooltip.add(StatCollector.translateToLocalFormatted(Constants.TOOLTIP_SCANNER_FOOD_COST, food));
            }
            tooltip.add(StatCollector.translateToLocalFormatted(Constants.TOOLTIP_SCANNER_HEALTH_COST, Settings.getScanHealthCost() / 2f));
        }
    }

    @SuppressWarnings("unchecked")
    @Override
    public void getSubItems(final Item item, final net.minecraft.creativetab.CreativeTabs tab, final List subItems) {
        final ItemStack stack = new ItemStack(this);
        final EnergyStorageScanner energy = new EnergyStorageScanner();
        energy.setEnergyStored(energy.getMaxEnergyStored());
        energy.writeToNBT(stack);
        subItems.add(stack);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean showDurabilityBar(final ItemStack stack) {
        return Settings.useEnergy();
    }

    @Override
    @SideOnly(Side.CLIENT)
    public double getDurabilityForDisplay(final ItemStack stack) {
        final EnergyStorageScanner energy = getEnergyStorage(stack);
        final int max = energy.getMaxEnergyStored();
        if (max <= 0) {
            return 0;
        }
        return 1.0 - (double) energy.getEnergyStored() / (double) max;
    }

    // --------------------------------------------------------------------- //

    @Override
    public ItemStack onItemRightClick(final ItemStack stack, final World world, final EntityPlayer player) {
        if (player.isSneaking()) {
            player.openGui(li.cil.scannable.common.Scannable.instance, GuiId.SCANNER.id, world, 0, 0, 0);
            return stack;
        }

        final List<ItemStack> modules = collectModules(stack);
        if (modules.isEmpty()) {
            if (world.isRemote) {
                player.addChatComponentMessage(new ChatComponentTranslation(Constants.MESSAGE_NO_SCAN_MODULES));
            }
            return stack;
        }

        if (!tryConsumeEnergy(player, stack, modules, true)) {
            if (world.isRemote) {
                player.addChatComponentMessage(new ChatComponentTranslation(Constants.MESSAGE_NOT_ENOUGH_ENERGY));
            }
            return stack;
        }

        player.setItemInUse(stack, getMaxItemUseDuration(stack));

        if (world.isRemote) {
            ScanManager.INSTANCE.beginScan(player, modules);
            SoundManager.INSTANCE.playChargingSound();
        }

        return stack;
    }

    @Override
    public int getMaxItemUseDuration(final ItemStack stack) {
        return Constants.SCAN_COMPUTE_DURATION;
    }

    @Override
    public EnumAction getItemUseAction(final ItemStack stack) {
        return EnumAction.bow;
    }

    @Override
    public void onUsingTick(final ItemStack stack, final EntityPlayer player, final int count) {
        if (player.worldObj.isRemote) {
            ScanManager.INSTANCE.updateScan(player, false);
        }
    }

    @Override
    public void onPlayerStoppedUsing(final ItemStack stack, final World world, final EntityPlayer player, final int timeLeft) {
        if (world.isRemote) {
            // Only abort a charge that is still running. Vanilla calls this when
            // the use duration expires as well, which happens immediately after
            // onEaten produced the results; cancelling there discarded them.
            ScanManager.INSTANCE.abortCharging();
            SoundManager.INSTANCE.stopChargingSound();
        }
    }

    @Override
    public ItemStack onEaten(final ItemStack stack, final World world, final EntityPlayer player) {
        final List<ItemStack> modules = collectModules(stack);
        if (modules.isEmpty()) {
            if (world.isRemote) {
                // Abort rather than cancel: a held button re-scans on its own,
                // so results from the previous pass are usually on screen and
                // must survive this failed attempt.
                ScanManager.INSTANCE.abortCharging();
                SoundManager.INSTANCE.stopChargingSound();
            }
            return stack;
        }

        final boolean hasEnergy = tryConsumeEnergy(player, stack, modules, false);

        if (world.isRemote) {
            SoundManager.INSTANCE.stopChargingSound();
            if (hasEnergy) {
                ScanManager.INSTANCE.updateScan(player, true);
                SoundManager.INSTANCE.playActivateSound();
            } else {
                // Same reasoning as above: running out of energy mid-way must
                // not erase the highlights the player is currently looking at.
                ScanManager.INSTANCE.abortCharging();
            }
        }

        return stack;
    }

    // --------------------------------------------------------------------- //

    @Override
    public boolean doesSneakBypassUse(final World world, final int x, final int y, final int z, final EntityPlayer player) {
        return false;
    }

    // --------------------------------------------------------------------- //
    // Energy

    public static EnergyStorageScanner getEnergyStorage(final ItemStack stack) {
        final EnergyStorageScanner storage = new EnergyStorageScanner();
        storage.readFromNBT(stack);
        return storage;
    }

    public static int getModuleEnergyCost(final EntityPlayer player, final ItemStack module) {
        // The cost is a property of the module item, not of its scan result
        // provider: providers are client-only and this runs on the server too.
        if (module != null && module.getItem() instanceof AbstractItemScannerModule) {
            return ((AbstractItemScannerModule) module.getItem()).getEnergyCost();
        }
        return 0;
    }

    private static boolean tryConsumeEnergy(final EntityPlayer player, final ItemStack stack, final List<ItemStack> modules, final boolean simulate) {
        if (!Settings.useEnergy()) {
            // Hunger mode: the cost is always affordable, because running out of
            // hunger falls back to taking damage instead of refusing the scan.
            return tryConsumeFood(player, simulate);
        }
        if (player.capabilities.isCreativeMode) {
            return true;
        }

        int totalCost = 0;
        for (final ItemStack module : modules) {
            totalCost += getModuleEnergyCost(player, module);
        }
        if (totalCost <= 0) {
            return true;
        }

        final EnergyStorageScanner storage = new EnergyStorageScanner();
        storage.readFromNBT(stack);
        if (storage.getEnergyStored() < totalCost) {
            return false;
        }
        if (!simulate) {
            storage.extractEnergy(totalCost, false);
            storage.writeToNBT(stack);
            player.inventory.markDirty();
        }
        return true;
    }

    /**
     * Pays for a scan with hunger, falling back to health when the player is too
     * hungry to afford it.
     * <p>
     * Always returns {@code true}: unlike energy, this cost can never make a
     * scan impossible, so a player who is starving is not locked out of the
     * scanner - they simply pay in hearts.
     *
     * @param simulate when {@code true}, nothing is actually deducted; used to
     *                 decide up front whether a scan may start.
     */
    private static boolean tryConsumeFood(final EntityPlayer player, final boolean simulate) {
        if (player.capabilities.isCreativeMode || player.worldObj.isRemote) {
            // Damage and hunger are server state; the client only mirrors it.
            // Applying them on both sides would double-charge the player.
            return true;
        }

        final int foodCost = Settings.getScanFoodCost() * FOOD_UNITS_PER_ICON;
        final net.minecraft.util.FoodStats foodStats = player.getFoodStats();
        if (foodCost <= 0 || foodStats.getFoodLevel() >= foodCost) {
            if (!simulate && foodCost > 0) {
                foodStats.setFoodLevel(foodStats.getFoodLevel() - foodCost);
                // No explicit sync: EntityPlayerMP compares its cached food
                // level against FoodStats every tick and sends the health packet
                // when they differ, so the bar updates on its own.
            }
            return true;
        }

        if (simulate) {
            return true;
        }

        // Not enough hunger: pay in hearts instead. The damage is capped so the
        // scanner can never kill the player - leaving half a heart is the
        // difference between "expensive" and "a trap".
        final int damage = Settings.getScanHealthCost();
        final float health = player.getHealth();
        final float allowed = Math.max(0f, health - 1f);
        if (allowed > 0f) {
            player.attackEntityFrom(net.minecraft.util.DamageSource.magic, Math.min(damage, allowed));
        }
        return true;
    }

    public static List<ItemStack> collectModules(final ItemStack scanner) {
        final List<ItemStack> result = new ArrayList<>();
        final ItemHandlerScanner handler = new ItemHandlerScanner(scanner);
        for (final ItemStack module : handler.getActiveModules()) {
            if (Items.isModule(module)) {
                result.add(module);
            }
        }
        return result;
    }

    // --------------------------------------------------------------------- //
    // CoFH RF compatibility

    @Override
    public int receiveEnergy(final ItemStack container, final int maxReceive, final boolean simulate) {
        if (!Settings.useEnergy()) {
            return 0;
        }
        final EnergyStorageScanner storage = new EnergyStorageScanner();
        storage.readFromNBT(container);
        final int received = storage.receiveEnergy(maxReceive, simulate);
        if (!simulate && received > 0) {
            storage.writeToNBT(container);
        }
        return received;
    }

    @Override
    public int extractEnergy(final ItemStack container, final int maxExtract, final boolean simulate) {
        final EnergyStorageScanner storage = new EnergyStorageScanner();
        storage.readFromNBT(container);
        final int extracted = storage.extractEnergy(maxExtract, simulate);
        if (!simulate && extracted > 0) {
            storage.writeToNBT(container);
        }
        return extracted;
    }

    @Override
    public int getEnergyStored(final ItemStack container) {
        final EnergyStorageScanner storage = new EnergyStorageScanner();
        storage.readFromNBT(container);
        return storage.getEnergyStored();
    }

    @Override
    public int getMaxEnergyStored(final ItemStack container) {
        final EnergyStorageScanner storage = new EnergyStorageScanner();
        storage.readFromNBT(container);
        return storage.getMaxEnergyStored();
    }

    // --------------------------------------------------------------------- //
    // IC2 compatibility (EU)

    private static final int EU_PER_RF = 4;

    @Override
    public boolean canProvideEnergy(final ItemStack itemStack) {
        return false;
    }

    @Override
    public Item getChargedItem(final ItemStack itemStack) {
        return this;
    }

    @Override
    public Item getEmptyItem(final ItemStack itemStack) {
        return this;
    }

    @Override
    public double getMaxCharge(final ItemStack itemStack) {
        return getMaxEnergyStored(itemStack) / (double) EU_PER_RF;
    }

    @Override
    public int getTier(final ItemStack itemStack) {
        return 1;
    }

    @Override
    public double getTransferLimit(final ItemStack itemStack) {
        return 128;
    }
}
