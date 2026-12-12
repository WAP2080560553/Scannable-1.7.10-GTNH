package li.cil.scannable.common.config;

import li.cil.scannable.api.API;

/**
 * All the constant strings and tunables used by the mod.
 */
public final class Constants {
    // --------------------------------------------------------------------- //
    // Mod metadata

    public static final String MOD_NAME = "Scannable";

    public static final String PROXY_CLIENT = "li.cil.scannable.client.ProxyClient";
    public static final String PROXY_SERVER = "li.cil.scannable.server.ProxyServer";

    // --------------------------------------------------------------------- //
    // Item names

    public static final String ITEM_SCANNER = "scanner";
    public static final String ITEM_MODULE_BLANK = "module_blank";
    public static final String ITEM_MODULE_RANGE = "module_range";
    public static final String ITEM_MODULE_ANIMAL = "module_animal";
    public static final String ITEM_MODULE_MONSTER = "module_monster";
    public static final String ITEM_MODULE_ORE_COMMON = "module_ore_common";
    public static final String ITEM_MODULE_ORE_RARE = "module_ore_rare";
    public static final String ITEM_MODULE_ORE_GT_NORMAL = "module_ore_gt_normal";
    public static final String ITEM_MODULE_ORE_GT_SMALL = "module_ore_gt_small";
    public static final String ITEM_MODULE_BLOCK = "module_block";
    public static final String ITEM_MODULE_FLUID = "module_fluid";
    public static final String ITEM_MODULE_ENTITY = "module_entity";

    // --------------------------------------------------------------------- //
    // Configuration keys

    public static final String CONFIG_USE_ENERGY = "config.scannable.useEnergy";
    public static final String CONFIG_ENERGY_CAPACITY_SCANNER = "config.scannable.energyCapacityScanner";
    public static final String CONFIG_ENERGY_COST_MODULE_RANGE = "config.scannable.energyCostModuleRange";
    public static final String CONFIG_ENERGY_COST_MODULE_ANIMAL = "config.scannable.energyCostModuleAnimal";
    public static final String CONFIG_ENERGY_COST_MODULE_MONSTER = "config.scannable.energyCostModuleMonster";
    public static final String CONFIG_ENERGY_COST_MODULE_ORE_COMMON = "config.scannable.energyCostModuleOreCommon";
    public static final String CONFIG_ENERGY_COST_MODULE_ORE_RARE = "config.scannable.energyCostModuleOreRare";
    public static final String CONFIG_ENERGY_COST_MODULE_ORE_GT_NORMAL = "config.scannable.energyCostModuleOreGtNormal";
    public static final String CONFIG_ENERGY_COST_MODULE_ORE_GT_SMALL = "config.scannable.energyCostModuleOreGtSmall";
    public static final String CONFIG_ENERGY_COST_MODULE_BLOCK = "config.scannable.energyCostModuleBlock";
    public static final String CONFIG_ENERGY_COST_MODULE_FLUID = "config.scannable.energyCostModuleFluid";
    public static final String CONFIG_ENERGY_COST_MODULE_ENTITY = "config.scannable.energyCostModuleEntity";
    public static final String CONFIG_BASE_SCAN_RADIUS = "config.scannable.baseScanRadius";
    public static final String CONFIG_BLOCK_BLACKLIST = "config.scannable.blockBlacklist";
    public static final String CONFIG_ORE_BLACKLIST = "config.scannable.oreBlacklist";
    public static final String CONFIG_ORE_COLORS = "config.scannable.oreColors";
    public static final String CONFIG_ORES_COMMON = "config.scannable.oresCommon";
    public static final String CONFIG_ORES_RARE = "config.scannable.oresRare";
    public static final String CONFIG_STATES_COMMON = "config.scannable.statesCommon";
    public static final String CONFIG_STATES_RARE = "config.scannable.statesRare";
    public static final String CONFIG_INJECT_DEPTH_TEXTURE = "config.scannable.injectDepthTexture";
    public static final String CONFIG_FLUID_BLACKLIST = "config.scannable.fluidBlacklist";
    public static final String CONFIG_FLUID_COLORS = "config.scannable.fluidColors";
    public static final String CONFIG_LOG_BLOCK_DROP_LOOKUP_FAILURES = "config.scannable.logBlockDropLookupFailures";
    public static final String CONFIG_ENABLE_GT_ORES = "config.scannable.enableGregTechOres";

    // --------------------------------------------------------------------- //
    // GUI keys

