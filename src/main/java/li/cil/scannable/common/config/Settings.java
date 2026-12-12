package li.cil.scannable.common.config;

import li.cil.scannable.client.scanning.ScanResultProviderBlock;
import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.common.config.Property;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;

import javax.annotation.Nullable;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * The mod's configuration. Replaces the 1.10 annotation based config.
 */
public final class Settings {
    // --------------------------------------------------------------------- //
    // Energy

    private static boolean useEnergy = false;
    private static int energyCapacityScanner = 5000;

    private static int energyCostModuleRange = 100;
    private static int energyCostModuleAnimal = 25;
    private static int energyCostModuleMonster = 50;
    private static int energyCostModuleOreCommon = 75;
    private static int energyCostModuleOreRare = 100;
    private static int energyCostModuleOreGtNormal = 100;
    private static int energyCostModuleOreGtSmall = 75;
    private static int energyCostModuleBlock = 100;
    private static int energyCostModuleFluid = 50;
    private static int energyCostModuleEntity = 75;

    // --------------------------------------------------------------------- //
    // Food cost

    /**
     * How much hunger one scan drains when the scanner is not configured to run
     * on energy, in drumstick icons.
     * <p>
     * Hunger is the default cost, because a GTNH player usually has a full
     * hunger bar and no charged scanner, and the scanner is a convenience item
     * rather than a tool that should need its own power infrastructure.
     * {@link net.minecraft.util.FoodStats} counts 20 units for a full bar and
     * two units per drumstick icon, so this is doubled when it is applied.
     */
    private static int scanFoodCost = 1;

    /**
     * How many half hearts a scan costs when the player does not have enough
     * hunger to pay {@link #scanFoodCost}.
     * <p>
     * Stored in half hearts (the unit {@code EntityPlayer.attackEntityFrom}
     * works in), so 1 is half a heart and 9 is the full 4.5 hearts.
     */
    private static int scanHealthCost = 1;

    // --------------------------------------------------------------------- //
    // Scanning

    private static int baseScanRadius = 64;

    private static String[] blockBlacklist = {"minecraft:command_block"};
    private static String[] oreBlacklist = {};
    private static String[] oresCommon = {
        "oreCoal", "oreIron", "oreRedstone", "glowstone", "oreCopper", "oreTin", "oreLead",
        "oreAluminum", "oreAluminium", "oreCinnabar"
    };
    private static String[] oresRare = {};
    private static String[] statesCommon = {};
    private static String[] statesRare = {};
    /**
     * Built-in ore color defaults.
     * <p>
     * Kept separate from the live {@link #oreColors} table because the live
     * table is replaced with the on-disk values by {@link #load(File)}; the
     * defaults have to survive that so missing entries can be re-added on
     * every load.
     */
    private static final String[] DEFAULT_ORE_COLORS = {
        // Coal is drawn in sand rather than in its own color. Black ore is
        // invisible against dark stone in an unlit tunnel no matter how it is
        // rendered: a black fill over a near-black wall is a no-op, and the
        // bright-rim workaround tried in 1.0.1/1.0.2 turned every coal vein into
        // a glaring white box that dominated the screen. Colouring it the way
        // sand is coloured solves the problem at the source - the result is a
        // light, warm block that reads instantly as "something is here" without
        // any special-case rendering.
        "oreCoal=0xDBCFA3",
        "oreLignite=0xB98A5C",
        "oreIron=0xA17951",
        "oreGold=0xF4F71F",
        "oreLapis=0x4863F0",
        "oreDiamond=0x48E2F0",
        "oreRedstone=0xE61E1E",
        "oreEmerald=0x12BA16",
        "oreQuartz=0xB3D9D2",
        "glowstone=0xE9E68E",
        "oreCopper=0xE4A020",
        "oreLead=0x8187C3",
        "oreMithril=0x97D5FE",
        "oreNickel=0xD0D3AC",
        "orePlatinum=0x7AC0FD",
        "oreSilver=0xE8F2FB",
        "oreTin=0xCCE4FE",
        "oreAluminum=0xCBE4E2",
        "oreAluminium=0xCBE4E2",
        "orePlutonium=0x9DE054",
        "oreUranium=0x9DE054",
        "oreYellorium=0xD8E054",
        "oreArdite=0xB77E11",
        "oreCobalt=0x413BB8",
        "oreCinnabar=0xF5DA25",
        "oreInfusedAir=0xF7E677",
        "oreInfusedFire=0xDC7248",
        "oreInfusedWater=0x9595D5",
        "oreInfusedEarth=0x49B45A",
        "oreInfusedOrder=0x9FF2DE",
        "oreInfusedEntropy=0x545476"
    };

