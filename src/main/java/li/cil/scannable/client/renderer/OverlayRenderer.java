package li.cil.scannable.client.renderer;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import li.cil.scannable.client.ScanManager;
import li.cil.scannable.common.config.Constants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.util.MathHelper;
import net.minecraft.util.StatCollector;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import org.lwjgl.opengl.GL11;

/**
 * Draws the scan progress indicator while a scan is being computed.
 */
@SideOnly(Side.CLIENT)
public enum OverlayRenderer {
    INSTANCE;

    private static final Minecraft MC = Minecraft.getMinecraft();
    private static final net.minecraft.util.ResourceLocation PROGRESS =
        new net.minecraft.util.ResourceLocation(li.cil.scannable.api.API.MOD_ID, "textures/gui/overlay/scanner_progress.png");

    public void onRenderOverlay(final RenderGameOverlayEvent.Post event) {
        if (event.type != RenderGameOverlayEvent.ElementType.ALL) {
            return;
        }
        if (!ScanManager.INSTANCE.isScanning()) {
            return;
        }

        final ScaledResolution resolution = event.resolution;
        final int width = resolution.getScaledWidth();
        final int height = resolution.getScaledHeight();
        final int centerX = width / 2;
        final int centerY = height / 2;

        final int progress = ScanManager.INSTANCE.getProgress();

        GL11.glPushMatrix();
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glColor4f(0.66f, 0.8f, 0.93f, 0.66f);
        MC.getTextureManager().bindTexture(PROGRESS);
        drawPie(centerX, centerY, 32, progress / 100f);
        GL11.glColor4f(1, 1, 1, 1);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glDisable(GL11.GL_BLEND);

        final String text = StatCollector.translateToLocalFormatted(Constants.GUI_SCANNER_PROGRESS, progress);
        MC.fontRenderer.drawStringWithShadow(text, centerX + 40, centerY - MC.fontRenderer.FONT_HEIGHT / 2, 0xCCAACCEE);

        GL11.glPopMatrix();
    }

    /**
     * Draws the progress texture as a pie chart, filling clockwise from the top.
     */
    private static void drawPie(final int centerX, final int centerY, final int radius, final float progress) {
        final float clamped = MathHelper.clamp_float(progress, 0, 1);
        if (clamped <= 0) {
            return;
        }

        final int segments = Math.max(1, MathHelper.ceiling_float_int(64 * clamped));
        final float step = (float) (Math.PI * 2) / 64f;

        final net.minecraft.client.renderer.Tessellator tessellator = net.minecraft.client.renderer.Tessellator.instance;
        tessellator.startDrawing(GL11.GL_TRIANGLES);
        for (int i = 0; i < segments; i++) {
            final float angle0 = -((float) Math.PI / 2f) + i * step;
            final float angle1 = angle0 + step;

            final float u0 = 0.5f + 0.5f * MathHelper.cos(angle0);
            final float v0 = 0.5f + 0.5f * MathHelper.sin(angle0);
            final float u1 = 0.5f + 0.5f * MathHelper.cos(angle1);
            final float v1 = 0.5f + 0.5f * MathHelper.sin(angle1);

            tessellator.addVertexWithUV(centerX, centerY, 0, 0.5, 0.5);
            tessellator.addVertexWithUV(centerX + radius * MathHelper.cos(angle0), centerY + radius * MathHelper.sin(angle0), 0, u0, v0);
            tessellator.addVertexWithUV(centerX + radius * MathHelper.cos(angle1), centerY + radius * MathHelper.sin(angle1), 0, u1, v1);
        }
        tessellator.draw();
    }
}
