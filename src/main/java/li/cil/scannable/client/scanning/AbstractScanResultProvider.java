package li.cil.scannable.client.scanning;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import li.cil.scannable.api.scanning.ScanResult;
import li.cil.scannable.api.scanning.ScanResultProvider;
import li.cil.scannable.common.config.Settings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;
import org.lwjgl.opengl.GL11;

import javax.annotation.Nullable;
import java.util.Collection;
import java.util.List;
import java.util.function.Consumer;

/**
 * Base class for scan result providers, containing the shared rendering logic.
 */
@SideOnly(Side.CLIENT)
public abstract class AbstractScanResultProvider implements ScanResultProvider {
    protected static final Minecraft MC = Minecraft.getMinecraft();

    protected EntityPlayer player;
    protected Vec3 center = Vec3.createVectorHelper(0, 0, 0);
    protected float radius;

    // --------------------------------------------------------------------- //

    @Override
    public int getEnergyCost(final EntityPlayer player, final ItemStack module) {
        return 50;
    }

    @Override
    public void initialize(final EntityPlayer player, final Collection<ItemStack> modules, final Vec3 center, final float radius, final int scanTicks) {
        this.player = player;
        this.center = center;
        this.radius = radius;
    }

    @Override
    public boolean isValid(final ScanResult result) {
        return true;
    }

    @Override
    public void reset() {
        player = null;
        center = Vec3.createVectorHelper(0, 0, 0);
        radius = 0;
    }

    // --------------------------------------------------------------------- //
    // Rendering helpers

    protected static void renderQuad(final float width, final float height) {
        final Tessellator tesselator = Tessellator.instance;
        tesselator.startDrawingQuads();
        tesselator.addVertexWithUV(0, 0, 0, 0, 1);
        tesselator.addVertexWithUV(width, 0, 0, 1, 1);
        tesselator.addVertexWithUV(width, height, 0, 1, 0);
        tesselator.addVertexWithUV(0, height, 0, 0, 0);
        tesselator.draw();
    }

    protected static void renderIconLabel(
        final Vec3 viewerEyes,
        final Vec3 viewerLook,
        final Vec3 resultPosition,
        final ResourceLocation icon,
        @Nullable final String label,
        final float displayDistance) {

        final Vec3 toResult = resultPosition.subtract(viewerEyes);
        final double distance = toResult.lengthVector();
        if (distance < 0.1) {
            return;
        }

        final Vec3 lookDir = toResult.normalize();
        final double lookDirDot = viewerLook.dotProduct(lookDir);

        final double sq2 = lookDirDot * lookDirDot;
        final float focusScale = MathHelper.clamp_float((float) (sq2 * sq2 + 0.005f), 0.5f, 1f);
        final float scale = (float) distance * focusScale * 0.005f;

        GL11.glPushMatrix();
        GL11.glTranslated(toResult.xCoord, toResult.yCoord, toResult.zCoord);
        GL11.glRotated(-MC.renderViewEntity.rotationYaw, 0, 1, 0);
        GL11.glRotated(MC.renderViewEntity.rotationPitch, 1, 0, 0);
        GL11.glScalef(-scale, -scale, scale);

        if (lookDirDot > 0.999f) {
            if (label != null && !label.isEmpty()) {
                final int textWidth = MC.fontRenderer.getStringWidth(label);
                final float boxWidth = textWidth + 16;

                GL11.glDisable(GL11.GL_TEXTURE_2D);
                GL11.glEnable(GL11.GL_BLEND);
                GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
                GL11.glColor4f(0, 0, 0, 0.6f);
                final Tessellator tesselator = Tessellator.instance;
                tesselator.startDrawingQuads();
                tesselator.addVertex(0, 2, 0);
                tesselator.addVertex(boxWidth, 2, 0);
                tesselator.addVertex(boxWidth, -11, 0);
                tesselator.addVertex(0, -11, 0);
                tesselator.draw();
                GL11.glColor4f(1, 1, 1, 1);
                GL11.glEnable(GL11.GL_TEXTURE_2D);

                MC.fontRenderer.drawString(label, 12, -4, 0xFFFFFFFF);
            }
        }

        if (displayDistance > 0) {
            final String distanceLabel = MathHelper.ceiling_double_int(displayDistance) + "m";
            GL11.glTranslated(0, -10, 0);
            GL11.glScalef(0.6f, 0.6f, 0.6f);
            final int textWidth = MC.fontRenderer.getStringWidth(distanceLabel);
            final float boxWidth = textWidth + 8;

            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glColor4f(0, 0, 0, 0.6f);
            final Tessellator tesselator = Tessellator.instance;
            tesselator.startDrawingQuads();
            tesselator.addVertex(0, 2, 0);
            tesselator.addVertex(boxWidth, 2, 0);
            tesselator.addVertex(boxWidth, -11, 0);
            tesselator.addVertex(0, -11, 0);
            tesselator.draw();
            GL11.glColor4f(1, 1, 1, 1);
            GL11.glEnable(GL11.GL_TEXTURE_2D);

            MC.fontRenderer.drawString(distanceLabel, 4, -4, 0xFFAAAAAA);
        }

        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glColor4f(1, 1, 1, 1);
        MC.getTextureManager().bindTexture(icon);
        renderQuad(16, 16);

        GL11.glPopMatrix();
    }

