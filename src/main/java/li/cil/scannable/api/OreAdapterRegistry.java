package li.cil.scannable.api;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import li.cil.scannable.api.scanning.OreAdapter;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Registry for {@link OreAdapter}s, which let mod integrations contribute ore
 * blocks to the scanner.
 * <p>
 * Adapters are consulted lazily, once per encountered block state, so they may
 * be registered at any point during pre-initialization or initialization.
 */
public final class OreAdapterRegistry {
    private static final List<OreAdapter> ADAPTERS = new ArrayList<>();

    /**
     * Registers an ore adapter.
     *
     * @param adapter the adapter to register, ignored if {@code null}.
     */
    public static void register(final OreAdapter adapter) {
        if (adapter != null && !ADAPTERS.contains(adapter)) {
            ADAPTERS.add(adapter);
        }
    }

    /**
     * @return all registered ore adapters. Only used on the client, because ore
     * resolution only happens there.
     */
    @SideOnly(Side.CLIENT)
    public static List<OreAdapter> getAdapters() {
        return Collections.unmodifiableList(ADAPTERS);
    }

    private OreAdapterRegistry() {
    }
}
