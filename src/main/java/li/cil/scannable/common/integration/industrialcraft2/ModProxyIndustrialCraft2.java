package li.cil.scannable.common.integration.industrialcraft2;

import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import li.cil.scannable.common.integration.ModIDs;
import li.cil.scannable.common.integration.ModProxy;
import cpw.mods.fml.common.Loader;

/**
 * IC2 integration: exposes the scanner's RF buffer as an EU storage so that IC2
 * chargers (batbox, MFE, charging pad) can fill it.
 */
public enum ModProxyIndustrialCraft2 implements ModProxy {
    INSTANCE;

    @Override
    public boolean isAvailable() {
        return Loader.isModLoaded(ModIDs.IC2);
    }

    @Override
    public void preInit(final FMLPreInitializationEvent event) {
        ElectricItemManagerScanner.init();
    }
}
