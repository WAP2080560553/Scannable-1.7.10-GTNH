package li.cil.scannable.api;

import li.cil.scannable.api.scanning.ScanResultProvider;

/**
 * Entry point for other mods wanting to integrate with Scannable. Most notably
 * this allows registering custom {@link ScanResultProvider}s for custom scanner
 * modules.
 */
public final class ScannableAPI {
    /**
     * Register a scan result provider for a module item.
     * <p>
     * The provider is looked up by the module item class, so all module items
     * of the same class share one provider instance.
     *
     * @param moduleItemClass the item class of the module.
     * @param provider        the provider handling scans for that module.
     */
    public static void registerScanResultProvider(final Class<?> moduleItemClass, final ScanResultProvider provider) {
        ScanResultProviderRegistry.register(moduleItemClass, provider);
    }

    private ScannableAPI() {
    }
}
