package li.cil.scannable.client.scanning;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import li.cil.scannable.api.OreAdapterRegistry;
import li.cil.scannable.api.scanning.OreAdapter;
import li.cil.scannable.api.scanning.ScanResult;
import li.cil.scannable.common.Scannable;
import li.cil.scannable.common.config.Constants;
import li.cil.scannable.common.config.Settings;
import li.cil.scannable.common.item.ItemScannerModuleBlockConfigurable;
import li.cil.scannable.common.item.ItemScannerModuleBlockFluid;
import li.cil.scannable.common.item.ItemScannerModuleBlockOreCommon;
import li.cil.scannable.common.item.ItemScannerModuleBlockOreGtNormal;
import li.cil.scannable.common.item.ItemScannerModuleBlockOreGtSmall;
import li.cil.scannable.common.item.ItemScannerModuleBlockOreRare;
import li.cil.scannable.common.item.ItemScannerModuleRange;
import li.cil.scannable.util.BlockUtils;
import net.minecraft.block.Block;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.oredict.OreDictionary;
import org.lwjgl.opengl.GL11;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Provides scan results for the block based modules: common ores, rare ores, the
 * configurable block module and the fluid module.
 * <p>
 * 1.7.10 port note: there are no block states and no {@code BlockPos}, so block
 * states are identified by a packed {@code blockId << 16 | meta} key and the scan
 * volume is walked with three plain integer cursors.
 */
@SideOnly(Side.CLIENT)
public final class ScanResultProviderBlock extends AbstractScanResultProvider {
    public static final ScanResultProviderBlock INSTANCE = new ScanResultProviderBlock();

    // --------------------------------------------------------------------- //
    // Constants

    private static final int DEFAULT_COLOR = 0x4466CC;

    /**
     * Packed lightmap coordinate for "full bright": light value 15 in both the
     * block and the sky channel. Vertices without a brightness set carry no
     * lightmap coordinate at all, which the shader backend GTNH ships
     * (Angelica/GLSM) resolves against the current lightmap texture - in a dark
     * tunnel that is black, and the result is a completely invisible scan.
     */
    private static final int FULL_BRIGHTNESS = 0x00F000F0;

    private static final float BASE_ALPHA = 0.25f;
    private static final float MIN_ALPHA = 0.13f; // Slightly > 0.1f/0.8f
    private static final float STATE_SCANNED_ALPHA = 0.7f;

    /**
     * Relative luminance (0..1) below which an ore color counts as "dark".
     * <p>
     * Dark ores need different treatment than the rest. A black box blended
     * over dark stone is a no-op whatever its alpha: at alpha 0.25 over a wall
     * of roughly RGB(30,30,30), coal at RGB(26,26,26) lands on RGB(29,29,29),
     * which is indistinguishable from the wall. Raising the alpha does not help
     * either - the blend simply converges on the color of the background. The
     * only part of a dark result that can be seen in an unlit tunnel is its
     * rim, so dark colors get a high-contrast rim instead of the slight
     * brightening everything else gets.
     */
    private static final float DARK_COLOR_LUMINANCE = 0.35f;

    /**
     * Luminance the rim of a dark result is raised to.
     * <p>
     * This is deliberately close to white. At the previous 0.62 the rim was a
     * mid grey, which is itself close to the value of lit stone and read as
     * "another grey box" rather than as the outline of a black ore. Pushing it
     * to near-white is what turns the result into a readable pair: a black
     * interior bounded by a bright rim. The rim keeps the ore's hue, so coal
     * stays a neutral white-grey while a dark red ore gets a warm rim.
     */
    private static final float DARK_COLOR_RIM_LUMINANCE = 0.95f;

    /**
     * Alpha used for the fill of a dark result.
     * <p>
     * Nearly opaque on purpose. A translucent black fill does not read as
     * black: the blend pulls the stone behind it down by only a fraction, so
     * coal looked like "stone with a slight shadow". At 0.95 the interior is
     * essentially solid black, which is the color the player is meant to see,
     * and the bright rim below supplies the contrast that makes the silhouette
     * legible against lit and unlit terrain alike.
     */
    private static final float DARK_FILL_ALPHA = 0.95f;

    /** Line width used for the outline pass; 1px edges vanish at scan range. */
    private static final float OUTLINE_WIDTH = 2f;

    /**
     * Line width used for the outline of a dark result.
     * <p>
     * One pixel wider than the regular outline: for a dark ore the rim is the
     * only thing that identifies the shape, so it is given more screen space
     * than the decorative outline of a bright ore needs.
     */
    private static final float DARK_OUTLINE_WIDTH = 3f;

    /**
     * Upper bound for the number of tracked clusters per block state. Without a
     * cap, a scan of a large area containing a very common block could degrade
     * into quadratic behaviour. Results beyond the cap are still reported, they
     * are just no longer merged into clusters.
     */
    private static final int MAX_ROOTS_PER_STATE = 256;

    private static final String TAG_BLOCK = "block";
    private static final String TAG_META = "meta";

    /**
     * Number of metadata values enumerated for blocks that have no dedicated
     * adapter. 1.7.10 offers no way to enumerate the metadata values a block
     * actually uses, and vanilla blocks stay below 16, so this is a good
     * default. Blocks with wider metadata ranges (such as GregTech ores) are
     * covered by an {@link li.cil.scannable.api.scanning.OreAdapter} instead.
     */
    private static final int META_COUNT = 16;

    /**
     * Number of bits the metadata occupies in a packed state key. 1.7.10 block
     * metadata is a nibble array, but mods such as GregTech encode their ore
     * material and stone type into the metadata, which needs far more than four
     * bits (GregTech uses up to {@code 16000 + 1000 + materialIndex}).
     */
    private static final int META_BITS = 16;
    private static final int META_MASK = (1 << META_BITS) - 1;

    // Block state kinds stored in the lookup table.

    private static final byte KIND_COMMON = OreAdapter.Ore.KIND_COMMON;
    private static final byte KIND_RARE = OreAdapter.Ore.KIND_RARE;
    private static final byte KIND_FLUID = OreAdapter.Ore.KIND_FLUID;
    private static final byte KIND_GT_SMALL = OreAdapter.Ore.KIND_GT_SMALL;
    private static final byte KIND_GT_NORMAL = OreAdapter.Ore.KIND_GT_NORMAL;

    // --------------------------------------------------------------------- //
    // Lookup tables, rebuilt from the settings