    public static final String GUI_SCANNER_TITLE = "gui.scannable.scanner.title";
    public static final String GUI_SCANNER_MODULES = "gui.scannable.scanner.modules";
    public static final String GUI_SCANNER_MODULES_TOOLTIP = "gui.scannable.scanner.modules.tooltip";
    public static final String GUI_SCANNER_MODULES_INACTIVE = "gui.scannable.scanner.modules_inactive";
    public static final String GUI_SCANNER_MODULES_INACTIVE_TOOLTIP = "gui.scannable.scanner.modules_inactive.tooltip";
    public static final String GUI_SCANNER_PROGRESS = "gui.scannable.scanner.progress";
    public static final String GUI_OVERLAY_ENTITY_DETAILS = "gui.scannable.overlay.entity_details";
    public static final String GUI_OVERLAY_LABEL_DISTANCE = "gui.scannable.overlay.label_distance";

    // --------------------------------------------------------------------- //
    // Chat messages

    public static final int CHAT_LINE_ID = 1000000000 + API.MOD_ID.hashCode() % 1000000000;

    public static final String MESSAGE_NO_SCAN_MODULES = "message.scannable.no_scan_modules";
    public static final String MESSAGE_NOT_ENOUGH_ENERGY = "message.scannable.not_enough_energy";
    public static final String MESSAGE_BLOCK_BLACKLISTED = "message.scannable.block_blacklisted";

    // --------------------------------------------------------------------- //
    // Item tooltips

    public static final String TOOLTIP_SCANNER = "tooltip.scannable.scanner";
    public static final String TOOLTIP_SCANNER_ENERGY = "tooltip.scannable.scanner.energy";
    public static final String TOOLTIP_SCANNER_FOOD_COST = "tooltip.scannable.scanner.food_cost";
    public static final String TOOLTIP_SCANNER_HEALTH_COST = "tooltip.scannable.scanner.health_cost";
    public static final String TOOLTIP_MODULE_ENERGY_COST = "tooltip.scannable.module.energy_cost";
    public static final String TOOLTIP_MODULE_RANGE = "tooltip.scannable.module_range";
    public static final String TOOLTIP_MODULE_ANIMAL = "tooltip.scannable.module_animal";
    public static final String TOOLTIP_MODULE_MONSTER = "tooltip.scannable.module_monster";
    public static final String TOOLTIP_MODULE_ORE_COMMON = "tooltip.scannable.module_ore_common";
    public static final String TOOLTIP_MODULE_ORE_RARE = "tooltip.scannable.module_ore_rare";
    public static final String TOOLTIP_MODULE_ORE_GT_NORMAL = "tooltip.scannable.module_ore_gt_normal";
    public static final String TOOLTIP_MODULE_ORE_GT_SMALL = "tooltip.scannable.module_ore_gt_small";
    public static final String TOOLTIP_MODULE_BLOCK = "tooltip.scannable.module_block";
    public static final String TOOLTIP_MODULE_BLOCK_NAME = "tooltip.scannable.module_block.name";
    public static final String TOOLTIP_MODULE_FLUID = "tooltip.scannable.module_fluid";
    public static final String TOOLTIP_MODULE_ENTITY = "tooltip.scannable.module_entity";
    public static final String TOOLTIP_MODULE_ENTITY_NAME = "tooltip.scannable.module_entity.name";

    // --------------------------------------------------------------------- //
    // Tunables

    public static final int SCAN_COMPUTE_DURATION = 40;
    public static final int SCAN_INITIAL_RADIUS = 10;
    public static final int SCAN_TIME_OFFSET = 200;
    public static final int SCAN_GROWTH_DURATION = 2000;
    public static final int SCAN_STAY_DURATION = 10000;

    public static final int REFERENCE_RENDER_DISTANCE = 12;
    public static final int CHUNK_SIZE = 16;

    public static final int SCANNER_ACTIVE_MODULE_COUNT = 3;
    public static final int SCANNER_INACTIVE_MODULE_COUNT = 6;
    public static final int SCANNER_TOTAL_MODULE_COUNT = SCANNER_ACTIVE_MODULE_COUNT + SCANNER_INACTIVE_MODULE_COUNT;

    public static final float MODULE_ORE_RADIUS_MULTIPLIER = 0.25f;
    public static final float MODULE_BLOCK_RADIUS_MULTIPLIER = 0.5f;

    private Constants() {
    }
}
