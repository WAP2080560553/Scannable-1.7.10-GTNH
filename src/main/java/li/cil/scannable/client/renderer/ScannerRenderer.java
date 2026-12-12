package li.cil.scannable.client.renderer;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import li.cil.scannable.common.config.Constants;
import li.cil.scannable.common.config.Settings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.entity.Entity;
import net.minecraft.util.Vec3;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import org.lwjgl.opengl.GL11;

/**
 * Renders the expanding scan wave.
 * <p>
 * The 1.10 version sampled the scene's depth texture in a GLSL shader. In 1.7.10
 * the main framebuffer attaches its depth buffer as a <em>renderbuffer</em>,
 * which cannot be sampled from a shader, so the wave is instead rendered as an
 * actual translucent sphere shell in world space. This looks very similar and
 * works with every render path, including OptiFine.
 */
@SideOnly(Side.CLIENT)
public enum ScannerRenderer {
    INSTANCE;

    private static final Minecraft MC = Minecraft.getMinecraft();

    private static final int LATITUDE_STEPS = 18;
    private static final int LONGITUDE_STEPS = 48;

    private Vec3 center;
    private float startRadius;
    private long startTime;
    private int duration;
    private float maxRadius;

    // --------------------------------------------------------------------- //

    /**
     * Starts a new wave at the specified center.
     *
     * @param center the center of the scan.
     * @param radius the radius of the scan.
     */
    public void ping(final Vec3 center, final float radius) {
        if (!Settings.injectDepthTexture()) {
            return;
        }
        this.center = center;
        this.startRadius = Constants.SCAN_INITIAL_RADIUS;
        this.maxRadius = radius;
        this.startTime = System.currentTimeMillis();
        this.duration = li.cil.scannable.client.ScanManager.INSTANCE.computeScanGrowthDuration();
    }

    public void init() {
        // Nothing to initialize: the wave is plain geometry.
    }

    public void dispose() {
    }

    // --------------------------------------------------------------------- //

    public void onWorldRender(final RenderWorldLastEvent event) {
        if (center == null) {
            return;
        }

        final long elapsed = System.currentTimeMillis() - startTime;
        if (elapsed > duration) {
            center = null;
            return;
        }

        final Entity view = MC.renderViewEntity;
        if (view == null) {
            return;
        }

        final double camX = view.prevPosX + (view.posX - view.prevPosX) * event.partialTicks;
        final double camY = view.prevPosY + (view.posY - view.prevPosY) * event.partialTicks + view.getEyeHeight();
        final double camZ = view.prevPosZ + (view.posZ - view.prevPosZ) * event.partialTicks;

        final float radius = computeRadius(elapsed);
        final float fade = 1f - Math.min(1f, (float) elapsed / (float) duration);

        GL11.glPushMatrix();
        GL11.glTranslated(-camX, -camY, -camZ);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        GL11.glDepthMask(false);
        GL11.glShadeModel(GL11.GL_SMOOTH);

        renderShell(radius, fade);

        GL11.glShadeModel(GL11.GL_FLAT);
        GL11.glDepthMask(true);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glEnable(GL11.GL_ALPHA_TEST);
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_LIGHTING);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glColor4f(1, 1, 1, 1);
        GL11.glPopMatrix();
    }

    /**
     * Draws a sphere shell of the specified radius with an additive glow.
     */
    private void renderShell(final float radius, final float fade) {
        if (radius <= 0) {
            return;
        }

        final Tessellator tessellator = Tessellator.instance;
        tessellator.startDrawingQuads();

        for (int lat = 0; lat < LATITUDE_STEPS; lat++) {
            final double phi0 = Math.PI * lat / LATITUDE_STEPS;
            final double phi1 = Math.PI * (lat + 1) / LATITUDE_STEPS;

            // Vertical color gradient: bright at the equator, dim at the poles.
            final float v0 = (float) Math.sin(phi0);
            final float v1 = (float) Math.sin(phi1);

            for (int lon = 0; lon < LONGITUDE_STEPS; lon++) {
                final double theta0 = 2 * Math.PI * lon / LONGITUDE_STEPS;
                final double theta1 = 2 * Math.PI * (lon + 1) / LONGITUDE_STEPS;

                final double x00 = radius * Math.sin(phi0) * Math.cos(theta0);
                final double y00 = radius * Math.cos(phi0);
                final double z00 = radius * Math.sin(phi0) * Math.sin(theta0);

                final double x01 = radius * Math.sin(phi0) * Math.cos(theta1);
                final double y01 = radius * Math.cos(phi0);
                final double z01 = radius * Math.sin(phi0) * Math.sin(theta1);

                final double x10 = radius * Math.sin(phi1) * Math.cos(theta0);
                final double y10 = radius * Math.cos(phi1);
                final double z10 = radius * Math.sin(phi1) * Math.sin(theta0);

                final double x11 = radius * Math.sin(phi1) * Math.cos(theta1);
                final double y11 = radius * Math.cos(phi1);
                final double z11 = radius * Math.sin(phi1) * Math.sin(theta1);

                setColor(v0, fade);
                tessellator.setNormal(0, 1, 0);
                tessellator.addVertex(center.xCoord + x00, center.yCoord + y00, center.zCoord + z00);
                tessellator.addVertex(center.xCoord + x01, center.yCoord + y01, center.zCoord + z01);
                setColor(v1, fade);
                tessellator.addVertex(center.xCoord + x11, center.yCoord + y11, center.zCoord + z11);
                tessellator.addVertex(center.xCoord + x10, center.yCoord + y10, center.zCoord + z10);
            }
        }

        tessellator.draw();
    }

    private static void setColor(final float intensity, final float fade) {
        final float r = 0.1f + 0.5f * intensity;
        final float g = 0.4f + 0.6f * intensity;
        final float b = 0.9f + 0.1f * intensity;
        final float a = (0.05f + 0.25f * intensity) * fade;
        GL11.glColor4f(r, g, b, a);
    }

    // --------------------------------------------------------------------- //

    private float computeRadius(final long elapsed) {
        final double t = Math.min(elapsed, duration);
        final double r1 = maxRadius;
        final double t1 = duration;
        final double b = Constants.SCAN_TIME_OFFSET;
        final double n = 1.0 / ((t1 + b) * (t1 + b) - b * b);
        final double a = -r1 * b * b * n;
        final double c = r1 * n;
        return (float) (startRadius + a + (t + b) * (t + b) * c);
    }
}