    /**
     * Maps a packed {@code blockId << 16 | meta} state key to one of the
     * {@code KIND_*} constants.
     */
    private final Map<Long, Byte> stateKinds = new HashMap<>();

    /**
     * Maps a packed state key to the ore dictionary name (for ores) or the fluid
     * name (for fluids), used to look up the display color.
     */
    private final Map<Long, String> stateNames = new HashMap<>();

    /**
     * Maps a packed state key to an explicit color supplied by an
     * {@link OreAdapter}, used when the configuration has no color for the ore.
     */
    private final Map<Long, Integer> stateColors = new HashMap<>();

    /**
     * Block states already offered to the registered ore adapters, and the kinds
     * they resolved to. A state is resolved at most once; states no adapter knew
     * are remembered as such so they are not offered again.
     */
    private final Map<Long, Byte> adapterKinds = new HashMap<>();
    private final Set<Long> adapterChecked = new HashSet<>();

    private boolean cacheBuilt;

    private final Set<String> reportedStateDescFailures = new HashSet<>();
    private final Set<String> reportedFilterFailures = new HashSet<>();

    // --------------------------------------------------------------------- //
    // Scan state

    private boolean scanCommon;
    private boolean scanRare;
    private boolean scanFluids;
    private boolean scanGtSmall;
    private boolean scanGtNormal;

    private final List<ScanFilter> scanFilters = new ArrayList<>();

    private float sqRadius;
    private float sqOreRadius;

    private int minX, minY, minZ;
    private int maxX, maxY, maxZ;

    private int blocksPerTick;
    private int x, y, z;

    /**
     * Diagnostics for the current scan, logged once when it completes. Kept
     * because "the scanner shows nothing" is otherwise impossible to tell apart
     * from "the scan volume contained no ores": these counters say how many
     * blocks were looked at, how often an adapter had to be consulted and how
     * many states matched a module.
     */
    private int diagBlocksSeen;
    private int diagAdapterCalls;
    private int diagAdapterHits;
    private int diagMatched;

    /**
     * How many times {@link #render} has run since the last scan started, and
     * how many results it was handed in total. Logged once after the first few
     * frames so that "the scan found ores but nothing appears" can be split
     * into its two possible causes: {@code render} never being called (results
     * are being culled or dropped before they reach the renderer), or
     * {@code render} running with results but the draw calls having no visible
     * effect.
     */
    private int diagRenderCalls;
    private int diagRenderedResults;
    private int diagRootsDrawn;

    /**
     * The root result of every cluster found so far, grouped by state key.
     */
    private final Map<Long, List<ScanResultBlock>> resultRoots = new HashMap<>();

    /**
     * Scratch list for results containing the viewer, which have to be rendered
     * in a second pass with depth testing disabled.
     */
    private final List<ScanResultBlock> nonCulledResults = new ArrayList<>();

    // --------------------------------------------------------------------- //

    private ScanResultProviderBlock() {
    }

    // --------------------------------------------------------------------- //
    // Cache rebuilding

    /**
     * Rebuilds the block state to kind lookup table. Called whenever the server
     * settings are applied (see {@code Settings.setServerSettings}). Null safe:
     * an empty or half-initialized configuration simply yields an empty table.
     */
    public void rebuildOreCache() {
        stateKinds.clear();
        stateNames.clear();
        stateColors.clear();
        adapterKinds.clear();
        adapterChecked.clear();

        buildOreCache();

        cacheBuilt = true;
    }

    private void buildOreCache() {
        Scannable.getLog().info("Building block state lookup table...");

        final long start = System.currentTimeMillis();

        final Set<String> oreNamesBlacklist = toSet(Settings.getOreBlacklist());
        final Set<String> fluidBlacklist = toSet(Settings.getFluidBlacklist());

        // Ores, by ore dictionary entries of their item form.
        for (final Object entry : Block.blockRegistry) {
            if (!(entry instanceof Block)) {
                continue;
            }

            final Block block = (Block) entry;
            if (block == null || Item.getItemFromBlock(block) == null) {
                // Blocks without an item form cannot be looked up in the ore
                // dictionary, so they cannot be classified as ores.
                continue;
            }

            for (int meta = 0; meta < META_COUNT; meta++) {
                final ItemStack stack = BlockUtils.getItemStackFromBlock(block, meta, null);
                if (stack == null) {
                    continue;
                }

                final long stateKey = stateKey(block, meta);
                if (stateKey < 0) {
                    continue;
                }

                final int[] ids = OreDictionary.getOreIDs(stack);
                if (ids == null || ids.length == 0) {
                    continue;
                }

                boolean isCommon = false;
                boolean isRare = false;
                boolean blacklisted = false;
                String oreName = null;
                String coloredOreName = null;

                for (final int id : ids) {
                    final String name = OreDictionary.getOreName(id);
                    if (name == null) {
                        continue;
                    }

                    if (oreNamesBlacklist.contains(name)) {
                        // Any blacklisted ore dictionary entry disqualifies the
                        // whole block state, just like in the 1.10 version.
                        blacklisted = true;
                        break;
                    }

                    // Same classification rules as the GregTech adapter uses, so
                    // that both paths agree on what is common and what is rare.
                    final int oreClass = Settings.classifyOre(name);
                    if (oreClass == Settings.ORE_CLASS_COMMON) {
                        isCommon = true;
                    } else if (oreClass == Settings.ORE_CLASS_RARE) {
                        isRare = true;
                    } else {
                        continue;
                    }

                    oreName = name;
                    if (Settings.getOreColor(name) != null) {
                        coloredOreName = name;
                    }
                }

                if (blacklisted) {
                    continue;
                }

                if (isCommon) {
                    putStateKind(stateKey, KIND_COMMON, coloredOreName != null ? coloredOreName : oreName);
                } else if (isRare) {
                    putStateKind(stateKey, KIND_RARE, coloredOreName != null ? coloredOreName : oreName);
                }
            }
        }

        // Explicitly configured block states, in the form 'modid:name[prop=value,...]'.
        // 1.7.10 has no block states, so the property part is ignored and the
        // kind is applied to all metadata values of the named block.
        registerStates(Settings.getStatesCommon(), KIND_COMMON);
        registerStates(Settings.getStatesRare(), KIND_RARE);

        // Integrations with mods whose ores cannot be discovered through the ore
        // dictionary of a block's item form, because their metadata is outside
        // the range enumerated above (GregTech being the prime example: its ore
        // metadata encodes the material and stone type, going up to
        // 16000 + materialIndex). Those are resolved lazily per block state, see
        // resolveAdapterKind; nothing to enumerate up front.

        // Fluids, by the block their fluid still renders as.
        for (final Map.Entry<String, Fluid> entry : FluidRegistry.getRegisteredFluids().entrySet()) {
            final Fluid fluid = entry.getValue();
            if (fluid == null) {
                continue;
            }

            String fluidName = fluid.getName();
            if (fluidName == null || fluidName.isEmpty()) {
                fluidName = entry.getKey();
            }
            if (fluidName == null || fluidBlacklist.contains(fluidName)) {
                continue;
            }

            final Block block = fluid.getBlock();
            if (block == null) {
                continue;
            }

            final int blockId = Block.getIdFromBlock(block);
            if (blockId < 0) {
                continue;
            }

            for (int meta = 0; meta < META_COUNT; meta++) {
                putStateKind(stateKey(block, meta), KIND_FLUID, fluidName);
            }
        }

        Scannable.getLog().info("Built    block state lookup table in {} ms.", System.currentTimeMillis() - start);
    }