    protected static void drawTexturedQuad(final float width, final float height, final Tessellator buffer) {
        buffer.addVertexWithUV(0, 0, 0, 0, 1);
        buffer.addVertexWithUV(width, 0, 0, 1, 1);
        buffer.addVertexWithUV(width, height, 0, 1, 0);
        buffer.addVertexWithUV(0, height, 0, 0, 0);
    }

    protected static void drawCube(final double minX, final double minY, final double minZ, final double maxX, final double maxY, final double maxZ, final Tessellator buffer) {
        drawPlaneNegX(minX, minY, minZ, maxY, maxZ, buffer);
        drawPlanePosX(maxX, minY, minZ, maxY, maxZ, buffer);
        drawPlaneNegY(minY, minX, minZ, maxX, maxZ, buffer);
        drawPlanePosY(maxY, minX, minZ, maxX, maxZ, buffer);
        drawPlaneNegZ(minZ, minX, minY, maxX, maxY, buffer);
        drawPlanePosZ(maxZ, minX, minY, maxX, maxY, buffer);
    }

    protected static void drawCube(final double minX, final double minY, final double minZ, final double maxX, final double maxY, final double maxZ,
                                   final float r, final float g, final float b, final float a, final Tessellator buffer) {
        drawPlaneNegX(minX, minY, minZ, maxY, maxZ, r * 0.9f, g * 0.9f, b * 0.9f, a, buffer);
        drawPlanePosX(maxX, minY, minZ, maxY, maxZ, r * 0.9f, g * 0.9f, b * 0.9f, a, buffer);
        drawPlaneNegY(minY, minX, minZ, maxX, maxZ, r * 0.8f, g * 0.8f, b * 0.8f, a, buffer);
        drawPlanePosY(maxY, minX, minZ, maxX, maxZ, r * 1.1f, g * 1.1f, b * 1.1f, a, buffer);
        drawPlaneNegZ(minZ, minX, minY, maxX, maxY, r, g, b, a, buffer);
        drawPlanePosZ(maxZ, minX, minY, maxX, maxY, r, g, b, a, buffer);
    }

    protected static void drawPlaneNegX(final double x, final double minY, final double minZ, final double maxY, final double maxZ, final Tessellator buffer) {
        buffer.addVertex(x, minY, minZ);
        buffer.addVertex(x, minY, maxZ);
        buffer.addVertex(x, maxY, maxZ);
        buffer.addVertex(x, maxY, minZ);
    }

    protected static void drawPlaneNegX(final double x, final double minY, final double minZ, final double maxY, final double maxZ,
                                        final float r, final float g, final float b, final float a, final Tessellator buffer) {
        buffer.setColorRGBA_F(r, g, b, a);
        drawPlaneNegX(x, minY, minZ, maxY, maxZ, buffer);
    }

