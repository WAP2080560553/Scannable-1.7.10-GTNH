package li.cil.scannable.client.gui;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import li.cil.scannable.common.gui.GuiHandlerCommon;

/**
 * Client-side GUI handler.
 * <p>
 * This extends the common handler rather than implementing {@code IGuiHandler}
 * on its own, so that the <em>server</em> side of the container is still
 * provided in single player. The integrated server runs the client proxy, so a
 * handler that returned {@code null} for the server element would leave the
 * server without a container while the client showed the GUI, desynchronizing
 * the module slots.
 */
@SideOnly(Side.CLIENT)
public final class GuiHandlerClient extends GuiHandlerCommon {
}