    /**
     * The live color table: what is actually on disk, with any default entry
     * that the file is missing appended by {@link #load(File)}.
     */
    private static String[] oreColors = DEFAULT_ORE_COLORS;

    private static String[] fluidBlacklist = {};
    private static String[] fluidColors = {"water=0x4275DC", "lava=0xE26723"};

    private static boolean injectDepthTexture = true;
    private static boolean logBlockDropLookupFailures = false;

    // --------------------------------------------------------------------- //
    // GregTech integration

    private static boolean enableGregTechOres = true;
    private static String[] gregTechOreBlacklist = {};

    // --------------------------------------------------------------------- //
    // Derived state

    /**
     * Naming convention GregTech (and most other mods) follow for ore dictionary
     * ore entries: {@code oreIron}, {@code oreCinnabar}, ... Everything matching
     * this is treated as an ore, and as rare unless configured otherwise.
     */
    private static final Pattern ORE_NAME_PATTERN = Pattern.compile("^ore[A-Z].*$");

    /**
     * Version of the on-disk configuration layout, bumped whenever an existing
     * file needs one-time migration. 0 means "written before the marker
     * existed", which is what {@link #load(File)} uses to detect configs from
     * 1.0.0-1.0.3.
     */
    private static final int CONFIG_VERSION = 1;

    /** Result of {@link #classifyOre(String)}: not an ore. */
    public static final int ORE_CLASS_NONE = 0;
    /** Result of {@link #classifyOre(String)}: a common ore. */
    public static final int ORE_CLASS_COMMON = 1;
    /** Result of {@link #classifyOre(String)}: a rare ore. */
    public static final int ORE_CLASS_RARE = 2;

    private static final Set<String> blockBlacklistSet = new HashSet<>();
    private static final Set<String> oresCommonSet = new HashSet<>();
    private static final Set<String> oresRareSet = new HashSet<>();
    private static final Map<String, Integer> oreColorMap = new LinkedHashMap<>();
    private static final Map<String, Integer> fluidColorMap = new LinkedHashMap<>();

    // --------------------------------------------------------------------- //
    // Accessors

    public static boolean useEnergy() {
        return useEnergy;
    }

    public static int getEnergyCapacityScanner() {
        return energyCapacityScanner;
    }

    public static int getEnergyCostModuleRange() {
        return energyCostModuleRange;
    }

    public static int getEnergyCostModuleAnimal() {
        return energyCostModuleAnimal;
    }

    public static int getEnergyCostModuleMonster() {
        return energyCostModuleMonster;
    }

    public static int getEnergyCostModuleOreCommon() {
        return energyCostModuleOreCommon;
    }

    public static int getEnergyCostModuleOreRare() {
        return energyCostModuleOreRare;
    }

    public static int getEnergyCostModuleOreGtNormal() {
        return energyCostModuleOreGtNormal;
    }

    public static int getEnergyCostModuleOreGtSmall() {
        return energyCostModuleOreGtSmall;
    }

    public static int getEnergyCostModuleBlock() {
        return energyCostModuleBlock;
    }

    public static int getEnergyCostModuleFluid() {
        return energyCostModuleFluid;
    }

    public static int getEnergyCostModuleEntity() {
        return energyCostModuleEntity;
    }

    /**
     * Hunger drained by one scan, in half drumsticks ({@code FoodStats} units).
     * Only used when {@link #useEnergy()} is {@code false}.
     */
    public static int getScanFoodCost() {
        return scanFoodCost;
    }

    /**
     * Damage taken when a scan cannot be paid with hunger, in half hearts.
     * Only used when {@link #useEnergy()} is {@code false}.
     */
    public static int getScanHealthCost() {
        return scanHealthCost;
    }

    public static int getBaseScanRadius() {
        return baseScanRadius;
    }