    /**
     * Looks up the kind of a block state, falling back to the registered ore
     * adapters for states the configuration and the ore dictionary did not
     * classify.
     */
    @Nullable
    private Byte getStateKind(final long stateKey, final Block block, final int meta) {
        final Byte kind = stateKinds.get(Long.valueOf(stateKey));
        if (kind != null) {
            return kind;
        }
        return resolveAdapterKind(stateKey, block, meta);
    }

    /**
     * Resolves the ore contributed by a registered
     * {@link li.cil.scannable.api.scanning.OreAdapter} for the given block state.
     * <p>
     * This covers mods whose ores cannot be found through the ore dictionary of
     * the item form of a block, because the ore is selected by metadata values
     * far beyond the range enumerated by {@link #META_COUNT}. GregTech is the
     * prime example: a single {@code gt.blockores*} block stores every material
     * in its metadata ({@code 8000 + stoneIndex * 1000 + materialIndex} for
     * natural ores, {@code 16000 + materialIndex} for small ones).
     * <p>
     * Adapters are only consulted once per block state; the outcome, including
     * a negative result, is cached.
     *
     * @return the packed state key and kind to use, or {@code null} if no
     * adapter knows the block state.
     */
    @Nullable
    private Byte resolveAdapterKind(final long stateKey, final Block block, final int meta) {
        if (adapterChecked.contains(Long.valueOf(stateKey))) {
            return adapterKinds.get(Long.valueOf(stateKey));
        }

        adapterChecked.add(Long.valueOf(stateKey));
        diagAdapterCalls++;

        final List<OreAdapter> adapters = OreAdapterRegistry.getAdapters();
        for (int i = 0; i < adapters.size(); i++) {
            final OreAdapter adapter = adapters.get(i);
            if (adapter == null) {
                continue;
            }

            final OreAdapter.Ore ore;
            try {
                ore = adapter.resolve(block, meta);
            } catch (final RuntimeException e) {
                Scannable.getLog().warn("Ore adapter " + adapter.getClass().getName() + " failed for " +
                    Settings.getBlockName(block) + "@" + meta + ", ignoring it for this state.", e);
                continue;
            }

            if (ore == null) {
                continue;
            }

            if (Settings.isOreBlacklisted(ore.name)) {
                return null;
            }

            diagAdapterHits++;

            final byte kind = ore.kind;
            stateNames.put(Long.valueOf(stateKey), ore.name);
            // Only used when the configuration has no color for the ore name.
            if (ore.color != 0) {
                stateColors.put(Long.valueOf(stateKey), Integer.valueOf(ore.color));
            }

            // Also record the kind in the main table, so that the color lookup
            // can tell an adapter supplied color from a configured one.
            stateKinds.put(Long.valueOf(stateKey), Byte.valueOf(kind));
            adapterKinds.put(Long.valueOf(stateKey), Byte.valueOf(kind));
            return Byte.valueOf(kind);
        }

        return null;
    }

    private void registerStates(final String[] stateDescs, final byte kind) {
        if (stateDescs == null) {
            return;
        }

        for (final String stateDesc : stateDescs) {
            if (stateDesc == null) {
                continue;
            }

            final String trimmed = stateDesc.trim();
            if (trimmed.isEmpty()) {
                continue;
            }

            // Strip the property list, which does not exist in 1.7.10.
            final int bracketIndex = trimmed.indexOf('[');
            final String name = (bracketIndex >= 0 ? trimmed.substring(0, bracketIndex) : trimmed).trim();
            if (name.isEmpty()) {
                continue;
            }

            final Block block = Block.getBlockFromName(name);
            if (block == null) {
                if (reportedStateDescFailures.add(trimmed)) {
                    Scannable.getLog().warn("Failed resolving block '{}' configured as a scan target, ignoring.", trimmed);
                }
                continue;
            }

            final int blockId = Block.getIdFromBlock(block);
            if (blockId < 0) {
                continue;
            }

            for (int meta = 0; meta < META_COUNT; meta++) {
                putStateKind(stateKey(block, meta), kind, null);
            }
        }
    }

    private void putStateKind(final long stateKey, final byte kind, @Nullable final String name) {
        final Byte existing = stateKinds.get(Long.valueOf(stateKey));
        if (existing != null && (existing.byteValue() & KIND_COMMON) != 0 && (kind & KIND_COMMON) == 0) {
            // Common always wins, mirroring the 1.10 implementation, where the
            // common bit takes precedence over the rare bit when scanning.
            return;
        }

        stateKinds.put(Long.valueOf(stateKey), Byte.valueOf(kind));
        if (name != null) {
            stateNames.put(Long.valueOf(stateKey), name);
        }
    }

    private int getColorForState(final long stateKey) {
        final String name = stateNames.get(Long.valueOf(stateKey));
        final Byte kind = stateKinds.get(Long.valueOf(stateKey));
        final Integer adapterColor = stateColors.get(Long.valueOf(stateKey));

        // Ores reported by an adapter win over the configuration: the adapter
        // derives the color from what the ore actually smelts into, which is
        // more accurate than the per-name table in the config (that table only
        // knows the handful of vanilla ore dictionary names). This matters for
        // GregTech in particular, where 'oreIron' covers every stone type but
        // the config entry was written for the vanilla ore block.
        if (adapterColor != null && kind != null &&
            (kind.byteValue() & (KIND_GT_SMALL | KIND_GT_NORMAL)) != 0) {
            return adapterColor.intValue();
        }

        if (name != null) {
            Integer color;
            if (kind != null && (kind.byteValue() & KIND_FLUID) != 0) {
                color = Settings.getFluidColor(name);
                if (color == null) {
                    color = Settings.getOreColor(name);
                }
            } else {
                color = Settings.getOreColor(name);
                if (color == null) {
                    color = Settings.getFluidColor(name);
                }
            }

            if (color != null) {
                return color.intValue();
            }
        }

        // Fall back to a color supplied by the ore adapter that reported this
        // state, if any (used for ores the configuration has no entry for).
        return adapterColor != null ? adapterColor.intValue() : DEFAULT_COLOR;
    }

