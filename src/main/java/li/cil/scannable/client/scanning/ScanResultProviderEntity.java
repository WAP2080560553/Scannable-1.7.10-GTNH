package li.cil.scannable.client.scanning;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import li.cil.scannable.api.Icons;
import li.cil.scannable.api.scanning.ScanResult;
import li.cil.scannable.common.config.Constants;
import li.cil.scannable.common.config.Settings;
import li.cil.scannable.common.item.ItemScannerModuleAnimal;
import li.cil.scannable.common.item.ItemScannerModuleEntity;
import li.cil.scannable.common.item.ItemScannerModuleMonster;
import net.minecraft.command.IEntitySelector;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.monster.EntityGolem;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityBat;
import net.minecraft.entity.passive.EntitySquid;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import org.lwjgl.opengl.GL11;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Scan result provider for living entities, i.e. the animal, monster and
 * configurable entity modules.
 * <p>
 * The scan area is walked chunk by chunk over multiple ticks to avoid stalling
 * the client thread; each tick a fixed number of chunks is inspected.
 */
@SideOnly(Side.CLIENT)
public final class ScanResultProviderEntity extends AbstractScanResultProvider {
    public static final ScanResultProviderEntity INSTANCE = new ScanResultProviderEntity();

    // --------------------------------------------------------------------- //

    private boolean scanAnimal;
    private boolean scanMonster;

    @Nullable
    private String scanEntity;

    private int minX, maxX, minZ, maxZ;
    private int chunksPerTick;
    private int x, z;

    private final List<EntityLiving> entities = new ArrayList<>();

    // Entities are registered in every chunk their bounding box overlaps, so an
    // entity standing on a chunk border would be found twice. Track what has
    // already been reported to avoid duplicate labels.
    private final Set<Integer> reportedEntityIds = new HashSet<>();

    // --------------------------------------------------------------------- //

    private ScanResultProviderEntity() {
    }

    // --------------------------------------------------------------------- //
    // ScanResultProvider

