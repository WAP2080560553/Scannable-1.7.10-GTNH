package li.cil.scannable.api;

import net.minecraft.creativetab.CreativeTabs;

/**
 * Global constants and shared state for the Scannable API.
 */
public final class API {
    public static final String MOD_ID = "scannable";
    public static final String MOD_VERSION = "1.0.0-GTNH";

    /**
     * The creative tab all Scannable items are placed in. Initialized during pre-init.
     */
    public static CreativeTabs creativeTab;

    private API() {
    }
}