    // --------------------------------------------------------------------- //
    // ScanResultProvider

    @Override
    public int getEnergyCost(final EntityPlayer player, final ItemStack module) {
        if (module == null) {
            return 0;
        }

        final Item item = module.getItem();
        if (item instanceof ItemScannerModuleBlockOreCommon) {
            return Settings.getEnergyCostModuleOreCommon();
        }
        if (item instanceof ItemScannerModuleBlockOreRare) {
            return Settings.getEnergyCostModuleOreRare();
        }
        if (item instanceof ItemScannerModuleBlockOreGtNormal) {
            return Settings.getEnergyCostModuleOreGtNormal();
        }
        if (item instanceof ItemScannerModuleBlockOreGtSmall) {
            return Settings.getEnergyCostModuleOreGtSmall();
        }
        if (item instanceof ItemScannerModuleBlockConfigurable) {
            return Settings.getEnergyCostModuleBlock();
        }
        if (item instanceof ItemScannerModuleBlockFluid) {
            return Settings.getEnergyCostModuleFluid();
        }
        if (item instanceof ItemScannerModuleRange) {
            // The range module is registered against this provider as well (it
            // has no provider of its own), but it only affects the scan radius.
            return Settings.getEnergyCostModuleRange();
        }

        return 0;
    }

    @Override
    public void initialize(final EntityPlayer player, final Collection<ItemStack> modules, final Vec3 center, final float radius, final int scanTicks) {
        super.initialize(player, modules, center, computeRadius(modules, radius), scanTicks);

        // The lookup table is normally built when the settings are applied; this
        // is just a safety net in case that never happened (e.g. when running
        // with a local config file only).
        if (!cacheBuilt) {
            rebuildOreCache();
        }

        scanCommon = false;
        scanRare = false;
        scanFluids = false;
        scanGtSmall = false;
        scanGtNormal = false;
        scanFilters.clear();

        diagBlocksSeen = 0;
        diagAdapterCalls = 0;
        diagAdapterHits = 0;
        diagMatched = 0;
        diagRenderCalls = 0;
        diagRenderedResults = 0;
        diagRootsDrawn = 0;

        if (modules != null) {
            for (final ItemStack module : modules) {
                if (module == null) {
                    continue;
                }

                final Item item = module.getItem();
                if (item instanceof ItemScannerModuleBlockOreCommon) {
                    scanCommon = true;
                } else if (item instanceof ItemScannerModuleBlockOreRare) {
                    scanRare = true;
                } else if (item instanceof ItemScannerModuleBlockOreGtNormal) {
                    scanGtNormal = true;
                } else if (item instanceof ItemScannerModuleBlockOreGtSmall) {
                    scanGtSmall = true;
                } else if (item instanceof ItemScannerModuleBlockFluid) {
                    scanFluids = true;
                } else if (item instanceof ItemScannerModuleBlockConfigurable) {
                    addScanFilterFromModule(module);
                }
            }
        }

        // Ores and fluids are limited to the ore radius, blocks chosen via the
        // configurable module only to the (larger) block radius.
        final float oreRadius = radius * Constants.MODULE_ORE_RADIUS_MULTIPLIER;
        sqOreRadius = oreRadius * oreRadius;
        sqRadius = this.radius * this.radius;

        minX = MathHelper.floor_double(this.center.xCoord - this.radius);
        minY = MathHelper.floor_double(this.center.yCoord - this.radius);
        minZ = MathHelper.floor_double(this.center.zCoord - this.radius);
        maxX = MathHelper.floor_double(this.center.xCoord + this.radius);
        maxY = MathHelper.floor_double(this.center.yCoord + this.radius);
        maxZ = MathHelper.floor_double(this.center.zCoord + this.radius);

        if (minY < 0) {
            minY = 0;
        }

        final int count = (maxX - minX + 1) * (maxY - minY + 1) * (maxZ - minZ + 1);
        blocksPerTick = MathHelper.ceiling_double_int(count / (double) Math.max(1, scanTicks));

        x = minX;
        y = minY - 1; // -1 because moveNext() increments before yielding a position.
        z = minZ;

        resultRoots.clear();
        nonCulledResults.clear();
    }

    @Override
    public void computeScanResults(final Consumer<ScanResult> callback) {
        if (callback == null || player == null) {
            return;
        }

        final World world = player.worldObj;
        if (world == null) {
            return;
        }

        for (int i = 0; i < blocksPerTick; i++) {
            if (!moveNext(world)) {
                return;
            }

            if (!world.blockExists(x, y, z)) {
                continue;
            }

            final Block block = world.getBlock(x, y, z);
            if (block == null || block.isAir(world, x, y, z)) {
                continue;
            }

            if (Settings.isBlockBlacklisted(block)) {
                continue;
            }

            final double sqDistance = squareDistanceToCenter(x + 0.5, y + 0.5, z + 0.5);
            if (sqDistance > sqRadius) {
                continue;
            }

            final int meta = world.getBlockMetadata(x, y, z);
            final long stateKey = stateKey(block, meta);
            if (stateKey < 0) {
                continue;
            }

            diagBlocksSeen++;

            // Block module: an exact block/metadata match is always reported,
            // independent of whether the block is an ore.
            if (anyFilterMatches(block, meta)) {
                addResult(new ScanResultBlock(stateKey, x, y, z, STATE_SCANNED_ALPHA), callback);
                continue;
            }

            if (!scanCommon && !scanRare && !scanFluids && !scanGtSmall && !scanGtNormal) {
                continue;
            }

            if (sqDistance > sqOreRadius) {
                continue;
            }

            final Byte kind = getStateKind(stateKey, block, meta);
            if (kind == null) {
                continue;
            }

            final boolean matches =
                (kind.byteValue() & KIND_COMMON) != 0 && scanCommon ||
                (kind.byteValue() & KIND_RARE) != 0 && scanRare ||
                (kind.byteValue() & KIND_FLUID) != 0 && scanFluids ||
                (kind.byteValue() & KIND_GT_SMALL) != 0 && scanGtSmall ||
                (kind.byteValue() & KIND_GT_NORMAL) != 0 && scanGtNormal;
            if (matches) {
                diagMatched++;
                addResult(new ScanResultBlock(stateKey, x, y, z, 0f), callback);
            }
        }
    }

