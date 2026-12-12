package li.cil.scannable.common.integration.gregtech;

import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.registry.GameRegistry;
import li.cil.scannable.api.OreAdapterRegistry;
import li.cil.scannable.common.Scannable;
import li.cil.scannable.common.init.Items;
import li.cil.scannable.common.integration.ModIDs;
import li.cil.scannable.common.integration.ModProxy;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.ShapelessOreRecipe;

/**
 * Adds the ores of GregTech 5 to the scanner's ore lookup table.
 * <p>
 * GregTech does not expose its ores through plain item stacks that the generic
 * ore dictionary scan can find: a single {@code gt.blockores*} block stores every
 * material in its metadata, using the encoding
 * {@code natural: 8000 + stoneIndex * 1000 + materialIndex} and
 * {@code small: 16000 + materialIndex}. The generic scan only enumerates
 * metadata values {@code 0..15}, so GregTech ores are contributed through a
 * dedicated {@link li.cil.scannable.api.scanning.OreAdapter} instead.
 */
public enum ModProxyGregTech implements ModProxy {
    INSTANCE;

    private boolean available;

    @Override
    public boolean isAvailable() {
        return cpw.mods.fml.common.Loader.isModLoaded(ModIDs.GREGTECH);
    }

    @Override
    public void preInit(final FMLPreInitializationEvent event) {
        // Registration only; the ores themselves are enumerated in postInit,
        // once GregTech has finished setting up its material table.
        OreAdapterRegistry.register(GregTechOreAdapter.INSTANCE);
        available = true;
    }

    @Override
    public void init(final FMLInitializationEvent event) {
        // The two GregTech specific ore modules only make sense when GregTech is
        // installed, so their recipes are registered here rather than in
        // Items.addRecipes. Both use GregTech's own ore dictionary entries so
        // they work with whatever material set the pack has; if a pack somehow
        // lacks them the recipe is simply skipped instead of producing a recipe
        // that can never be crafted.
        addModuleRecipe(Items.moduleOreGtNormal, "crushedIron");
        addModuleRecipe(Items.moduleOreGtSmall, "dustSmallIron");
    }

    private void addModuleRecipe(final net.minecraft.item.Item module, final String ingredient) {
        if (module == null || Items.moduleBlank == null) {
            return;
        }
        if (net.minecraftforge.oredict.OreDictionary.getOres(ingredient).isEmpty()) {
            Scannable.getLog().warn("GregTech ore dictionary entry '{}' is missing, skipping the recipe for {}.",
                ingredient, module.getUnlocalizedName());
            return;
        }
        GameRegistry.addRecipe(new ShapelessOreRecipe(new ItemStack(module), Items.moduleBlank, ingredient));
    }

    @Override
    public void postInit(final FMLPostInitializationEvent event) {
        if (available) {
            GregTechOreAdapter.INSTANCE.logStatistics();
        }
    }
}