    public static boolean isBlockBlacklisted(final Block block) {
        if (block == null) {
            return true;
        }
        return isBlockBlacklisted(getBlockName(block));
    }

    public static boolean isBlockBlacklisted(final String blockName) {
        return blockName != null && blockBlacklistSet.contains(blockName);
    }

    public static String[] getOreBlacklist() {
        return oreBlacklist;
    }

    /**
     * @param oreName the ore dictionary style name of an ore, e.g. {@code oreIron}.
     * @return whether ores with the given name must never be scanned.
     */
    public static boolean isOreBlacklisted(@Nullable final String oreName) {
        if (oreName == null) {
            return true;
        }
        for (final String entry : oreBlacklist) {
            if (entry != null && entry.equalsIgnoreCase(oreName)) {
                return true;
            }
        }
        return false;
    }

    public static String[] getOresCommon() {
        return oresCommon;
    }

    public static String[] getOresRare() {
        return oresRare;
    }

    /**
     * @param oreName an ore dictionary style name, e.g. {@code oreIron}.
     * @return whether the configuration lists the ore as common.
     */
    public static boolean isOreCommon(@Nullable final String oreName) {
        return oreName != null && oresCommonSet.contains(oreName);
    }

    /**
     * @param oreName an ore dictionary style name, e.g. {@code oreIron}.
     * @return whether the configuration lists the ore as rare.
     */
    public static boolean isOreRare(@Nullable final String oreName) {
        return oreName != null && oresRareSet.contains(oreName);
    }

    /**
     * Classifies an ore by name, using the same rules as the ore dictionary
     * based scan: an explicitly configured common ore is common, an explicitly
     * configured rare ore and anything following the {@code oreXxx} naming
     * convention is rare, everything else is not an ore at all.
     * <p>
     * Both the generic scan and the GregTech integration use this, so that they
     * agree on what is common and what is rare.
     *
     * @param oreName the ore dictionary style name, e.g. {@code oreIron}.
     * @return {@link #ORE_CLASS_COMMON}, {@link #ORE_CLASS_RARE} or
     * {@link #ORE_CLASS_NONE}.
     */
    public static int classifyOre(@Nullable final String oreName) {
        if (oreName == null || oreName.isEmpty()) {
            return ORE_CLASS_NONE;
        }
        if (oresCommonSet.contains(oreName)) {
            return ORE_CLASS_COMMON;
        }
        if (oresRareSet.contains(oreName) || ORE_NAME_PATTERN.matcher(oreName).matches()) {
            return ORE_CLASS_RARE;
        }
        return ORE_CLASS_NONE;
    }

    public static String[] getStatesCommon() {
        return statesCommon;
    }

    public static String[] getStatesRare() {
        return statesRare;
    }

    public static String[] getFluidBlacklist() {
        return fluidBlacklist;
    }

    public static boolean injectDepthTexture() {
        return injectDepthTexture;
    }

    public static boolean logBlockDropLookupFailures() {
        return logBlockDropLookupFailures;
    }

    public static boolean enableGregTechOres() {
        return enableGregTechOres;
    }

    public static boolean isGregTechOreBlacklisted(final String oreName) {
        if (oreName == null) {
            return true;
        }
        for (final String entry : gregTechOreBlacklist) {
            if (entry != null && entry.equalsIgnoreCase(oreName)) {
                return true;
            }
        }
        return false;
    }

    @Nullable
    public static Integer getOreColor(final String oreName) {
        return oreColorMap.get(oreName);
    }

    @Nullable
    public static Integer getFluidColor(final String fluidName) {
        return fluidColorMap.get(fluidName);
    }

    public static Map<String, Integer> getOreColors() {
        return oreColorMap;
    }

    public static Map<String, Integer> getFluidColors() {
        return fluidColorMap;
    }

    // --------------------------------------------------------------------- //
    // Loading

