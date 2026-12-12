package li.cil.scannable.common.gui;

import cpw.mods.fml.common.network.IGuiHandler;
import li.cil.scannable.client.gui.GuiScanner;
import li.cil.scannable.common.container.ContainerScanner;
import li.cil.scannable.common.init.Items;
import li.cil.scannable.common.inventory.InventoryScanner;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import javax.annotation.Nullable;

/**
 * Opens the scanner's module GUI.
 * <p>
 * Both elements are provided here: the server element builds the container that
 * owns the slots, the client element wraps that same container in the GUI. The
 * client subclass only overrides the GUI, so single player (where the integrated
 * server runs the client proxy) still gets a server-side container.
 */
public class GuiHandlerCommon implements IGuiHandler {
    @Override
    @Nullable
    public Object getServerGuiElement(final int id, final EntityPlayer player, final World world, final int x, final int y, final int z) {
        if (id != GuiId.SCANNER.id) {
            return null;
        }

        final ItemStack scanner = player.getHeldItem();
        if (!Items.isScanner(scanner)) {
            return null;
        }

        return new ContainerScanner(player, new InventoryScanner(scanner));
    }

    @Override
    @Nullable
    public Object getClientGuiElement(final int id, final EntityPlayer player, final World world, final int x, final int y, final int z) {
        if (id != GuiId.SCANNER.id) {
            return null;
        }

        final ItemStack scanner = player.getHeldItem();
        if (!Items.isScanner(scanner)) {
            return null;
        }

        return new GuiScanner(player, new ContainerScanner(player, new InventoryScanner(scanner)));
    }
}
