package li.cil.scannable.util;

import li.cil.scannable.common.config.Settings;
import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import javax.annotation.Nullable;

/**
 * Helpers for turning blocks into item stacks. 1.7.10 has no block states, so
 * this works on block + metadata pairs.
 */
public final class BlockUtils {
    private static final java.util.Set<String> REPORTED_FAILURES = new java.util.HashSet<>();

    /**
     * Best-effort lookup of the item stack corresponding to a block/metadata pair.
     * <p>
     * The metadata is used exactly as passed in. An earlier version tried to
     * "resolve" it through the world, but it did so at the origin - so a
     * GregTech ore clicked at (200, 30, -400) was looked up as whatever sits at
     * (0, 0, 0), usually air, and every GT ore reported itself as the empty
     * material. Callers always know the metadata of the block they mean (the
     * scan loop reads it from the world, the block module stores it in NBT), so
     * there is nothing to resolve.
     *
     * @param block the block, may be {@code null}.
     * @param meta  the metadata of the block.
     * @param world unused; kept for binary compatibility with existing callers.
     * @return the item stack, or {@code null} if none could be resolved.
     */
    @Nullable
    public static ItemStack getItemStackFromBlock(@Nullable final Block block, final int meta, @Nullable final World world) {
        if (block == null) {
            return null;
        }

        final Item item = Item.getItemFromBlock(block);
        if (item != null) {
            return new ItemStack(item, 1, meta);
        }

        // Fall back to the dropped item, which covers blocks without an item form.
        try {
            final Item dropped = block.getItemDropped(meta, java.util.concurrent.ThreadLocalRandom.current(), 0);
            if (dropped != null) {
                return new ItemStack(dropped, 1, block.damageDropped(meta));
            }
        } catch (final Exception e) {
            reportFailure(block, meta, e);
        }

        reportFailure(block, meta, null);
        return null;
    }

    private static void reportFailure(final Block block, final int meta, @Nullable final Exception e) {
        if (!Settings.logBlockDropLookupFailures()) {
            return;
        }
        final String name = Settings.getBlockName(block) + "@" + meta;
        if (REPORTED_FAILURES.add(name)) {
            if (e != null) {
                li.cil.scannable.common.Scannable.getLog().warn("Failed to look up item for block " + name, e);
            } else {
                li.cil.scannable.common.Scannable.getLog().warn("Failed to look up item for block " + name);
            }
        }
    }

    private BlockUtils() {
    }
}
