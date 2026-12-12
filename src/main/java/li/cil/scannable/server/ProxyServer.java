package li.cil.scannable.server;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.network.NetworkRegistry;
import li.cil.scannable.common.ProxyCommon;
import li.cil.scannable.common.Scannable;
import li.cil.scannable.common.gui.GuiHandlerCommon;
import li.cil.scannable.common.network.Network;

/**
 * Takes care of server-side only setup.
 */
public final class ProxyServer extends ProxyCommon {
    @Override
    public void init(final FMLInitializationEvent event) {
        super.init(event);

        NetworkRegistry.INSTANCE.registerGuiHandler(Scannable.instance, new GuiHandlerCommon());
        FMLCommonHandler.instance().bus().register(this);
    }

    @SubscribeEvent
    public void onPlayerLoggedIn(final PlayerEvent.PlayerLoggedInEvent event) {
        if (event.player instanceof net.minecraft.entity.player.EntityPlayerMP) {
            Network.INSTANCE.sendSettingsTo(event.player);
        }
    }
}
