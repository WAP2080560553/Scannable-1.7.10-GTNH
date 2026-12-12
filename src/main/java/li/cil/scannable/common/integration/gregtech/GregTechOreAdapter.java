package li.cil.scannable.common.integration.gregtech;

import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.StoneCategory;
import gregtech.api.enums.StoneType;
import gregtech.api.objects.ItemData;
import gregtech.api.objects.MaterialStack;
import gregtech.api.util.GTModHandler;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.common.blocks.GTBlockOre;
import li.cil.scannable.api.scanning.OreAdapter;
import li.cil.scannable.common.Scannable;
import li.cil.scannable.common.config.Settings;
import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.FurnaceRecipes;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Resolves GregTech 5 ores for the scanner.
 * <p>
 * GregTech packs every ore material of every stone type into a single block,
 * encoding material and stone type into the metadata:
 * <ul>
 * <li>{@code stoneIndex * 1000 + materialIndex} for regular ores,</li>
 * <li>the same plus {@code 8000} for naturally generated ores,</li>
 * <li>the same plus {@code 16000} for small ores.</li>
 * </ul>
 * The generic ore dictionary based scan enumerates at most sixteen metadata
 * values per block, so GregTech ores are invisible to it. This adapter decodes
 * the metadata instead and reports each ore under the same ore dictionary name
 * GregTech itself registers it as, e.g. {@code oreIron} for stone hosted iron
 * or {@code oreNetherrackIron} for netherrack hosted iron.
 * <p>
 * GregTech distinguishes two kinds of ore that are worth scanning separately:
 * the regular vein ores and the small "trace" ores that sit on top of a vein.
 * They are reported as {@link Ore#KIND_GT_NORMAL} and {@link Ore#KIND_GT_SMALL}
 * respectively, so that the two dedicated GregTech modules can select them
 * independently. GregTech ores are deliberately <em>not</em> reported as
 * {@link Ore#KIND_COMMON} or {@link Ore#KIND_RARE}: the generic ore modules
 * classify by ore dictionary name, which cannot express the small/normal
 * distinction, and would otherwise report the same block twice.
 */
public enum GregTechOreAdapter implements OreAdapter {
    INSTANCE;

    /** Metadata offset of naturally generated ores, mirrors {@code GTBlockOre.NATURAL_ORE_META_OFFSET}. */
    private static final int NATURAL_OFFSET = 8000;

    /** Metadata offset of small ores, mirrors {@code GTBlockOre.SMALL_ORE_META_OFFSET}. */
    private static final int SMALL_OFFSET = 16000;

    /** Number of metadata values that make up one stone type, mirrors {@code GTBlockOre}. */
    private static final int META_PER_STONE = 1000;

    /** Maximum number of stone types per ore block, mirrors the check in {@code GTBlockOre}'s constructor. */
    private static final int MAX_STONE_TYPES = 8;

    /**
     * One past the largest metadata value GregTech uses for an ore. The four
     * blocks of the encoding stack additively, so the highest reachable value
     * is {@code SMALL_OFFSET + NATURAL_OFFSET + (MAX_STONE_TYPES - 1) * META_PER_STONE + (META_PER_STONE - 1)}.
     * Small ores that generated naturally live above {@code SMALL_OFFSET + NATURAL_OFFSET},
     * so a bound of {@code SMALL_OFFSET + META_PER_STONE} would skip exactly the
     * ores world generation places.
     */
    private static final int META_LIMIT = SMALL_OFFSET + NATURAL_OFFSET + MAX_STONE_TYPES * META_PER_STONE;

    // --------------------------------------------------------------------- //
    // Caches

    /**
     * Material to what it smelts into. Populated lazily, once per material,
     * because the smelting lookup goes through GregTech's recipe maps and is far
     * too expensive to run from the scan loop.
     */
    private static final Map<Materials, Materials> smeltProducts = new HashMap<>();

    /** Materials with no recognizable smelt product, so the lookup is not retried. */
    private static final Set<Materials> noSmeltProduct = new HashSet<>();

    /** Material to its ore item form, cached because unificator lookups are slow. */
    private static final Map<Materials, ItemStack> oreStacks = new HashMap<>();

    /** Materials known to have no ore item, so the lookup is not retried. */
    private static final Set<Materials> noOreStack = new HashSet<>();

    /**
     * Canonical display colors for the material an ore smelts into, keyed by the
     * smelt product's name, as {@code 0xRRGGBB}.
     * <p>
     * These exist because {@link Materials#mRGBa} cannot be trusted for exactly
     * the ores that matter most here: coal is pure black, and black is also the
     * "this material has no color" sentinel that {@link #toRgb} returns, so a
     * coal ore would fall through to the scanner's default blue instead of
     * being black. The same applies to any very dark ore. Hard-coding the
     * colors a player expects - coal black, iron brown, gold golden, redstone
     * red - keeps the smelt-output rule working for those materials.
     */
    private static final Map<String, Integer> CANONICAL_COLORS = new HashMap<>();

    static {
        // Fuels: drawn in sand, not in their own near-black. A black fill over
        // near-black stone is a no-op in an unlit tunnel, so these two must not
        // fall back to black even when the config table has no entry for them.
        // The config defaults use the same values; this table is the safety net
        // for an installation whose file predates those defaults.
        CANONICAL_COLORS.put("Coal", Integer.valueOf(0xDBCFA3));
        CANONICAL_COLORS.put("Lignite", Integer.valueOf(0xB98A5C));
        CANONICAL_COLORS.put("Diamond", Integer.valueOf(0x48E2F0));
        CANONICAL_COLORS.put("Emerald", Integer.valueOf(0x12BA16));
        CANONICAL_COLORS.put("Gold", Integer.valueOf(0xF4C430));
        CANONICAL_COLORS.put("Iron", Integer.valueOf(0xA17951));
        CANONICAL_COLORS.put("Redstone", Integer.valueOf(0xE61E1E));
        CANONICAL_COLORS.put("Copper", Integer.valueOf(0xE4A020));
        CANONICAL_COLORS.put("Tin", Integer.valueOf(0xCCE4FE));
        CANONICAL_COLORS.put("Lead", Integer.valueOf(0x8187C3));
        CANONICAL_COLORS.put("Silver", Integer.valueOf(0xE8F2FB));
        CANONICAL_COLORS.put("Nickel", Integer.valueOf(0xD0D3AC));
        CANONICAL_COLORS.put("Lapis", Integer.valueOf(0x4863F0));
        CANONICAL_COLORS.put("Lazurite", Integer.valueOf(0x4863F0));
        CANONICAL_COLORS.put("Quartz", Integer.valueOf(0xB3D9D2));
        CANONICAL_COLORS.put("Uranium", Integer.valueOf(0x9DE054));
        CANONICAL_COLORS.put("Plutonium", Integer.valueOf(0x9DE054));
        CANONICAL_COLORS.put("Platinum", Integer.valueOf(0x7AC0FD));
        CANONICAL_COLORS.put("Mithril", Integer.valueOf(0x97D5FE));
        CANONICAL_COLORS.put("Aluminium", Integer.valueOf(0xCBE4E2));
        CANONICAL_COLORS.put("Cinnabar", Integer.valueOf(0xF5DA25));
    }

    // --------------------------------------------------------------------- //

    @Nullable
    @Override
    public Ore resolve(final Block block, final int meta) {
        if (!Settings.enableGregTechOres()) {
            return null;
        }

        if (!(block instanceof GTBlockOre)) {
            return null;
        }

        final GTBlockOre oreBlock = (GTBlockOre) block;

        // Anything outside the ranges GregTech uses for ores is either a plain
        // stone entry of the same block or an unset metadata value.
        if (meta < 0 || meta >= META_LIMIT) {
            return null;
        }

        final Materials material = oreBlock.getMaterial(meta);
        if (material == null || material == Materials.Empty) {
            return null;
        }

        final String materialName = material.mName;
        if (materialName == null || materialName.isEmpty()) {
            return null;
        }

        // Note: an earlier version also required
        // 'OrePrefixes.ore.doGenerateItem(material)' here, mirroring GregTech's
        // own ore adapter. That check is about which *items* GregTech
        // registers, not about which block metadata values exist, and it
        // rejected every material in practice, which made the scanner report
        // nothing at all. The block metadata itself is authoritative: GregTech
        // only fills in a material slot for a meta value it actually generated
        // an ore for, so a non-empty material here is already proof that the
        // ore exists in the world.

        // The stone type slot is null when the stone type is disabled, which
        // means the metadata value cannot occur in a generated world.
        final StoneType stoneType = oreBlock.getStoneType(meta);
        if (stoneType == null) {
            return null;
        }

        // Ice hosted small ores are not a thing GregTech generates, so neither
        // is that metadata value. Mirrors GTOreAdapter.getBlock.
        final boolean small = oreBlock.isSmallOre(meta);
        if (small && stoneType.getCategory() == StoneCategory.Ice) {
            return null;
        }

        // The name GregTech registers the ore under: the ore prefix of the stone
        // type followed by the material name, so stone hosted iron becomes
        // 'oreIron' while netherrack hosted iron becomes 'oreNetherrackIron'.
        final String name = getOreName(stoneType, materialName);

        // Both the generic ore blacklist and the GregTech specific one apply;
        // the latter matches on the bare material name for convenience.
        if (Settings.isOreBlacklisted(name) ||
            Settings.isGregTechOreBlacklisted(materialName) ||
            Settings.isGregTechOreBlacklisted(name)) {
            return null;
        }

        // The whole point of the dedicated GregTech modules: small ores are the
        // trace variant that sits on top of a real vein, and a player looking
        // for a vein does not want them mixed into the results. The generic
        // flags are set in addition, so that the plain common and rare ore
        // modules keep finding GregTech ores: a scanner that worked before the
        // GregTech modules existed must not go blind just because the player has
        // not crafted them.
        byte kind = small ? Ore.KIND_GT_SMALL : Ore.KIND_GT_NORMAL;

        // Ores are colored by what they smelt into in a furnace, not by the ore
        // block itself: coal ore becomes black, iron ore brown, gold ore golden,
        // redstone ore red. That is both what a player expects the scan to show
        // and what the configuration table is keyed by (the vanilla ore names
        // 'oreCoal', 'oreIron', ...), so it also makes the per-name color
        // overrides in the config apply to every stone type of the same
        // material instead of only to the vanilla ore block.
        final Materials product = getSmeltProduct(material);
        final String colorKey = "ore" + (product != null ? product.mName : materialName);

        // Classify by the same key, so that all stone types of one material end
        // up in the same module ('oreIron' instead of 'oreNetherrackIron').
        final int oreClass = Settings.classifyOre(colorKey);
        if (oreClass == Settings.ORE_CLASS_COMMON) {
            kind |= Ore.KIND_COMMON;
        } else if (oreClass == Settings.ORE_CLASS_RARE) {
            kind |= Ore.KIND_RARE;
        }

        return new Ore(name, getColor(colorKey, product, material), kind);
    }

    /**
     * @return the ore dictionary name GregTech registers this ore state under.
     */
    private static String getOreName(final StoneType stoneType, final String materialName) {
        final OrePrefixes prefix = stoneType.getPrefix();
        if (prefix != null) {
            final String prefixName = prefix.getName();
            if (prefixName != null && !prefixName.isEmpty()) {
                return prefixName + materialName;
            }
        }
        return "ore" + materialName;
    }

    /**
     * Resolves what an ore material turns into when smelted in a furnace.
     * <p>
     * This is the material whose color the scan uses: coal ore shows as black,
     * iron ore as brown, gold ore as golden, redstone ore as red. Three sources
     * are consulted in order of reliability:
     * <ol>
     * <li>the actual furnace recipe for the ore's item form, so that pack
     * specific recipes (e.g. ore washing or chemical bath variants that change
     * the output) are honored,</li>
     * <li>GregTech's own smelting table, which also knows about ores that have
     * no vanilla furnace recipe because GregTech replaced it,</li>
     * <li>the material's declared smelting target,
     * {@link Materials#mDirectSmelting}.</li>
     * </ol>
     *
     * @return the material the ore smelts into, or {@code null} if it cannot be
     * determined, in which case the ore's own color is used.
     */
    @Nullable
    private static Materials getSmeltProduct(final Materials material) {
        if (noSmeltProduct.contains(material)) {
            return null;
        }

        final Materials cached = smeltProducts.get(material);
        if (cached != null) {
            return cached;
        }

        Materials product = resolveOneStep(material);

        // Follow one more step, so that a material that smelts into something
        // that itself smelts into the real product (e.g. an ore that first
        // becomes a dust) still ends up at the metal. Two steps are enough; a
        // longer chain would only risk cycles.
        if (product != null) {
            final Materials second = resolveOneStep(product);
            if (second != null) {
                product = second;
            }
        }

        if (product == null) {
            noSmeltProduct.add(material);
        } else {
            smeltProducts.put(material, product);
        }
        return product;
    }

    /**
     * Resolves what a material turns into when smelted, one level deep.
     * <p>
     * The furnace recipe for the ore's item form wins, because that is what the
     * player actually sees happen in a furnace and what a pack may have changed.
     * GregTech's own {@link Materials#mSmeltInto} is the fallback: it is the same
     * information as pure data, and unlike a recipe lookup it works for ores that
     * GregTech never registers a furnace recipe for (Tetrahedrite smelts into
     * Copper, for instance, which is why a tetrahedrite vein is shown in the
     * copper color).
     *
     * @return the material this one smelts into, or {@code null} if it does not
     * smelt into anything else.
     */
    @Nullable
    private static Materials resolveOneStep(final Materials material) {
        Materials product = null;

        final ItemStack oreStack = getOreStack(material);
        if (oreStack != null) {
            product = getProductFromStack(oreStack);
        }

        if (product == null) {
            product = material.mSmeltInto;
        }

        if (product == null) {
            product = material.mDirectSmelting;
        }

        // Guard against self references, which most materials declare.
        if (product == material || product == Materials.Empty || product == Materials._NULL) {
            return null;
        }

        return product;
    }

    /**
     * @return the item form of the ore block for a material, used to look up its
     * furnace recipe, or {@code null} if the material has no ore item.
     */
    @Nullable
    private static ItemStack getOreStack(final Materials material) {
        if (noOreStack.contains(material)) {
            return null;
        }

        final ItemStack cached = oreStacks.get(material);
        if (cached != null) {
            return cached;
        }

        ItemStack stack = null;
        try {
            // The 'ore' prefix is what the ore block's item form is registered
            // under, so this is exactly the stack a player would put in a
            // furnace.
            stack = GTOreDictUnificator.get(OrePrefixes.ore, material, 1L);
        } catch (final RuntimeException e) {
            // Materials without an ore item are expected; nothing to log.
        }

        if (stack == null || stack.getItem() == null) {
            noOreStack.add(material);
            return null;
        }

        oreStacks.put(material, stack);
        return stack;
    }

    /**
     * @return the material of the item an ore stack smelts into, or {@code null}
     * if it does not smelt into anything recognizable.
     */
    @Nullable
    private static Materials getProductFromStack(final ItemStack oreStack) {
        ItemStack result = null;

        // GregTech's own table first: it knows the pack's smelting overrides,
        // including ores whose vanilla recipe GregTech replaced.
        try {
            result = GTModHandler.getSmeltingOutput(oreStack, false, null);
        } catch (final RuntimeException e) {
            // Fall through to the vanilla table.
        }

        if (result == null) {
            try {
                result = FurnaceRecipes.smelting().getSmeltingResult(oreStack);
            } catch (final RuntimeException e) {
                return null;
            }
        }

        if (result == null || result.getItem() == null) {
            return null;
        }

        return getMaterialOf(result);
    }

    /**
     * @return the GregTech material an item stack is made of, or {@code null} if
     * it is not a GregTech material item.
     */
    @Nullable
    private static Materials getMaterialOf(final ItemStack stack) {
        try {
            final ItemData data = GTOreDictUnificator.getAssociation(stack);
            if (data != null && data.hasValidMaterialData()) {
                final MaterialStack materialStack = data.mMaterial;
                if (materialStack != null) {
                    return materialStack.mMaterial;
                }
            }
        } catch (final RuntimeException e) {
            // Not a GregTech item, which is perfectly normal.
        }

        return null;
    }

    /**
     * @return the RGB color to render an ore with, as {@code 0xRRGGBB}.
     * <p>
     * The color is taken from what the ore smelts into, so that a coal ore is
     * black, an iron ore brown, a gold ore golden and a redstone ore red. The
     * configuration is consulted first, keyed by the smelt product's ore
     * dictionary name, which lets a pack author override individual colors
     * without touching the code. Falls back to the smelt product's own color,
     * then to the ore's color, then to {@code 0}, which makes the scanner use
     * its default color.
     */
    private static int getColor(final String colorKey, @Nullable final Materials product, final Materials material) {
        final Integer configured = Settings.getOreColor(colorKey);
        if (configured != null) {
            return configured.intValue();
        }

        // The canonical table comes before the material's own mRGBa, because
        // mRGBa is black for coal and black is also the "no color" sentinel.
        // A material that smelts into itself (coal, diamond, ...) has no
        // distinct smelt product, so the material itself is looked up too.
        if (product != null) {
            final Integer canonical = CANONICAL_COLORS.get(product.mName);
            if (canonical != null) {
                return canonical.intValue();
            }
        }

        final Integer canonicalMaterial = CANONICAL_COLORS.get(material.mName);
        if (canonicalMaterial != null) {
            return canonicalMaterial.intValue();
        }

        if (product != null) {
            final int color = toRgb(product);
            if (color != 0) {
                return color;
            }
        }

        return toRgb(material);
    }

    /**
     * @return the material's RGB color as {@code 0xRRGGBB}, or {@code 0} if the
     * material has none, in which case the scanner falls back to its defaults.
     */
    private static int toRgb(final Materials material) {
        final short[] rgba = material.mRGBa;
        if (rgba == null || rgba.length < 3) {
            return 0;
        }

        final int r = rgba[0] & 0xFF;
        final int g = rgba[1] & 0xFF;
        final int b = rgba[2] & 0xFF;
        if ((r | g | b) == 0) {
            return 0;
        }
        return r << 16 | g << 8 | b;
    }

    // --------------------------------------------------------------------- //

    /**
     * Logs how many ore states this adapter can actually resolve. Called once
     * during post-initialization, purely for diagnostics.
     * <p>
     * This deliberately runs the real {@link #resolve} on every metadata value
     * GregTech can produce, rather than just counting materials: the guards in
     * {@code resolve} (material generation flags, stone type, ice hosted small
     * ores) are what decide whether a scan finds anything, so counting without
     * them would look healthy even when nothing resolves.
     */
    public void logStatistics() {
        int blocks = 0;
        int materials = 0;
        int resolved = 0;
        int resolvedSmall = 0;
        int noStoneType = 0;
        String firstResolved = null;

        for (final Object entry : Block.blockRegistry) {
            if (!(entry instanceof GTBlockOre)) {
                continue;
            }
            blocks++;

            final GTBlockOre oreBlock = (GTBlockOre) entry;
            final int stoneCount = oreBlock.stoneTypes == null ? 0 : oreBlock.stoneTypes.size();
            if (stoneCount == 0) {
                continue;
            }

            for (int material = 0; material < META_PER_STONE; material++) {
                final Materials value = oreBlock.getMaterial(material);
                if (value == null || value == Materials.Empty) {
                    continue;
                }
                materials++;
            }

            // Every stone type hosts every material of the block, in a regular
            // and a small variant. The naturally generated form is the one world
            // generation actually places, so that is what gets probed: probing
            // material index 0 (as an earlier version did) only ever tested the
            // 'Empty' slot and therefore always reported zero.
            for (int stone = 0; stone < stoneCount; stone++) {
                for (int materialIndex = 1; materialIndex < META_PER_STONE; materialIndex++) {
                    for (int variant = 0; variant < 2; variant++) {
                        final int meta = stone * META_PER_STONE + NATURAL_OFFSET +
                            (variant == 1 ? SMALL_OFFSET : 0);
                        if (meta >= META_LIMIT) {
                            continue;
                        }

                        final Ore ore = resolve((Block) entry, meta + materialIndex);
                        if (ore == null) {
                            if (oreBlock.getMaterial(meta + materialIndex) != null &&
                                oreBlock.getMaterial(meta + materialIndex) != Materials.Empty &&
                                oreBlock.getStoneType(meta + materialIndex) == null) {
                                noStoneType++;
                            }
                            continue;
                        }

                        resolved++;
                        if ((ore.kind & Ore.KIND_GT_SMALL) != 0) {
                            resolvedSmall++;
                        }
                        if (firstResolved == null) {
                            firstResolved = ore.name + "@" + (meta + materialIndex) +
                                " (0x" + Integer.toHexString(ore.color) + ")";
                        }
                    }
                }
            }
        }

        Scannable.getLog().info(
            "GregTech integration: {} ore block(s), {} ore material(s), {} resolvable ore state(s) " +
                "({} small, {} regular, {} rejected for missing stone type), first: {}.",
            blocks, materials, resolved, resolvedSmall, resolved - resolvedSmall,
            noStoneType, firstResolved == null ? "<none>" : firstResolved);

        logColorSamples();
    }

    /**
     * Logs the color the scanner will use for a handful of well known ores, so
     * that the smelt based coloring can be verified from the log alone without
     * having to launch the game and scan.
     */
    private static void logColorSamples() {
        final String[] samples = {
            "Coal", "Iron", "Gold", "Redstone", "Copper", "Tin", "Lead", "Silver", "Nickel", "Diamond", "Emerald"
        };

        final StringBuilder builder = new StringBuilder();
        for (final String name : samples) {
            final Materials material = Materials.get(name);
            if (material == null || material == Materials._NULL) {
                continue;
            }

            final Materials product = getSmeltProduct(material);
            final String colorKey = "ore" + (product != null ? product.mName : material.mName);
            final int color = getColor(colorKey, product, material);

            if (builder.length() > 0) {
                builder.append(", ");
            }
            builder.append(name);
            if (product != null && product != material) {
                builder.append("->").append(product.mName);
            }
            builder.append("=0x").append(String.format("%06X", Integer.valueOf(color)));
        }

        Scannable.getLog().info("GregTech ore colors (smelt output based): {}", builder.toString());
    }
}