    protected static void drawPlanePosX(final double x, final double minY, final double minZ, final double maxY, final double maxZ, final Tessellator buffer) {
        buffer.addVertex(x, minY, maxZ);
        buffer.addVertex(x, minY, minZ);
        buffer.addVertex(x, maxY, minZ);
        buffer.addVertex(x, maxY, maxZ);
    }

    protected static void drawPlanePosX(final double x, final double minY, final double minZ, final double maxY, final double maxZ,
                                        final float r, final float g, final float b, final float a, final Tessellator buffer) {
        buffer.setColorRGBA_F(r, g, b, a);
        drawPlanePosX(x, minY, minZ, maxY, maxZ, buffer);
    }

    protected static void drawPlaneNegY(final double y, final double minX, final double minZ, final double maxX, final double maxZ, final Tessellator buffer) {
        buffer.addVertex(minX, y, maxZ);
        buffer.addVertex(maxX, y, maxZ);
        buffer.addVertex(maxX, y, minZ);
        buffer.addVertex(minX, y, minZ);
    }

    protected static void drawPlaneNegY(final double y, final double minX, final double minZ, final double maxX, final double maxZ,
                                        final float r, final float g, final float b, final float a, final Tessellator buffer) {
        buffer.setColorRGBA_F(r, g, b, a);
        drawPlaneNegY(y, minX, minZ, maxX, maxZ, buffer);
    }

    protected static void drawPlanePosY(final double y, final double minX, final double minZ, final double maxX, final double maxZ, final Tessellator buffer) {
        buffer.addVertex(minX, y, minZ);
        buffer.addVertex(maxX, y, minZ);
        buffer.addVertex(maxX, y, maxZ);
        buffer.addVertex(minX, y, maxZ);
    }

    protected static void drawPlanePosY(final double y, final double minX, final double minZ, final double maxX, final double maxZ,
                                        final float r, final float g, final float b, final float a, final Tessellator buffer) {
        buffer.setColorRGBA_F(r, g, b, a);
        drawPlanePosY(y, minX, minZ, maxX, maxZ, buffer);
    }

    protected static void drawPlaneNegZ(final double z, final double minX, final double minY, final double maxX, final double maxY, final Tessellator buffer) {
        buffer.addVertex(minX, minY, z);
        buffer.addVertex(minX, maxY, z);
        buffer.addVertex(maxX, maxY, z);
        buffer.addVertex(maxX, minY, z);
    }

    protected static void drawPlaneNegZ(final double z, final double minX, final double minY, final double maxX, final double maxY,
                                        final float r, final float g, final float b, final float a, final Tessellator buffer) {
        buffer.setColorRGBA_F(r, g, b, a);
        drawPlaneNegZ(z, minX, minY, maxX, maxY, buffer);
    }

    protected static void drawPlanePosZ(final double z, final double minX, final double minY, final double maxX, final double maxY, final Tessellator buffer) {
        buffer.addVertex(maxX, minY, z);
        buffer.addVertex(maxX, maxY, z);
        buffer.addVertex(minX, maxY, z);
        buffer.addVertex(minX, minY, z);
    }

    protected static void drawPlanePosZ(final double z, final double minX, final double minY, final double maxX, final double maxY,
                                        final float r, final float g, final float b, final float a, final Tessellator buffer) {
        buffer.setColorRGBA_F(r, g, b, a);
        drawPlanePosZ(z, minX, minY, maxX, maxY, buffer);
    }

    // --------------------------------------------------------------------- //

    protected static void bindTexture(final ResourceLocation texture) {
        final TextureManager manager = MC.getTextureManager();
        manager.bindTexture(texture);
    }

    protected static Vec3 getViewerEyes(final net.minecraft.entity.Entity entity, final float partialTicks) {
        final double x = entity.prevPosX + (entity.posX - entity.prevPosX) * partialTicks;
        final double y = entity.prevPosY + (entity.posY - entity.prevPosY) * partialTicks + entity.getEyeHeight();
        final double z = entity.prevPosZ + (entity.posZ - entity.prevPosZ) * partialTicks;
        return Vec3.createVectorHelper(x, y, z);
    }

    protected static Vec3 getViewerLook(final net.minecraft.entity.Entity entity) {
        return entity.getLookVec();
    }
}