    @Override
    public boolean isValid(final ScanResult result) {
        if (!(result instanceof ScanResultBlock)) {
            // Results of other providers are not ours to invalidate.
            return true;
        }

        final ScanResultBlock resultBlock = (ScanResultBlock) result;
        if (!resultBlock.isRoot()) {
            return false;
        }

        if (player == null || player.worldObj == null) {
            return true;
        }

        final World world = player.worldObj;
        final AxisAlignedBB bounds = resultBlock.bounds;
        final int blockX = MathHelper.floor_double(bounds.minX);
        final int blockY = MathHelper.floor_double(bounds.minY);
        final int blockZ = MathHelper.floor_double(bounds.minZ);

        if (!world.blockExists(blockX, blockY, blockZ)) {
            return false;
        }

        return stateKey(world.getBlock(blockX, blockY, blockZ), world.getBlockMetadata(blockX, blockY, blockZ)) == resultBlock.stateKey;
    }

    @Override
    public void render(final Entity entity, final List<ScanResult> results, final float partialTicks) {
        if (entity == null || results == null || results.isEmpty()) {
            return;
        }

        diagRenderCalls++;
        diagRenderedResults += results.size();
        final Vec3 viewerEyes = getViewerEyes(entity, partialTicks);
        final Vec3 rawLook = getViewerLook(entity);
        // Guard against a degenerate look vector, which would turn the focus
        // scale (and thus the alpha) into NaN.
        final Vec3 viewerLook = rawLook.lengthVector() > 1e-4 ? rawLook.normalize() : Vec3.createVectorHelper(0, 0, 1);

        final double posX = entity.prevPosX + (entity.posX - entity.prevPosX) * partialTicks;
        final double posY = entity.prevPosY + (entity.posY - entity.prevPosY) * partialTicks;
        final double posZ = entity.prevPosZ + (entity.posZ - entity.prevPosZ) * partialTicks;

        GL11.glPushMatrix();
        GL11.glTranslated(-posX, -posY, -posZ);

        // The depth test has to be off for the whole pass. Ores are almost
        // always buried, so with depth testing enabled every box is rejected by
        // the terrain in front of it and the scan appears to have found nothing
        // at all. This mirrors the 1.10 implementation, which disables depth for
        // its entire block pass for exactly this reason.
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        // Lighting would shade the boxes by the block light where they sit,
        // which in a dark tunnel makes them nearly black; the 1.10 version
        // disables it as well so the result colors stay readable.
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_BLEND);
        // Standard alpha blending, deliberately not the additive
        // (SRC_ALPHA, ONE) blend the 1.10 original uses. Additive blending
        // cannot draw a dark color: every channel is multiplied by the alpha
        // and then added to the framebuffer, so a black box contributes
        // exactly nothing and is invisible. Ores are colored by what they
        // smelt into, and the single most common ore - coal - is black, so
        // with additive blending coal veins would never show up no matter how
        // correct the rest of the pipeline is. Alpha blending draws dark
        // colors as dark translucent boxes, which is both visible and what
        // the smelt-output coloring is supposed to convey.
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDisable(GL11.GL_CULL_FACE);
        // Alpha test would discard the low-alpha fragments these boxes are made
        // of, so it has to go for the whole pass.
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        GL11.glDepthMask(false);

        nonCulledResults.clear();

        final Tessellator buffer = Tessellator.instance;

        buffer.startDrawingQuads();
        for (final ScanResult result : results) {
            if (!(result instanceof ScanResultBlock)) {
                continue;
            }

            final ScanResultBlock resultBlock = (ScanResultBlock) result;
            if (!resultBlock.isRoot()) {
                continue;
            }

            if (resultBlock.bounds.isVecInside(viewerEyes)) {
                // Results the viewer is inside of would be culled by the depth
                // test in a way that looks broken, so they are drawn last, with
                // depth testing disabled.
                nonCulledResults.add(resultBlock);
                continue;
            }

            drawResult(resultBlock, viewerEyes, viewerLook, buffer);
        }
        buffer.draw();

        if (!nonCulledResults.isEmpty()) {
            // Depth testing is already off for the whole pass; these boxes are
            // only drawn in a second batch so they land on top of the others.
            buffer.startDrawingQuads();
            for (int i = 0; i < nonCulledResults.size(); i++) {
                drawResult(nonCulledResults.get(i), viewerEyes, viewerLook, buffer);
            }
            buffer.draw();

            nonCulledResults.clear();
        }

        // Solid wireframe on top of the translucent fill. The fill alone is not
        // reliable here: GTNH ships Angelica, whose shader backend replaces the
        // fixed pipeline, and a low-alpha quad that ends up sampling a black
        // lightmap contributes nothing to the framebuffer. An opaque outline
        // does not depend on blending or the lightmap at all, so the results
        // stay readable even when the fill does not survive the render path.
        // This is the same approach the 1.7.10 XRay mods use.
        //
        // Two pixels wide: at scan range the clusters are far away, and a
        // single-pixel line is thin enough to disappear into the terrain noise
        // - which matters most for dark ores, whose outline is the only part
        // that is visible at all.
        //
        // Two passes, because a dark result gets a wider line than the rest and
        // the line width is global GL state: it cannot be varied inside one
        // draw call. The regular results are drawn first and the dark ones on
        // top, so a dark ore is never buried under a neighbouring bright one.
        int rootsDrawn = 0;

        GL11.glLineWidth(OUTLINE_WIDTH);
        buffer.startDrawing(GL11.GL_LINES);
        for (final ScanResult result : results) {
            if (!(result instanceof ScanResultBlock)) {
                continue;
            }

            final ScanResultBlock resultBlock = (ScanResultBlock) result;
            if (!resultBlock.isRoot() || isDarkColor(resultBlock.getColor())) {
                continue;
            }
            drawOutline(resultBlock, buffer);
            rootsDrawn++;
        }
        buffer.draw();