    public static void load(final File configFile) {
        final Configuration config = new Configuration(configFile);
        config.load();

        // A config written by 1.0.0-1.0.3 has no version marker. Those versions
        // defaulted to energy, so every existing file says useEnergy=true, and
        // simply changing the default would leave every upgrading player on the
        // old cost model forever. The absence of the marker is what identifies
        // such a file; the marker is written immediately afterwards, so the
        // migration runs exactly once and later edits to useEnergy stick.
        final boolean legacyConfig = !config.hasKey(Configuration.CATEGORY_GENERAL, "configVersion");
        final int configVersion = config.getInt("configVersion", Configuration.CATEGORY_GENERAL, CONFIG_VERSION, 0, Integer.MAX_VALUE,
            "Internal version of this configuration file. Do not edit; it drives one-time migrations.");
        final boolean migrating = legacyConfig || configVersion < CONFIG_VERSION;

        useEnergy = config.getBoolean("useEnergy", Configuration.CATEGORY_GENERAL, useEnergy,
            "Whether the scanner should consume energy (RF/EU) when scanning. " +
            "When false (the default) a scan costs hunger instead: see scanFoodCost and scanHealthCost.");

        if (migrating) {
            // 1.0.0-1.0.3 wrote their energy default ("true") into every file
            // they generated, so an existing true is almost certainly not a
            // deliberate choice - the config never offered another option. A
            // player who really wants energy can set it again now that the
            // marker below exists and stops this from running a second time.
            useEnergy = false;
        }

        scanFoodCost = config.getInt("scanFoodCost", "cost", scanFoodCost, 0, 5,
            "Hunger drained by one scan when useEnergy is false, in drumstick icons (0..5). " +
            "0 makes scans free as long as the player is not starving.");
        scanHealthCost = config.getInt("scanHealthCost", "cost", scanHealthCost, 1, 9,
            "Half hearts of damage taken by one scan when the player's hunger is too low to pay scanFoodCost " +
            "(1..9, i.e. 0.5 to 4.5 hearts).");

        energyCapacityScanner = config.getInt("energyCapacityScanner", "energy", energyCapacityScanner, 0, Integer.MAX_VALUE,
            "The maximum amount of energy (RF) the scanner can store.");

        energyCostModuleRange = config.getInt("energyCostModuleRange", "energy", energyCostModuleRange, 0, Integer.MAX_VALUE,
            "The energy cost of a scan using the range module.");
        energyCostModuleAnimal = config.getInt("energyCostModuleAnimal", "energy", energyCostModuleAnimal, 0, Integer.MAX_VALUE,
            "The energy cost of a scan using the animal module.");
        energyCostModuleMonster = config.getInt("energyCostModuleMonster", "energy", energyCostModuleMonster, 0, Integer.MAX_VALUE,
            "The energy cost of a scan using the monster module.");
        energyCostModuleOreCommon = config.getInt("energyCostModuleOreCommon", "energy", energyCostModuleOreCommon, 0, Integer.MAX_VALUE,
            "The energy cost of a scan using the common ore module.");
        energyCostModuleOreRare = config.getInt("energyCostModuleOreRare", "energy", energyCostModuleOreRare, 0, Integer.MAX_VALUE,
            "The energy cost of a scan using the rare ore module.");
        energyCostModuleOreGtNormal = config.getInt("energyCostModuleOreGtNormal", "energy", energyCostModuleOreGtNormal, 0, Integer.MAX_VALUE,
            "The energy cost of a scan using the GregTech normal ore module.");
        energyCostModuleOreGtSmall = config.getInt("energyCostModuleOreGtSmall", "energy", energyCostModuleOreGtSmall, 0, Integer.MAX_VALUE,
            "The energy cost of a scan using the GregTech small ore module.");
        energyCostModuleBlock = config.getInt("energyCostModuleBlock", "energy", energyCostModuleBlock, 0, Integer.MAX_VALUE,
            "The energy cost of a scan using the block module.");
        energyCostModuleFluid = config.getInt("energyCostModuleFluid", "energy", energyCostModuleFluid, 0, Integer.MAX_VALUE,
            "The energy cost of a scan using the fluid module.");
        energyCostModuleEntity = config.getInt("energyCostModuleEntity", "energy", energyCostModuleEntity, 0, Integer.MAX_VALUE,
            "The energy cost of a scan using the entity module.");

        baseScanRadius = config.getInt("baseScanRadius", "scanning", baseScanRadius, 16, 128,
            "The base radius of a scan, in blocks. Can be increased by range modules.");

        blockBlacklist = config.getStringList("blockBlacklist", "scanning", blockBlacklist,
            "Blocks that may never be scanned, as 'modid:name' registry names.");

        oreBlacklist = config.getStringList("oreBlacklist", "scanning", oreBlacklist,
            "Ore dictionary names that may never be scanned.");
        oresCommon = config.getStringList("oresCommon", "scanning", oresCommon,
            "Ore dictionary names of ores that are considered common.");
        oresRare = config.getStringList("oresRare", "scanning", oresRare,
            "Ore dictionary names of ores that are considered rare.");
        statesCommon = config.getStringList("statesCommon", "scanning", statesCommon,
            "Block states considered common, in the form 'modid:name[property=value,...]'.");
        statesRare = config.getStringList("statesRare", "scanning", statesRare,
            "Block states considered rare, in the form 'modid:name[property=value,...]'.");
        oreColors = config.getStringList("oreColors", "scanning", oreColors,
            "Colors used for ores, in the form 'oreName=0xRRGGBB'.");
        if (migrating) {
            // Only on the one-time upgrade pass. Running it on every load would
            // mean a player who deliberately sets coal back to its old dark
            // color gets it overwritten again on the next launch.
            final String[] migratedOreColors = migrateOreColors(oreColors);
            if (migratedOreColors != oreColors) {
                final Property property = config.getCategory("scanning").get("oreColors");
                if (property != null) {
                    property.set(migratedOreColors);
                }
                oreColors = migratedOreColors;
            }
        }
        // Runs on every load, not just the upgrade pass. Forge writes list
        // properties entry by entry and never merges new defaults into a file
        // that already exists, so a color added to the defaults in a later
        // version is invisible to every existing installation forever - that is
        // exactly how lignite ended up falling back to its near-black canonical
        // color and disappearing. Appending the missing defaults here is the
        // only way a new default reaches an existing config. A name the player
        // already has is never touched, so their own colors still win.
        final String[] filledOreColors = addMissingOreColors(oreColors);
        if (filledOreColors != oreColors) {
            final Property property = config.getCategory("scanning").get("oreColors");
            if (property != null) {
                property.set(filledOreColors);
            }
            oreColors = filledOreColors;
        }
        fluidBlacklist = config.getStringList("fluidBlacklist", "scanning", fluidBlacklist,
            "Fluid names that may never be scanned.");
        fluidColors = config.getStringList("fluidColors", "scanning", fluidColors,
            "Colors used for fluids, in the form 'fluidName=0xRRGGBB'.");

        injectDepthTexture = config.getBoolean("injectDepthTexture", "rendering", injectDepthTexture,
            "Whether to render the expanding scan wave. In the 1.10 original this toggled a depth texture " +
            "injected into the world render pass; 1.7.10 cannot sample the main framebuffer's depth buffer, " +
            "so the wave is plain geometry and this simply turns it on or off. " +
            "Disable if you run into graphics issues.");
        logBlockDropLookupFailures = config.getBoolean("logBlockDropLookupFailures", "debug", logBlockDropLookupFailures,
            "Log block states for which looking up the corresponding item stack failed. Useful for debugging.");

        enableGregTechOres = config.getBoolean("enableGregTechOres", "integration", enableGregTechOres,
            "Whether GregTech ores should be supported by the ore scanner module.");
        gregTechOreBlacklist = config.getStringList("gregTechOreBlacklist", "integration", gregTechOreBlacklist,
            "GregTech materials that should not be scanned, by material name (e.g. 'Iron').");

        if (migrating) {
            // Write the migrated value and the marker unconditionally. Relying
            // on hasChanged() would be wrong here: if nothing else in the file
            // changed, the migration would silently not be persisted and would
            // force useEnergy back to false on every single launch, making the
            // energy mode impossible to turn on.
            config.get(Configuration.CATEGORY_GENERAL, "useEnergy", false).set(useEnergy);
            config.get(Configuration.CATEGORY_GENERAL, "configVersion", CONFIG_VERSION).set(CONFIG_VERSION);
            config.save();
        }

        if (config.hasChanged()) {
            config.save();
        }

        rebuildDerivedState();
    }

