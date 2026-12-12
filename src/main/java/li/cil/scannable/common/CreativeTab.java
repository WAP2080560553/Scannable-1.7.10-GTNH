package li.cil.scannable.common;

import li.cil.scannable.common.init.Items;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

/**
 * The mod's creative tab.
 */
public final class CreativeTab extends CreativeTabs {
    public CreativeTab() {
        super(li.cil.scannable.api.API.MOD_ID);
    }

    @Override
    public Item getTabIconItem() {
        return Items.scanner;
    }

    @Override
    public ItemStack getIconItemStack() {
        return Items.scanner == null ? null : new ItemStack(Items.scanner);
    }
}