        GL11.glLineWidth(DARK_OUTLINE_WIDTH);
        buffer.startDrawing(GL11.GL_LINES);
        for (final ScanResult result : results) {
            if (!(result instanceof ScanResultBlock)) {
                continue;
            }

            final ScanResultBlock resultBlock = (ScanResultBlock) result;
            if (!resultBlock.isRoot() || !isDarkColor(resultBlock.getColor())) {
                continue;
            }
            drawOutline(resultBlock, buffer);
            rootsDrawn++;
        }
        buffer.draw();

        GL11.glLineWidth(1f);
        diagRootsDrawn += rootsDrawn;

        // Once, a few frames in, report what the renderer was actually handed.
        // Without this "found 926 ores but the screen stays empty" cannot be
        // split into "render() never ran" and "render() ran but drew nothing".
        if (diagRenderCalls == 20) {
            Scannable.getLog().info(
                "Block scan render: {} call(s), {} result(s) handed in, {} root cluster(s) drawn, " +
                    "last batch had {} root(s) of {} result(s).",
                diagRenderCalls, diagRenderedResults, diagRootsDrawn, rootsDrawn, results.size());
        }

        GL11.glDepthMask(true);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glEnable(GL11.GL_LIGHTING);
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_ALPHA_TEST);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glColor4f(1, 1, 1, 1);

        GL11.glPopMatrix();

        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
    }

    @Override
    public void reset() {
        super.reset();

        scanCommon = false;
        scanRare = false;
        scanFluids = false;
        scanGtSmall = false;
        scanGtNormal = false;
        scanFilters.clear();

        sqRadius = 0;
        sqOreRadius = 0;

        minX = minY = minZ = 0;
        maxX = maxY = maxZ = 0;

        blocksPerTick = 0;
        x = y = z = 0;

        resultRoots.clear();
        nonCulledResults.clear();
    }

    // --------------------------------------------------------------------- //
    // Scan filter (configurable block module)

    /**
     * Adds a block/metadata pair to the list of targets of the current scan. The
     * configurable block module normally stores its selection in its own NBT
     * data, which is read in {@link #initialize}; this allows setting the filter
     * programmatically as well.
     *
     * @param block the block to look for, ignored if {@code null}.
     * @param meta  the metadata of the block to look for.
     */
    public void setScanFilter(@Nullable final Block block, final int meta) {
        if (block == null) {
            return;
        }
        scanFilters.add(new ScanFilter(block, meta));
    }

    /**
     * Removes all block/metadata pairs set via {@link #setScanFilter}.
     */
    public void clearScanFilter() {
        scanFilters.clear();
    }

    private void addScanFilterFromModule(final ItemStack stack) {
        final NBTTagCompound nbt = stack.getTagCompound();
        if (nbt == null || !nbt.hasKey(TAG_BLOCK) || !nbt.hasKey(TAG_META)) {
            return;
        }

        final String blockName = nbt.getString(TAG_BLOCK);
        if (blockName == null || blockName.isEmpty()) {
            return;
        }

        final Block block = Block.getBlockFromName(blockName);
        if (block == null) {
            if (reportedFilterFailures.add(blockName)) {
                Scannable.getLog().warn("Failed resolving block '{}' configured in a block module, ignoring.", blockName);
            }
            return;
        }

        scanFilters.add(new ScanFilter(block, nbt.getInteger(TAG_META)));
    }

    private boolean anyFilterMatches(final Block block, final int meta) {
        for (int i = 0; i < scanFilters.size(); i++) {
            if (scanFilters.get(i).matches(block, meta)) {
                return true;
            }
        }
        return false;
    }

    // --------------------------------------------------------------------- //
    // Clustering

    private void addResult(final ScanResultBlock result, final Consumer<ScanResult> callback) {
        if (tryAddToCluster(result)) {
            return;
        }

        callback.accept(result);
        registerRoot(result);
    }

    private boolean tryAddToCluster(final ScanResultBlock result) {
        final List<ScanResultBlock> roots = resultRoots.get(Long.valueOf(result.stateKey));
        if (roots == null || roots.isEmpty()) {
            return false;
        }

        // A result is adjacent to a cluster if it touches it in the 26-neighbour
        // neighbourhood, i.e. if the cluster expanded by one block intersects it.
        final AxisAlignedBB expanded = result.bounds.expand(1, 1, 1);

        ScanResultBlock root = null;
        for (int i = 0; i < roots.size(); i++) {
            final ScanResultBlock candidate = roots.get(i).getRoot();
            if (candidate == root) {
                continue;
            }
            if (!candidate.bounds.intersectsWith(expanded)) {
                continue;
            }

            if (root == null) {
                root = candidate;
                root.add(result.bounds);
            } else {
                // Two previously separate clusters are now connected.
                candidate.setRoot(root);
            }
        }

        if (root == null) {
            return false;
        }

        result.parent = root;
        return true;
    }

    private void registerRoot(final ScanResultBlock result) {
        List<ScanResultBlock> roots = resultRoots.get(Long.valueOf(result.stateKey));
        if (roots == null) {
            roots = new ArrayList<>();
            resultRoots.put(Long.valueOf(result.stateKey), roots);
        }

        if (roots.size() < MAX_ROOTS_PER_STATE) {
            roots.add(result);
        }
    }

    // --------------------------------------------------------------------- //
    // Scan volume iteration

    private boolean moveNext(final World world) {
        y++;
        if (y > maxY || y >= world.getHeight()) {
            y = minY;
            x++;
            if (x > maxX) {
                x = minX;
                z++;
                if (z > maxZ) {
                    blocksPerTick = 0;
                    logScanStatistics();
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * Logs what the last scan actually looked at. This is the only reliable way
     * to tell "the scan found nothing because the volume held no ores" apart
     * from "the scan found nothing because every ore was rejected", which are
     * otherwise indistinguishable from the player's point of view.
     */
    private void logScanStatistics() {
        Scannable.getLog().info(
            "Block scan finished: {} block(s) inspected, {} matched a module, " +
                "{} ore adapter lookup(s) of which {} resolved. Modules: common={}, rare={}, " +
                "gtSmall={}, gtNormal={}, fluids={}, filters={}.",
            diagBlocksSeen, diagMatched, diagAdapterCalls, diagAdapterHits,
            scanCommon, scanRare, scanGtSmall, scanGtNormal, scanFluids, scanFilters.size());
    }

    private double squareDistanceToCenter(final double posX, final double posY, final double posZ) {
        final double dx = posX - center.xCoord;
        final double dy = posY - center.yCoord;
        final double dz = posZ - center.zCoord;
        return dx * dx + dy * dy + dz * dz;
    }

    /**
     * Packs a block/metadata pair into a single lookup key, in the same shape as
     * a 1.10 block state id: {@code blockId << 16 | meta}.
     * <p>
     * The key is a {@code long} because block ids are not limited to a nibble in
     * 1.7.10: mods such as EndlessIDs raise the block id limit to 32k, so a
     * {@code blockId << 16} packed into an {@code int} would overflow and
     * silently alias unrelated states.
     *
     * @return the key, or {@code -1} if the block is not registered.
     */
    private static long stateKey(@Nullable final Block block, final int meta) {
        if (block == null) {
            return -1;
        }

        try {
            final int blockId = Block.getIdFromBlock(block);
            if (blockId < 0) {
                return -1;
            }
            return ((long) blockId) << META_BITS | (meta & META_MASK);
        } catch (final RuntimeException e) {
            // Unregistered blocks have no id; treat them as not scannable.
            return -1;
        }
    }

    // --------------------------------------------------------------------- //
    // Rendering

    private static void drawResult(final ScanResultBlock result, final Vec3 viewerEyes, final Vec3 viewerLook, final Tessellator buffer) {
        final AxisAlignedBB bounds = result.bounds;

        final Vec3 toResult = result.getPosition().subtract(viewerEyes);
        final float lookDirDot = (float) viewerLook.dotProduct(toResult.normalize());
        final float sqLookDirDot = lookDirDot * lookDirDot;
        final float focusScale = MathHelper.clamp_float(sqLookDirDot * sqLookDirDot + 0.005f, 0.5f, 1f);

        final int color = result.getColor();
        final float r = ((color >> 16) & 0xFF) / 255f;
        final float g = ((color >> 8) & 0xFF) / 255f;
        final float b = (color & 0xFF) / 255f;
        float a = Math.max(MIN_ALPHA, Math.max(BASE_ALPHA, result.getAlphaOverride()) * focusScale);

        if (isDarkColor(color)) {
            // A dark fill over dark stone is a no-op at any alpha, but a denser
            // fill still separates the ore from mid-tone terrain: the blend
            // pulls the background toward the ore's color, so the interior
            // reads as a solid dark volume inside the bright rim below.
            a = Math.max(a, DARK_FILL_ALPHA);
        }

        // Full brightness. Without this the vertices carry no lightmap
        // coordinates, and the shader backend GTNH ships (Angelica/GLSM)
        // samples the lightmap anyway - in a dark tunnel that is black, which
        // multiplies the box to black and makes the whole scan invisible.
        // 0x00F000F0 is the canonical "full bright" packed lightmap value.
        buffer.setBrightness(FULL_BRIGHTNESS);

        drawCube(bounds.minX - 0.001, bounds.minY - 0.001, bounds.minZ - 0.001,
                 bounds.maxX + 0.001, bounds.maxY + 0.001, bounds.maxZ + 0.001,
                 r, g, b, a, buffer);
    }

    /**
     * Whether a color is dark enough that a translucent fill of it cannot be
     * told apart from the terrain it is drawn over.
     */
    private static boolean isDarkColor(final int color) {
        return luminance(color) < DARK_COLOR_LUMINANCE;
    }

    /** Rec. 709 relative luminance of an {@code 0xRRGGBB} color, in {@code 0..1}. */
    private static float luminance(final int color) {
        final float r = ((color >> 16) & 0xFF) / 255f;
        final float g = ((color >> 8) & 0xFF) / 255f;
        final float b = (color & 0xFF) / 255f;
        return 0.2126f * r + 0.7152f * g + 0.0722f * b;
    }

    /**
     * Blends one channel toward white by {@code mix}, returning it as a 0..255
     * channel value.
     * <p>
     * Mixing toward white rather than adding a constant keeps the hue: adding
     * 0x30 to a near-black color leaves it near-black, and adding it to an
     * already bright color clips. Mixing raises every dark channel
     * proportionally, so coal's rim comes out a clearly visible grey rather
     * than the same black with slightly different numbers.
     */
    private static int mixTowardWhite(final int channel, final float mix) {
        return Math.min(255, Math.round(channel + (255 - channel) * mix));
    }

    /**
     * The rim color used for a dark result: the ore's own hue lifted to
     * {@link #DARK_COLOR_RIM_LUMINANCE}.
     * <p>
     * Lifting by luminance rather than by a fixed channel offset is what makes
     * this work for coal. Coal is {@code 0x1A1A1A}; a fixed {@code +0x30}
     * offset leaves it at {@code 0x4A4A4A}, still darker than the lit stone
     * around it and therefore invisible. Scaling the color up until its
     * luminance reaches the target keeps the hue (a slightly warm grey for
     * coal, a dark red for nether quartz redstone variants) while guaranteeing
     * the rim is brighter than the terrain.
     */
    private static int rimColor(final int color) {
        final float current = luminance(color);
        // Pure black has no hue to scale, so it is lifted to a neutral grey.
        final float scale = current <= 0.0001f ? 0f : DARK_COLOR_RIM_LUMINANCE / current;
        final int r = liftChannel((color >> 16) & 0xFF, scale, current <= 0.0001f);
        final int g = liftChannel((color >> 8) & 0xFF, scale, current <= 0.0001f);
        final int b = liftChannel(color & 0xFF, scale, current <= 0.0001f);
        return (r << 16) | (g << 8) | b;
    }

    private static int liftChannel(final int channel, final float scale, final boolean pureBlack) {
        if (pureBlack) {
            return Math.round(DARK_COLOR_RIM_LUMINANCE * 255f);
        }
        return Math.min(255, Math.round(channel * scale));
    }

    /**
     * Draws the twelve edges of a result's bounding box as opaque lines.
     * <p>
     * This exists as a guaranteed-visible companion to the translucent fill:
     * lines need no blending, no alpha and no lightmap, so they survive render
     * paths that drop the fill entirely (GTNH's Angelica shaders being the
     * practical case).
     */
    private static void drawOutline(final ScanResultBlock result, final Tessellator buffer) {
        final AxisAlignedBB bounds = result.bounds;
        // The inset is larger for dark colors because their rim is what makes
        // them visible at all; keeping the same 0.002 offset would let the fill
        // z-fight it away on the surfaces facing the viewer.
        final int color = result.getColor();
        final boolean dark = isDarkColor(color);
        final double inset = dark ? 0.004 : 0.002;
        final double x0 = bounds.minX - inset;
        final double y0 = bounds.minY - inset;
        final double z0 = bounds.minZ - inset;
        final double x1 = bounds.maxX + inset;
        final double y1 = bounds.maxY + inset;
        final double z1 = bounds.maxZ + inset;

        // Opaque so the outline never depends on the blend state. Bright colors
        // only need a small lift to stand out; a dark ore color needs a real
        // one, because the whole point of the rim is to be visible where the
        // fill cannot be.
        if (dark) {
            final int rim = rimColor(color);
            buffer.setColorRGBA((rim >> 16) & 0xFF, (rim >> 8) & 0xFF, rim & 0xFF, 255);
        } else {
            buffer.setColorRGBA(
                Math.min(255, ((color >> 16) & 0xFF) + 0x30),
                Math.min(255, ((color >> 8) & 0xFF) + 0x30),
                Math.min(255, (color & 0xFF) + 0x30),
                255);
        }
        buffer.setBrightness(FULL_BRIGHTNESS);

        // Bottom face.
        buffer.addVertex(x0, y0, z0); buffer.addVertex(x1, y0, z0);
        buffer.addVertex(x1, y0, z0); buffer.addVertex(x1, y0, z1);
        buffer.addVertex(x1, y0, z1); buffer.addVertex(x0, y0, z1);
        buffer.addVertex(x0, y0, z1); buffer.addVertex(x0, y0, z0);

        // Top face.
        buffer.addVertex(x0, y1, z0); buffer.addVertex(x1, y1, z0);
        buffer.addVertex(x1, y1, z0); buffer.addVertex(x1, y1, z1);
        buffer.addVertex(x1, y1, z1); buffer.addVertex(x0, y1, z1);
        buffer.addVertex(x0, y1, z1); buffer.addVertex(x0, y1, z0);

        // Verticals.
        buffer.addVertex(x0, y0, z0); buffer.addVertex(x0, y1, z0);
        buffer.addVertex(x1, y0, z0); buffer.addVertex(x1, y1, z0);
        buffer.addVertex(x1, y0, z1); buffer.addVertex(x1, y1, z1);
        buffer.addVertex(x0, y0, z1); buffer.addVertex(x0, y1, z1);
    }

    // --------------------------------------------------------------------- //
    // Helpers

    private static float computeRadius(final Collection<ItemStack> modules, final float radius) {
        boolean scanOres = false;
        boolean scanState = false;
        boolean scanFluid = false;

        if (modules != null) {
            for (final ItemStack module : modules) {
                if (module == null) {
                    continue;
                }

                final Item item = module.getItem();
                scanOres |= item instanceof ItemScannerModuleBlockOreCommon;
                scanOres |= item instanceof ItemScannerModuleBlockOreRare;
                scanOres |= item instanceof ItemScannerModuleBlockOreGtNormal;
                scanOres |= item instanceof ItemScannerModuleBlockOreGtSmall;
                scanState |= item instanceof ItemScannerModuleBlockConfigurable;
                scanFluid |= item instanceof ItemScannerModuleBlockFluid;
            }
        }

        float effectiveRadius = 0;
        if (scanOres) {
            effectiveRadius = radius * Constants.MODULE_ORE_RADIUS_MULTIPLIER;
        }
        if (scanState || scanFluid) {
            effectiveRadius = Math.max(effectiveRadius, radius * Constants.MODULE_BLOCK_RADIUS_MULTIPLIER);
        }

        if (effectiveRadius <= 0) {
            // Only modules without a scanning component (e.g. the range module)
            // ended up here; fall back to the block radius.
            effectiveRadius = radius * Constants.MODULE_BLOCK_RADIUS_MULTIPLIER;
        }

        return effectiveRadius;
    }

    private static AxisAlignedBB union(final AxisAlignedBB a, final AxisAlignedBB b) {
        return AxisAlignedBB.getBoundingBox(
            Math.min(a.minX, b.minX), Math.min(a.minY, b.minY), Math.min(a.minZ, b.minZ),
            Math.max(a.maxX, b.maxX), Math.max(a.maxY, b.maxY), Math.max(a.maxZ, b.maxZ));
    }

    private static Set<String> toSet(@Nullable final String[] values) {
        final Set<String> set = new HashSet<>();
        if (values != null) {
            set.addAll(Arrays.asList(values));
        }
        return set;
    }

    // --------------------------------------------------------------------- //
    // Inner types

    /**
     * A block/metadata pair the configurable block module is looking for.
     */
    private static final class ScanFilter {
        private final Block block;
        private final int meta;

        private ScanFilter(final Block block, final int meta) {
            this.block = block;
            this.meta = meta;
        }

        private boolean matches(final Block block, final int meta) {
            return this.block == block && this.meta == meta;
        }
    }

    /**
     * A single scanned block. Blocks of the same kind that are adjacent are
     * merged into a cluster, which is represented by the cluster's root result.
     * Non-root results only keep their own position so that the root's bounds can
     * be grown, they are never rendered on their own.
     */
    private static final class ScanResultBlock implements ScanResult {
        private final long stateKey;
        private AxisAlignedBB bounds;
        @Nullable
        private ScanResultBlock parent;
        private final float alphaOverride;

        private ScanResultBlock(final long stateKey, final int x, final int y, final int z, final float alphaOverride) {
            this.stateKey = stateKey;
            this.bounds = AxisAlignedBB.getBoundingBox(x, y, z, x + 1, y + 1, z + 1);
            this.alphaOverride = alphaOverride;
        }

        private float getAlphaOverride() {
            return alphaOverride;
        }

        private boolean isRoot() {
            return parent == null;
        }

        private ScanResultBlock getRoot() {
            if (parent != null) {
                return parent.getRoot();
            }
            return this;
        }

        private void setRoot(final ScanResultBlock root) {
            if (parent != null) {
                parent.setRoot(root);
                return;
            }
            if (root == this) {
                return;
            }

            root.bounds = union(root.bounds, bounds);
            parent = root;
        }

        private void add(final AxisAlignedBB other) {
            bounds = union(bounds, other);
        }

        private int getColor() {
            return INSTANCE.getColorForState(stateKey);
        }

        // --------------------------------------------------------------------- //
        // ScanResult

        @Override
        public AxisAlignedBB getRenderBounds() {
            return bounds;
        }

        @Override
        public Vec3 getPosition() {
            return Vec3.createVectorHelper(
                (bounds.minX + bounds.maxX) * 0.5,
                (bounds.minY + bounds.maxY) * 0.5,
                (bounds.minZ + bounds.maxZ) * 0.5);
        }
    }
}
