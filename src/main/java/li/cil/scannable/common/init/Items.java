package li.cil.scannable.common.init;

import cpw.mods.fml.common.registry.GameRegistry;
import li.cil.scannable.api.API;
import li.cil.scannable.common.config.Constants;
import li.cil.scannable.common.item.AbstractItemScannerModule;
import li.cil.scannable.common.item.ItemScanner;
import li.cil.scannable.common.item.ItemScannerModuleAnimal;
import li.cil.scannable.common.item.ItemScannerModuleBlank;
import li.cil.scannable.common.item.ItemScannerModuleBlockConfigurable;
import li.cil.scannable.common.item.ItemScannerModuleBlockFluid;
import li.cil.scannable.common.item.ItemScannerModuleBlockOreCommon;
import li.cil.scannable.common.item.ItemScannerModuleBlockOreGtNormal;
import li.cil.scannable.common.item.ItemScannerModuleBlockOreGtSmall;
import li.cil.scannable.common.item.ItemScannerModuleBlockOreRare;
import li.cil.scannable.common.item.ItemScannerModuleEntity;
import li.cil.scannable.common.item.ItemScannerModuleMonster;
import li.cil.scannable.common.item.ItemScannerModuleRange;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.ShapedOreRecipe;
import net.minecraftforge.oredict.ShapelessOreRecipe;

/**
 * Item registration and recipes.
 * <p>
 * Note that the scan result providers are deliberately <em>not</em> registered
 * here: they are client-only classes, and this class runs on the dedicated
 * server as well. They are registered by the client proxy instead.
 */
public final class Items {
    public static Item scanner;

    public static Item moduleBlank;
    public static Item moduleRange;
    public static Item moduleAnimal;
    public static Item moduleMonster;
    public static Item moduleOreCommon;
    public static Item moduleOreRare;
    public static Item moduleOreGtNormal;
    public static Item moduleOreGtSmall;
    public static Item moduleBlock;
    public static Item moduleFluid;
    public static Item moduleEntity;

    // --------------------------------------------------------------------- //

    public static void register() {
        scanner = register(Constants.ITEM_SCANNER, new ItemScanner());

        moduleBlank = register(Constants.ITEM_MODULE_BLANK, new ItemScannerModuleBlank());
        moduleRange = register(Constants.ITEM_MODULE_RANGE, new ItemScannerModuleRange());
        moduleAnimal = register(Constants.ITEM_MODULE_ANIMAL, new ItemScannerModuleAnimal());
        moduleMonster = register(Constants.ITEM_MODULE_MONSTER, new ItemScannerModuleMonster());
        moduleOreCommon = register(Constants.ITEM_MODULE_ORE_COMMON, new ItemScannerModuleBlockOreCommon());
        moduleOreRare = register(Constants.ITEM_MODULE_ORE_RARE, new ItemScannerModuleBlockOreRare());
        moduleOreGtNormal = register(Constants.ITEM_MODULE_ORE_GT_NORMAL, new ItemScannerModuleBlockOreGtNormal());
        moduleOreGtSmall = register(Constants.ITEM_MODULE_ORE_GT_SMALL, new ItemScannerModuleBlockOreGtSmall());
        moduleBlock = register(Constants.ITEM_MODULE_BLOCK, new ItemScannerModuleBlockConfigurable());
        moduleFluid = register(Constants.ITEM_MODULE_FLUID, new ItemScannerModuleBlockFluid());
        moduleEntity = register(Constants.ITEM_MODULE_ENTITY, new ItemScannerModuleEntity());
    }

