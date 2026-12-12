package li.cil.scannable.common.integration;

import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;

/**
 * Interface for optional integrations with other mods.
 */
public interface ModProxy {
    /**
     * @return whether the target mod is present.
     */
    boolean isAvailable();

    default void preInit(final FMLPreInitializationEvent event) {
    }

    default void init(final FMLInitializationEvent event) {
    }

    default void postInit(final FMLPostInitializationEvent event) {
    }
}