    @Override
    public int getEnergyCost(final EntityPlayer player, final ItemStack module) {
        if (module != null) {
            if (module.getItem() instanceof ItemScannerModuleAnimal) {
                return Settings.getEnergyCostModuleAnimal();
            }
            if (module.getItem() instanceof ItemScannerModuleMonster) {
                return Settings.getEnergyCostModuleMonster();
            }
            if (module.getItem() instanceof ItemScannerModuleEntity) {
                return Settings.getEnergyCostModuleEntity();
            }
        }

        throw new IllegalArgumentException(String.format("Module not supported by this provider: %s", module));
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void initialize(final EntityPlayer player, final Collection<ItemStack> modules, final Vec3 center, final float radius, final int scanTicks) {
        super.initialize(player, modules, center, radius, scanTicks);

        scanAnimal = false;
        scanMonster = false;
        scanEntity = null;
        if (modules != null) {
            for (final ItemStack module : modules) {
                if (module == null || module.getItem() == null) {
                    continue;
                }
                if (module.getItem() instanceof ItemScannerModuleAnimal) {
                    scanAnimal = true;
                } else if (module.getItem() instanceof ItemScannerModuleMonster) {
                    scanMonster = true;
                } else if (module.getItem() instanceof ItemScannerModuleEntity) {
                    scanEntity = ItemScannerModuleEntity.getConfiguredEntity(module);
                }
            }
        }

        minX = MathHelper.floor_double(center.xCoord - radius) >> 4;
        maxX = MathHelper.floor_double(center.xCoord + radius) >> 4;
        minZ = MathHelper.floor_double(center.zCoord - radius) >> 4;
        maxZ = MathHelper.floor_double(center.zCoord + radius) >> 4;
        x = minX - 1; // -1 because moveNext() is called before the first chunk.
        z = minZ;

        final int count = (maxX - minX + 1) * (maxZ - minZ + 1);
        chunksPerTick = scanTicks > 0 ? MathHelper.ceiling_double_int(count / (double) scanTicks) : count;
    }

    @SideOnly(Side.CLIENT)
    @Override
    @SuppressWarnings("unchecked")
    public void computeScanResults(final Consumer<ScanResult> callback) {
        if (player == null || chunksPerTick <= 0) {
            return;
        }

        final World world = player.worldObj;
        for (int i = 0; i < chunksPerTick; i++) {
            if (!moveNext()) {
                return;
            }

            world.getChunkFromChunkCoords(x, z).getEntitiesOfTypeWithinAAAB(EntityLiving.class, getChunkBounds(x, z), entities, (IEntitySelector) null);
            for (final EntityLiving entity : entities) {
                if (entity == null || entity.isDead) {
                    continue;
                }
                // EntityPlayer is not an EntityLiving in 1.7.10, so compare ids.
                if (entity.getEntityId() == player.getEntityId()) {
                    continue;
                }
                if (center.distanceTo(getEntityCenter(entity)) > radius) {
                    continue;
                }
                if (!isMatch(entity)) {
                    continue;
                }
                if (!reportedEntityIds.add(Integer.valueOf(entity.getEntityId()))) {
                    continue;
                }

                callback.accept(new ScanResultEntity(entity));
            }
            entities.clear();
        }
    }

    @SideOnly(Side.CLIENT)
    @Override
    public boolean isValid(final ScanResult result) {
        if (!(result instanceof ScanResultEntity)) {
            return false;
        }
        final Entity entity = ((ScanResultEntity) result).entity;
        return entity != null && !entity.isDead;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void render(final Entity entity, final List<ScanResult> results, final float partialTicks) {
        if (entity == null || results == null || results.isEmpty()) {
            return;
        }

        final Vec3 viewerEyes = getViewerEyes(entity, partialTicks);
        final Vec3 viewerLook = getViewerLook(entity).normalize();
        final boolean showDistance = entity.isSneaking();

        // Order results by their deviation from the look vector, so that the
        // labels we are looking at are drawn last, i.e. on top of the others.
        final List<ScanResult> sorted = new ArrayList<>(results);
        Collections.sort(sorted, new Comparator<ScanResult>() {
            @Override
            public int compare(final ScanResult first, final ScanResult second) {
                return Double.compare(getCentering(second, viewerEyes, viewerLook), getCentering(first, viewerEyes, viewerLook));
            }
        });

        GL11.glPushMatrix();
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glDepthMask(false);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);

        for (final ScanResult result : sorted) {
            if (!(result instanceof ScanResultEntity)) {
                continue;
            }

            final ScanResultEntity resultEntity = (ScanResultEntity) result;
            final Entity scanned = resultEntity.entity;
            if (scanned == null) {
                continue;
            }

            final Vec3 resultPosition = result.getPosition();
            final String label = scanned.getCommandSenderName();
            final ResourceLocation icon = isMonster(scanned) ? Icons.WARNING : Icons.INFO;
            final float displayDistance = showDistance ? (float) viewerEyes.distanceTo(resultPosition) : 0f;

            renderIconLabel(viewerEyes, viewerLook, resultPosition, icon, label, displayDistance);
        }

        GL11.glDepthMask(true);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glPopMatrix();
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void reset() {
        super.reset();

        scanAnimal = false;
        scanMonster = false;
        scanEntity = null;
        minX = maxX = minZ = maxZ = 0;
        chunksPerTick = 0;
        x = z = 0;
        entities.clear();
        reportedEntityIds.clear();
    }

    // --------------------------------------------------------------------- //

    /**
     * Advances the chunk cursor. Returns {@code false} once all chunks have
     * been processed.
     */
    private boolean moveNext() {
        x++;
        if (x > maxX) {
            x = minX;
            z++;
            if (z > maxZ) {
                chunksPerTick = 0;
                return false;
            }
        }
        return true;
    }

    /**
     * The bounds used to look up entities in the specified chunk: the chunk
     * column expanded by the maximum entity radius, because entities are
     * registered in every chunk their bounding box overlaps, not only in the
     * chunk containing their center.
     */
    private static AxisAlignedBB getChunkBounds(final int chunkX, final int chunkZ) {
        final double expand = World.MAX_ENTITY_RADIUS;
        return AxisAlignedBB.getBoundingBox(
            chunkX * Constants.CHUNK_SIZE - expand,
            -expand,
            chunkZ * Constants.CHUNK_SIZE - expand,
            (chunkX + 1) * Constants.CHUNK_SIZE + expand,
            256.0 + expand,
            (chunkZ + 1) * Constants.CHUNK_SIZE + expand);
    }

    /**
     * Whether the specified entity should be reported by this scan, based on
     * the modules active for the current scan.
     */
    private boolean isMatch(final Entity entity) {
        if (scanEntity != null && scanEntity.equals(EntityList.getEntityString(entity))) {
            return true;
        }
        if (scanAnimal && isAnimal(entity)) {
            return true;
        }
        if (scanMonster && isMonster(entity)) {
            return true;
        }
        return false;
    }

    private static Vec3 getEntityCenter(final Entity entity) {
        return Vec3.createVectorHelper(entity.posX, entity.posY + entity.height * 0.5, entity.posZ);
    }

    /**
     * How centered a result is in the viewer's field of view, i.e. the dot
     * product of the normalized direction to it and the look vector. Returns
     * {@code -1} for degenerate positions, pushing those to the back.
     */
    private static double getCentering(final ScanResult result, final Vec3 viewerEyes, final Vec3 viewerLook) {
        final Vec3 position = result.getPosition();
        if (position == null) {
            return -1;
        }
        final Vec3 toResult = position.subtract(viewerEyes);
        if (toResult.lengthVector() < 1.0E-4) {
            return -1;
        }
        return viewerLook.dotProduct(toResult.normalize());
    }

    private static boolean isAnimal(final Entity entity) {
        if (entity instanceof EntityAnimal) {
            return true;
        }
        if (entity instanceof EntityBat) {
            return true;
        }
        if (entity instanceof EntitySquid) {
            return true;
        }
        return false;
    }

    private static boolean isMonster(final Entity entity) {
        // IMob covers EntityMob, EntitySlime, EntityGhast and EntityDragon in
        // 1.7.10. Golems are neutral and do not implement it, but they are
        // considered monsters by the original mod.
        return entity instanceof IMob || entity instanceof EntityGolem;
    }

    // --------------------------------------------------------------------- //

    private static final class ScanResultEntity implements ScanResult {
        // Strong reference: the entity only has to stay reachable for the
        // duration of the scan, and results are dropped on reset().
        private final Entity entity;

        ScanResultEntity(final Entity entity) {
            this.entity = entity;
        }

        // --------------------------------------------------------------------- //
        // ScanResult

        @Override
        public Vec3 getPosition() {
            return getEntityCenter(entity);
        }

        @Override
        public AxisAlignedBB getRenderBounds() {
            return entity.boundingBox;
        }
    }
}