    public static void addRecipes() {
        // Scanner.
        //
        // The three metal slots use GregTech's metals rather than the vanilla
        // ones, which is what makes the scanner feel like part of a GTNH pack
        // instead of a mod that dropped in from a different game: copper for
        // the casing, tin for the solder, bronze for the frame. The ore
        // dictionary names are used so the recipe still accepts whatever
        // variant the pack provides, and each one falls back to its vanilla
        // counterpart if GregTech (or another mod supplying that metal) is
        // absent - a recipe that silently cannot be crafted is worse than one
        // made of iron and gold.
        GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(scanner),
            "I I",
            "BRB",
            "GQG",
            'I', oreOr("ingotCopper", "ingotIron"),
            'B', Blocks.iron_bars,
            'R', "dustRedstone",
            'G', oreOr("ingotTin", "ingotGold"),
            'Q', oreOr("ingotBronze", "gemQuartz")));

        // Blank module
        GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(moduleBlank, 2),
            "GGG",
            "CRC",
            "CNC",
            'G', "dyeGreen",
            'C', net.minecraft.init.Items.clay_ball,
            'R', "dustRedstone",
            'N', "nuggetGold"));

        // Modules
        GameRegistry.addRecipe(new ShapelessOreRecipe(new ItemStack(moduleRange), moduleBlank, net.minecraft.init.Items.ender_pearl));
        GameRegistry.addRecipe(new ShapelessOreRecipe(new ItemStack(moduleAnimal), moduleBlank, net.minecraft.init.Items.leather));
        GameRegistry.addRecipe(new ShapelessOreRecipe(new ItemStack(moduleMonster), moduleBlank, net.minecraft.init.Items.bone));
        GameRegistry.addRecipe(new ShapelessOreRecipe(new ItemStack(moduleOreCommon), moduleBlank, new ItemStack(net.minecraft.init.Items.coal, 1, 0)));
        GameRegistry.addRecipe(new ShapelessOreRecipe(new ItemStack(moduleOreRare), moduleBlank, "gemDiamond"));
        GameRegistry.addRecipe(new ShapelessOreRecipe(new ItemStack(moduleBlock), moduleBlank, Blocks.stone));
        GameRegistry.addRecipe(new ShapelessOreRecipe(new ItemStack(moduleFluid), moduleBlank, net.minecraft.init.Items.water_bucket));
        GameRegistry.addRecipe(new ShapelessOreRecipe(new ItemStack(moduleEntity), moduleBlank, "lead"));
    }

    // --------------------------------------------------------------------- //

    /**
     * An ore dictionary ingredient that degrades gracefully.
     * <p>
     * {@code ShapedOreRecipe} accepts a list of alternatives, but an empty
     * alternative list makes the recipe uncraftable. Since the GregTech metals
     * are only present when GregTech is installed, the preferred name is
     * checked first and the fallback is used when nothing registered it - which
     * is also why the ore dictionary is consulted at recipe-registration time
     * rather than trusted blindly.
     *
     * @param preferred the ore dictionary name to use when it exists.
     * @param fallback  the name to use otherwise.
     * @return the ingredient to hand to the recipe.
     */
    private static Object oreOr(final String preferred, final String fallback) {
        return net.minecraftforge.oredict.OreDictionary.getOres(preferred).isEmpty() ? fallback : preferred;
    }

    public static boolean isScanner(final ItemStack stack) {
        return isItem(stack, scanner);
    }

    /**
     * Whether a stack is a usable scanner module.
     * <p>
     * This must be answerable on the server, so it only looks at the item type;
     * the blank module is a crafting part and is not a usable module.
     */
    public static boolean isModule(final ItemStack stack) {
        if (stack == null || !(stack.getItem() instanceof AbstractItemScannerModule)) {
            return false;
        }
        return ((AbstractItemScannerModule) stack.getItem()).hasScanningComponent();
    }

    public static boolean isRangeModule(final ItemStack stack) {
        return isItem(stack, moduleRange);
    }

    public static boolean isOreCommonModule(final ItemStack stack) {
        return isItem(stack, moduleOreCommon);
    }

    public static boolean isOreRareModule(final ItemStack stack) {
        return isItem(stack, moduleOreRare);
    }

    public static boolean isBlockModule(final ItemStack stack) {
        return isItem(stack, moduleBlock);
    }

    public static boolean isFluidModule(final ItemStack stack) {
        return isItem(stack, moduleFluid);
    }

    private static boolean isItem(final ItemStack stack, final Item item) {
        return stack != null && stack.getItem() == item;
    }

    private static Item register(final String name, final Item item) {
        item.setUnlocalizedName(API.MOD_ID + "." + name);
        item.setCreativeTab(API.creativeTab);
        item.setTextureName(API.MOD_ID + ":" + name);
        GameRegistry.registerItem(item, name);
        return item;
    }

    private Items() {
    }
}
