package li.cil.scannable.common;

import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.SidedProxy;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import li.cil.scannable.api.API;
import li.cil.scannable.common.config.Constants;
import li.cil.scannable.common.config.Settings;
import li.cil.scannable.common.ProxyCommon;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Entry point of the mod.
 */
@Mod(modid = API.MOD_ID, name = Constants.MOD_NAME, version = API.MOD_VERSION, acceptedMinecraftVersions = "[1.7.10]")
public final class Scannable {
    @Mod.Instance(API.MOD_ID)
    public static Scannable instance;

    @SidedProxy(clientSide = Constants.PROXY_CLIENT, serverSide = Constants.PROXY_SERVER)
    public static ProxyCommon proxy;

    private static final Logger LOGGER = LogManager.getLogger(Constants.MOD_NAME);

    public static Logger getLog() {
        return LOGGER;
    }

    @Mod.EventHandler
    public void preInit(final FMLPreInitializationEvent event) {
        Settings.load(event.getSuggestedConfigurationFile());
        proxy.preInit(event);
    }

    @Mod.EventHandler
    public void init(final FMLInitializationEvent event) {
        proxy.init(event);
    }

    @Mod.EventHandler
    public void postInit(final FMLPostInitializationEvent event) {
        proxy.postInit(event);
    }
}
