package li.cil.scannable.api.scanning;

import net.minecraft.block.Block;

import javax.annotation.Nullable;

/**
 * Extension point for mod integrations that provide their own ore blocks, which
 * cannot be discovered through the ore dictionary of a block's item form (for
 * example because a single block stores every ore in its metadata, as GregTech
 * does).
 * <p>
 * Adapters are registered with {@link li.cil.scannable.api.OreAdapterRegistry}
 * and consulted by the block scan result provider whenever it encounters a block
 * state it cannot classify on its own. Resolution is done lazily, per block
 * state, so adapters do not have to enumerate their whole ore table up front.
 */
public interface OreAdapter {
    /**
     * Classifies a single block/metadata pair as an ore.
     * <p>
     * Called from the client's scan loop, so implementations must be cheap and
     * must not allocate. The result is cached by the caller.
     *
     * @param block the block being inspected, never {@code null}.
     * @param meta  the metadata of the block being inspected.
     * @return the ore description, or {@code null} if the block state is not an
     * ore provided by this integration.
     */
    @Nullable
    Ore resolve(Block block, int meta);

    /**
     * Description of a single ore block state, as reported by an
     * {@link OreAdapter}.
     */
    final class Ore {
        // The kinds are bit flags, not an enum: a single ore state may be
        // reported to more than one module. GregTech uses this so that its
        // regular ores show up for players who only carry the plain common ore
        // module, while still being selectable on their own by the dedicated
        // GregTech modules.

        /**
         * The ore is picked up by the common ore module.
         */
        public static final byte KIND_COMMON = 1;

        /**
         * The ore is picked up by the rare ore module.
         */
        public static final byte KIND_RARE = 2;

        /**
         * The ore is picked up by the fluid module. Only ever used internally by
         * the block scan result provider, adapters should not report this.
         */
        public static final byte KIND_FLUID = 4;

        /**
         * The ore is picked up by the GregTech small ("poor") ore module.
         */
        public static final byte KIND_GT_SMALL = 8;

        /**
         * The ore is picked up by the GregTech normal ore module.
         */
        public static final byte KIND_GT_NORMAL = 16;

        /**
         * The name of the ore, used to look up colors in the configuration and
         * to check the blacklist. Adapters should use the ore dictionary name
         * where one exists (e.g. {@code oreIron}).
         */
        public final String name;

        /**
         * The color used to render the ore, as {@code 0xRRGGBB}.
         */
        public final int color;

        /**
         * Whether the ore is rare, i.e. only found by the rare ore module.
         * <p>
         * Kept for backwards compatibility with adapters written against the
         * original API; it is derived from {@link #kind}.
         */
        public final boolean rare;

        /**
         * Which scan modules pick this ore up, as a bit mask of the
         * {@code KIND_*} constants declared above. A single ore state may be
         * reported to several modules at once.
         */
        public final byte kind;

        public Ore(final String name, final int color, final boolean rare) {
            this(name, color, rare ? KIND_RARE : KIND_COMMON);
        }

        public Ore(final String name, final int color, final byte kind) {
            this.name = name;
            this.color = color & 0xFFFFFF;
            this.kind = kind;
            this.rare = (kind & KIND_RARE) != 0;
        }
    }
}