    /**
     * Appends every built-in default color whose name is absent from the given
     * table.
     * <p>
     * Forge writes a list property out entry by entry and never merges new
     * defaults into a file that already exists. A color added to the defaults in
     * a later version therefore never reaches an existing installation, and the
     * ore silently keeps whatever fallback color the code has - for lignite that
     * fallback was a near-black that is invisible against dark stone. Filling in
     * the gaps on every load is what makes newly introduced defaults visible.
     * <p>
     * Only names that are entirely missing are added. A name that is present
     * keeps the player's value, even if it differs from the default, so an
     * intentional override is never overwritten.
     *
     * @param colors the configured color table.
     * @return the given table plus the missing defaults, or the same instance
     *         when nothing was missing.
     */
    private static String[] addMissingOreColors(final String[] colors) {
        if (colors == null) {
            return DEFAULT_ORE_COLORS.clone();
        }

        final Set<String> present = new HashSet<>();
        for (final String entry : colors) {
            final String name = parseColorName(entry);
            if (!name.isEmpty()) {
                present.add(name);
            }
        }

        final List<String> missing = new ArrayList<>();
        for (final String entry : DEFAULT_ORE_COLORS) {
            final String name = parseColorName(entry);
            if (!name.isEmpty() && !present.contains(name)) {
                missing.add(entry);
            }
        }

        if (missing.isEmpty()) {
            return colors;
        }

        final String[] filled = Arrays.copyOf(colors, colors.length + missing.size());
        for (int i = 0; i < missing.size(); i++) {
            filled[colors.length + i] = missing.get(i);
        }
        return filled;
    }

