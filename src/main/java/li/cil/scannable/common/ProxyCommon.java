package li.cil.scannable.common;

import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import li.cil.scannable.api.API;
import li.cil.scannable.common.init.Items;
import li.cil.scannable.common.integration.Integration;
import li.cil.scannable.common.network.Network;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

/**
 * Common (server and client) proxy.
 */
public class ProxyCommon {
    public void preInit(final FMLPreInitializationEvent event) {
        API.creativeTab = new CreativeTab();

        Items.register();
        Integration.preInit(event);
    }

    public void init(final FMLInitializationEvent event) {
        Items.addRecipes();
        Network.INSTANCE.init();
        Integration.init(event);
    }

    public void postInit(final FMLPostInitializationEvent event) {
        Integration.postInit(event);
    }

    /**
     * Registers an item with the mod's creative tab and unlocalized name.
     *
     * @param name  the registry name.
     * @param stack the item instance.
     * @return the registered item.
     */
    public <T extends Item> T registerItem(final String name, final T stack) {
        stack.setUnlocalizedName(API.MOD_ID + "." + name);
        stack.setCreativeTab(API.creativeTab);
        cpw.mods.fml.common.registry.GameRegistry.registerItem(stack, name);
        return stack;
    }

    /**
     * Convenience for ore dictionary shaped recipes.
     */
    protected static ItemStack stack(final Item item) {
        return new ItemStack(item);
    }

    protected static String ore(final String name) {
        return name;
    }
}
