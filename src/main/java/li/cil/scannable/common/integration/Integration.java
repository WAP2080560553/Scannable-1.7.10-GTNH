package li.cil.scannable.common.integration;

import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import li.cil.scannable.common.integration.gregtech.ModProxyGregTech;
import li.cil.scannable.common.integration.industrialcraft2.ModProxyIndustrialCraft2;

import java.util.ArrayList;
import java.util.List;

/**
 * Loads the optional integrations with other mods.
 */
public enum Integration {
    INSTANCE;

    private static final List<ModProxy> proxies = new ArrayList<>();

    static {
        proxies.add(ModProxyGregTech.INSTANCE);
        proxies.add(ModProxyIndustrialCraft2.INSTANCE);
    }

    // --------------------------------------------------------------------- //

    public static void preInit(final FMLPreInitializationEvent event) {
        for (final ModProxy proxy : proxies) {
            if (proxy.isAvailable()) {
                proxy.preInit(event);
            }
        }
    }

    public static void init(final FMLInitializationEvent event) {
        for (final ModProxy proxy : proxies) {
            if (proxy.isAvailable()) {
                proxy.init(event);
            }
        }
    }

    public static void postInit(final FMLPostInitializationEvent event) {
        for (final ModProxy proxy : proxies) {
            if (proxy.isAvailable()) {
                proxy.postInit(event);
            }
        }
    }
}
