package ic2.api.item;

/**
 * Compile-time stand-in for IndustrialCraft 2's electric item registry.
 * <p>
 * Never shipped in the jar; see {@code cofh/api/energy/IEnergyContainerItem}
 * for the reasoning. Only the single static method this mod actually calls is
 * declared here - the real class has many more, but adding them would be dead
 * code to keep in sync with IC2 for no benefit.
 */
public final class ElectricItem {

    private ElectricItem() {
    }

    /**
     * Registers a fallback manager consulted for items that no regular manager
     * handles.
     */
    public static void registerBackupManager(final IBackupElectricItemManager manager) {
        throw new UnsupportedOperationException("compile-time stub, never packaged");
    }
}
