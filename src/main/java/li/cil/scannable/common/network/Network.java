package li.cil.scannable.common.network;

import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import cpw.mods.fml.relauncher.Side;
import li.cil.scannable.api.API;
import li.cil.scannable.common.config.ServerSettings;
import li.cil.scannable.common.config.Settings;
import li.cil.scannable.common.network.message.MessageConfig;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;

/**
 * Handles the mod's network traffic.
 */
public enum Network {
    INSTANCE;

    private SimpleNetworkWrapper wrapper;

    public void init() {
        if (wrapper != null) {
            return;
        }
        wrapper = NetworkRegistry.INSTANCE.newSimpleChannel(API.MOD_ID);
        wrapper.registerMessage(MessageConfig.Handler.class, MessageConfig.class, 0, Side.CLIENT);
    }

    /**
     * Sends the current server settings to the specified player.
     */
    public void sendSettingsTo(final EntityPlayer player) {
        if (!(player instanceof EntityPlayerMP)) {
            return;
        }
        if (wrapper == null) {
            return;
        }
        wrapper.sendTo(new MessageConfig(Settings.createServerSettings()), (EntityPlayerMP) player);
    }

    /**
     * Clears the synchronized settings when leaving a server.
     */
    public void reset() {
        Settings.setServerSettings(null);
    }
}