    /**
     * Brings an existing configuration file up to the current defaults for the
     * colors that changed meaning between versions.
     * <p>
     * Forge writes every entry of a list property into the file, so a config
     * generated by 1.0.0-1.0.2 keeps its old {@code oreCoal=0x433E3B} forever
     * and the new sand color would never reach an existing installation. Only
     * the exact old default is rewritten: a color the player picked themselves
     * is left alone.
     *
     * @param colors the configured color table.
     * @return the same table with superseded defaults replaced.
     */
    private static String[] migrateOreColors(final String[] colors) {
        if (colors == null) {
            return new String[0];
        }

        boolean changed = false;
        final String[] migrated = new String[colors.length];
        for (int i = 0; i < colors.length; i++) {
            final String entry = colors[i];
            migrated[i] = entry;
            if (entry == null) {
                continue;
            }

            final String name = parseColorName(entry);
            final int[] parsed = parseColorEntry(entry);
            if (parsed == null) {
                continue;
            }

            // Coal used to be near-black, which is exactly the color that could
            // not be seen. Lignite had a similar brown-black that read as stone.
            if ("oreCoal".equals(name) && parsed[0] == 0x433E3B) {
                migrated[i] = "oreCoal=0xDBCFA3";
                changed = true;
            } else if ("oreLignite".equals(name) && parsed[0] == 0x2B1F14) {
                migrated[i] = "oreLignite=0xB98A5C";
                changed = true;
            }
        }

        return changed ? migrated : colors;
    }

    /**
     * Rebuilds the derived lookup tables from the raw config values.
     */
    public static void rebuildDerivedState() {
        blockBlacklistSet.clear();
        for (final String entry : blockBlacklist) {
            if (entry != null && !entry.isEmpty()) {
                blockBlacklistSet.add(entry.toLowerCase(Locale.ROOT));
            }
        }

        oresCommonSet.clear();
        for (final String entry : oresCommon) {
            if (entry != null && !entry.isEmpty()) {
                oresCommonSet.add(entry);
            }
        }

        oresRareSet.clear();
        for (final String entry : oresRare) {
            if (entry != null && !entry.isEmpty()) {
                oresRareSet.add(entry);
            }
        }

        oreColorMap.clear();
        for (final String entry : oreColors) {
            final int[] parsed = parseColorEntry(entry);
            if (parsed != null) {
                oreColorMap.put(parseColorName(entry), parsed[0]);
            }
        }

        fluidColorMap.clear();
        for (final String entry : fluidColors) {
            final int[] parsed = parseColorEntry(entry);
            if (parsed != null) {
                fluidColorMap.put(parseColorName(entry), parsed[0]);
            }
        }
    }

    @Nullable
    private static int[] parseColorEntry(@Nullable final String entry) {
        if (entry == null) {
            return null;
        }
        final int index = entry.indexOf('=');
        if (index <= 0 || index >= entry.length() - 1) {
            return null;
        }
        try {
            return new int[]{Integer.decode(entry.substring(index + 1).trim())};
        } catch (final NumberFormatException e) {
            return null;
        }
    }

