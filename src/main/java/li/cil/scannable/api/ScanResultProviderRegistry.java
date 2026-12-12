package li.cil.scannable.api;

import li.cil.scannable.api.scanning.ScanResultProvider;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;

/**
 * Registry mapping module items to the {@link ScanResultProvider} that handles
 * them. In 1.10 this was a Forge capability; 1.7.10 has no capability system,
 * so a static registry keyed by item class is used instead.
 * <p>
 * Providers are looked up by walking the class hierarchy of the module's item,
 * so registering a base class covers all its subclasses.
 */
public final class ScanResultProviderRegistry {
    private static final Map<Class<?>, ScanResultProvider> PROVIDERS = new HashMap<>();

    /**
     * Register a provider for a module item class.
     *
     * @param moduleItemClass the item class (or a superclass of it).
     * @param provider        the provider handling scans for that module.
     */
    public static void register(final Class<?> moduleItemClass, final ScanResultProvider provider) {
        if (moduleItemClass == null || provider == null) {
            throw new IllegalArgumentException("moduleItemClass and provider must not be null");
        }
        if (!Item.class.isAssignableFrom(moduleItemClass)) {
            throw new IllegalArgumentException(moduleItemClass.getName() + " is not an Item");
        }
        PROVIDERS.put(moduleItemClass, provider);
    }

    /**
     * Look up the provider for a module stack.
     *
     * @param stack the module stack, may be {@code null}.
     * @return the provider, or {@code null} if the stack is not a module.
     */
    @Nullable
    public static ScanResultProvider getProvider(@Nullable final ItemStack stack) {
        if (stack == null) {
            return null;
        }
        final Item item = stack.getItem();
        if (item == null) {
            return null;
        }
        Class<?> type = item.getClass();
        while (type != null && type != Object.class) {
            final ScanResultProvider provider = PROVIDERS.get(type);
            if (provider != null) {
                return provider;
            }
            type = type.getSuperclass();
        }
        return null;
    }

    private ScanResultProviderRegistry() {
    }
}
