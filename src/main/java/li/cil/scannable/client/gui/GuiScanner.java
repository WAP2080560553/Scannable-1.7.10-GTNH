package li.cil.scannable.client.gui;

import li.cil.scannable.common.config.Constants;
import li.cil.scannable.common.container.ContainerScanner;
import li.cil.scannable.common.inventory.InventoryScanner;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Slot;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.List;

/**
 * The scanner's module configuration GUI.
 */
public final class GuiScanner extends GuiContainer {
    private static final ResourceLocation BACKGROUND = new ResourceLocation(li.cil.scannable.api.API.MOD_ID, "textures/gui/container/scanner.png");

    private final InventoryScanner inventory;

    public GuiScanner(final EntityPlayer player, final ContainerScanner container) {
        super(container);
        this.inventory = (InventoryScanner) container.getSlot(0).inventory;
        xSize = 176;
        ySize = 159;
    }

    @Override
    public void drawScreen(final int mouseX, final int mouseY, final float partialTicks) {
        super.drawScreen(mouseX, mouseY, partialTicks);

        if (func_146978_c(8, 23, fontRendererObj.getStringWidth(StatCollector.translateToLocal(Constants.GUI_SCANNER_MODULES)), fontRendererObj.FONT_HEIGHT, mouseX, mouseY)) {
            drawCreativeTabHoveringText(StatCollector.translateToLocal(Constants.GUI_SCANNER_MODULES_TOOLTIP), mouseX, mouseY);
        }
        if (func_146978_c(8, 49, fontRendererObj.getStringWidth(StatCollector.translateToLocal(Constants.GUI_SCANNER_MODULES_INACTIVE)), fontRendererObj.FONT_HEIGHT, mouseX, mouseY)) {
            drawCreativeTabHoveringText(StatCollector.translateToLocal(Constants.GUI_SCANNER_MODULES_INACTIVE_TOOLTIP), mouseX, mouseY);
        }
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(final float partialTicks, final int mouseX, final int mouseY) {
        GL11.glColor4f(1, 1, 1, 1);
        mc.getTextureManager().bindTexture(BACKGROUND);
        final int x = (width - xSize) / 2;
        final int y = (height - ySize) / 2;
        drawTexturedModalRect(x, y, 0, 0, xSize, ySize);
    }

    @Override
    protected void drawGuiContainerForegroundLayer(final int mouseX, final int mouseY) {
        fontRendererObj.drawString(StatCollector.translateToLocal(Constants.GUI_SCANNER_TITLE), 8, 6, 0x404040);
        fontRendererObj.drawString(StatCollector.translateToLocal(Constants.GUI_SCANNER_MODULES), 8, 23, 0x404040);
        fontRendererObj.drawString(StatCollector.translateToLocal(Constants.GUI_SCANNER_MODULES_INACTIVE), 8, 49, 0x404040);
        fontRendererObj.drawString(StatCollector.translateToLocal("container.inventory"), 8, 65, 0x404040);
    }

    @Override
    protected void handleMouseClick(final Slot slot, final int slotId, final int mouseButton, final int clickType) {
        // Prevent the player from moving the scanner out of the slot it is
        // currently held in while the GUI is open, which would leave the GUI
        // pointing at an item that is no longer held.
        final int currentItem = mc.thePlayer.inventory.currentItem;
        if (slot != null && slot.inventory == mc.thePlayer.inventory) {
            if (slot.getSlotIndex() == currentItem) {
                return;
            }
            if (clickType == 2 && mouseButton == currentItem) {
                // Shift-click swap with hotbar slot.
                return;
            }
        }

        super.handleMouseClick(slot, slotId, mouseButton, clickType);
    }
}