    private static String parseColorName(@Nullable final String entry) {
        if (entry == null) {
            return "";
        }
        final int index = entry.indexOf('=');
        return index > 0 ? entry.substring(0, index).trim() : "";
    }

    public static String getBlockName(final Block block) {
        final Object name = Block.blockRegistry.getNameForObject(block);
        if (name instanceof ResourceLocation) {
            return ((ResourceLocation) name).toString().toLowerCase(Locale.ROOT);
        }
        return String.valueOf(name).toLowerCase(Locale.ROOT);
    }

    /**
     * Applies settings received from the server. The client uses these instead of
     * its local configuration file so that all players see the same results.
     */
    public static void setServerSettings(final ServerSettings settings) {
        if (settings == null) {
            return;
        }

        useEnergy = settings.useEnergy;
        energyCapacityScanner = settings.energyCapacityScanner;
        energyCostModuleRange = settings.energyCostModuleRange;
        energyCostModuleAnimal = settings.energyCostModuleAnimal;
        energyCostModuleMonster = settings.energyCostModuleMonster;
        energyCostModuleOreCommon = settings.energyCostModuleOreCommon;
        energyCostModuleOreRare = settings.energyCostModuleOreRare;
        energyCostModuleOreGtNormal = settings.energyCostModuleOreGtNormal;
        energyCostModuleOreGtSmall = settings.energyCostModuleOreGtSmall;
        energyCostModuleBlock = settings.energyCostModuleBlock;
        energyCostModuleFluid = settings.energyCostModuleFluid;
        energyCostModuleEntity = settings.energyCostModuleEntity;

        scanFoodCost = settings.scanFoodCost;
        scanHealthCost = settings.scanHealthCost;

        baseScanRadius = settings.baseScanRadius;

        blockBlacklist = settings.blockBlacklist;
        oreBlacklist = settings.oreBlacklist;
        oresCommon = settings.oresCommon;
        oresRare = settings.oresRare;
        statesCommon = settings.statesCommon;
        statesRare = settings.statesRare;
        oreColors = settings.oreColors;
        fluidBlacklist = settings.fluidBlacklist;
        fluidColors = settings.fluidColors;

        enableGregTechOres = settings.enableGregTechOres;
        gregTechOreBlacklist = settings.gregTechOreBlacklist;

        rebuildDerivedState();

        ScanResultProviderBlock.INSTANCE.rebuildOreCache();
    }

    public static ServerSettings createServerSettings() {
        final ServerSettings settings = new ServerSettings();
        settings.useEnergy = useEnergy;
        settings.energyCapacityScanner = energyCapacityScanner;
        settings.energyCostModuleRange = energyCostModuleRange;
        settings.energyCostModuleAnimal = energyCostModuleAnimal;
        settings.energyCostModuleMonster = energyCostModuleMonster;
        settings.energyCostModuleOreCommon = energyCostModuleOreCommon;
        settings.energyCostModuleOreRare = energyCostModuleOreRare;
        settings.energyCostModuleOreGtNormal = energyCostModuleOreGtNormal;
        settings.energyCostModuleOreGtSmall = energyCostModuleOreGtSmall;
        settings.energyCostModuleBlock = energyCostModuleBlock;
        settings.energyCostModuleFluid = energyCostModuleFluid;
        settings.energyCostModuleEntity = energyCostModuleEntity;
        settings.scanFoodCost = scanFoodCost;
        settings.scanHealthCost = scanHealthCost;
        settings.baseScanRadius = baseScanRadius;
        settings.blockBlacklist = blockBlacklist;
        settings.oreBlacklist = oreBlacklist;
        settings.oresCommon = oresCommon;
        settings.oresRare = oresRare;
        settings.statesCommon = statesCommon;
        settings.statesRare = statesRare;
        settings.oreColors = oreColors;
        settings.fluidBlacklist = fluidBlacklist;
        settings.fluidColors = fluidColors;
        settings.enableGregTechOres = enableGregTechOres;
        settings.gregTechOreBlacklist = gregTechOreBlacklist;
        return settings;
    }

    private Settings() {
    }
}
