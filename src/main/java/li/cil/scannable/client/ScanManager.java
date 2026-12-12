package li.cil.scannable.client;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import li.cil.scannable.api.ScanResultProviderRegistry;
import li.cil.scannable.api.scanning.ScanResult;
import li.cil.scannable.api.scanning.ScanResultProvider;
import li.cil.scannable.client.renderer.ScannerRenderer;
import li.cil.scannable.common.Scannable;
import li.cil.scannable.common.config.Constants;
import li.cil.scannable.common.config.Settings;
import li.cil.scannable.common.init.Items;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustrum;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Drives scans on the client: starts them, collects results over the compute
 * duration, releases them while the wave expands, and renders them.
 */
@SideOnly(Side.CLIENT)
public enum ScanManager {
    INSTANCE;

    private static final Minecraft MC = Minecraft.getMinecraft();

    /** Providers taking part in the current scan, kept for the scan's whole lifetime. */
    private final List<ScanResultProvider> providers = new ArrayList<>();
    /** Which provider produced which result, so isValid() is only asked of the right one. */
    private final Map<ScanResult, ScanResultProvider> resultOwners = new HashMap<>();

    private final List<ScanResult> pendingResults = new ArrayList<>();
    private final List<ScanResult> renderingResults = Collections.synchronizedList(new ArrayList<ScanResult>());
    private final List<ScanResult> renderingList = new ArrayList<>();

    private Vec3 lastScanCenter;
    private long currentStart;
    private float scanRadius;
    private int computeTicks;
    private boolean collecting;
    private int targetRadius;
    private int growthDuration;

    /** Frames rendered since the current scan finished; drives the one-shot diagnostics. */
    private int diagRenderFrames;

    // --------------------------------------------------------------------- //

    public void beginScan(final EntityPlayer player, final List<ItemStack> modules) {
        // Deliberately NOT cancelScan() here. Vanilla re-triggers
        // onItemRightClick on the tick after the use duration expires while the
        // button is still held, so a new scan starts immediately after the
        // previous one finished. Wiping the render state here threw away the
        // results the player had just earned, which is why the highlights only
        // ever flickered for a single frame.
        //
        // Only the computation state is reset; anything already on screen is
        // left to fade out on its own schedule.
        resetComputation();

        // The provider list is rebuilt from the modules in hand for this scan.
        // Leaving providers from an earlier loadout in place would keep them
        // scanning for modules the player has since removed.
        providers.clear();

        scanRadius = Settings.getBaseScanRadius();
        for (final ItemStack module : modules) {
            final ScanResultProvider provider = ScanResultProviderRegistry.getProvider(module);
            if (provider == null) {
                continue;
            }
            if (!providers.contains(provider)) {
                providers.add(provider);
            }
            if (Items.isRangeModule(module)) {
                scanRadius += MathHelper.ceiling_float_int(Settings.getBaseScanRadius() * 0.5f);
            }
        }

        if (providers.isEmpty()) {
            return;
        }

        final Vec3 center = Vec3.createVectorHelper(player.posX, player.posY + player.getEyeHeight(), player.posZ);
        targetRadius = computeTargetRadius();
        growthDuration = computeScanGrowthDuration();

        for (final ScanResultProvider provider : providers) {
            provider.initialize(player, modules, center, scanRadius, Constants.SCAN_COMPUTE_DURATION);
        }

        computeTicks = Constants.SCAN_COMPUTE_DURATION;
        collecting = true;
    }

    public void updateScan(final Entity entity, final boolean finish) {
        if (!collecting) {
            return;
        }

        if (finish) {
            for (int i = 0; i < computeTicks; i++) {
                computeResults();
            }
            collecting = false;
            computeTicks = 0;
            currentStart = System.currentTimeMillis();
            diagRenderFrames = 0;

            // The wave expands from where the player stood when the scan
            // finished, so that is the center everything is measured against.
            lastScanCenter = Vec3.createVectorHelper(entity.posX, entity.posY + entity.getEyeHeight(), entity.posZ);

            // The new scan supersedes the previous one. Replacing the render
            // list here rather than in beginScan keeps the old highlights
            // visible for the whole charge, then swaps them atomically for the
            // fresh set, and stops repeated scans from piling up results.
            // Drop only the superseded results and their ownership entries.
            // resultOwners must keep the entries for the results just computed,
            // because the render loop uses them to pick the right provider; the
            // new results are added to the lists below.
            for (final ScanResult stale : pendingResults) {
                resultOwners.remove(stale);
            }
            for (final ScanResult stale : renderingResults) {
                resultOwners.remove(stale);
            }
            pendingResults.clear();
            renderingResults.clear();
            pendingResults.addAll(resultsThisScan);
            resultsThisScan.clear();

            if (!pendingResults.isEmpty()) {
                // Farthest first, so the tail of the list is the closest result
                // and can be released as the wave grows.
                Collections.sort(pendingResults, distanceComparator(lastScanCenter));
            }

            // The number the whole render pipeline depends on: how many results
            // the providers actually handed back. Zero here means nothing can
            // ever be drawn, regardless of what the renderer does.
            Scannable.getLog().info(
                "Block scan queued: {} result(s) pending, targetRadius={}, growthDuration={}, scanRadius={}.",
                pendingResults.size(), targetRadius, growthDuration, scanRadius);

            ScannerRenderer.INSTANCE.ping(lastScanCenter, scanRadius);
        } else if (computeTicks > 0) {
            computeResults();
            computeTicks--;
        }
    }

    private final List<ScanResult> resultsThisScan = new ArrayList<>();

    private void computeResults() {
        for (final ScanResultProvider provider : providers) {
            final ScanResultProvider owner = provider;
            provider.computeScanResults(result -> {
                if (result != null) {
                    resultsThisScan.add(result);
                    resultOwners.put(result, owner);
                }
            });
        }
    }

    /**
     * Resets everything that belongs to computing a scan, without touching the
     * results that are already on screen or still waiting for the wave front.
     * <p>
     * Used when a new scan starts while an older one is still being shown: the
     * providers must not carry partial iteration state into the new volume, but
     * the visible highlights have to survive, otherwise the player sees nothing
     * whenever the scanner auto-repeats.
     */
    private void resetComputation() {
        for (final ScanResultProvider provider : providers) {
            provider.reset();
        }
        resultsThisScan.clear();
        computeTicks = 0;
        collecting = false;
    }

    public void cancelScan() {
        // A cancel that throws away results the player just earned is always a
        // bug, so record who did it. Without the caller the state after the
        // fact is indistinguishable from "the scan found nothing".
        if (!renderingResults.isEmpty() || !pendingResults.isEmpty()) {
            Scannable.getLog().warn(
                "Scan cancelled while holding {} rendered and {} pending result(s).",
                renderingResults.size(), pendingResults.size(),
                new Throwable("cancelScan caller"));
        }

        for (final ScanResultProvider provider : providers) {
            provider.reset();
        }
        providers.clear();
        resultsThisScan.clear();
        pendingResults.clear();
        renderingResults.clear();
        resultOwners.clear();
        computeTicks = 0;
        collecting = false;
        lastScanCenter = null;
    }

    /**
     * Aborts an in-progress charge without discarding results that are already
     * on screen.
     * <p>
     * Two separate vanilla behaviours make this necessary. Releasing the button
     * mid-charge must stop the charge, and the scanner auto-repeats while the
     * button is held, so by the time the release arrives a previous scan's
     * results are usually still being displayed. Wiping them here made the
     * highlights vanish the instant the player let go.
     */
    public void abortCharging() {
        if (collecting) {
            resetComputation();
        }
    }

    // --------------------------------------------------------------------- //

    public void onClientTick() {
        if (!collecting && pendingResults.isEmpty() && renderingResults.isEmpty()) {
            return;
        }
        if (collecting || lastScanCenter == null) {
            return;
        }

        final long elapsed = System.currentTimeMillis() - currentStart;

        if (elapsed > Constants.SCAN_STAY_DURATION) {
            final int half = MathHelper.ceiling_float_int(renderingResults.size() * 0.5f);
            synchronized (renderingResults) {
                for (int i = 0; i < half && !renderingResults.isEmpty(); i++) {
                    renderingResults.remove(renderingResults.size() - 1);
                }
                if (renderingResults.isEmpty() && pendingResults.isEmpty()) {
                    providers.clear();
                    resultOwners.clear();
                }
            }
            return;
        }

        advanceWave();
    }

    /**
     * Advances the expanding wave front, releasing every pending result it has
     * reached into the render list. Time based and idempotent, so calling it
     * from several hooks per frame is harmless and no single hook is critical.
     */
    private void advanceWave() {
        if (lastScanCenter == null) {
            return;
        }
        if (System.currentTimeMillis() - currentStart > Constants.SCAN_STAY_DURATION) {
            return;
        }
        final float radius = computeRadius(currentStart, growthDuration);
        releasePendingResults((double) radius * radius);
    }

    /**
     * Moves results the wave front has reached from the pending list into the
     * render list. Time based and idempotent, so it is safe to call from both
     * the tick hook and the render hook: if the client tick event is not being
     * dispatched for this mod, the render hook alone still lets the wave grow.
     */
    private void releasePendingResults(final double sqRadius) {
        while (!pendingResults.isEmpty()) {
            final ScanResult result = pendingResults.get(pendingResults.size() - 1);
            final Vec3 position = result.getPosition();
            if (position == null || position.squareDistanceTo(lastScanCenter) > sqRadius) {
                break;
            }
            pendingResults.remove(pendingResults.size() - 1);
            if (isResultValid(result)) {
                renderingResults.add(result);
            }
        }
    }

    private boolean isResultValid(final ScanResult result) {
        final ScanResultProvider owner = resultOwners.get(result);
        if (owner == null) {
            return true;
        }
        try {
            return owner.isValid(result);
        } catch (final ClassCastException e) {
            return true;
        }
    }

    // --------------------------------------------------------------------- //

    public void onRenderLast(final RenderWorldLastEvent event) {
        // Drive the wave from the render hook as well as the tick hook. The two
        // are called at different rates and one of them may not be dispatched at
        // all depending on the rendering pipeline; both feed the same
        // time-based advance, which is idempotent.
        advanceWave();

        // One-shot report per scan of what actually reached a provider, so a
        // future regression is distinguishable from "the scan found nothing".
        final boolean diagFrame = ++diagRenderFrames == 20;

        if (renderingResults.isEmpty() || providers.isEmpty()) {
            return;
        }

        final Entity entity = MC.renderViewEntity;
        if (entity == null) {
            return;
        }

        final Frustrum frustum = new Frustrum();
        frustum.setPosition(entity.posX, entity.posY, entity.posZ);

        int renderedThisFrame = 0;
        int culledThisFrame = 0;
        GL11.glPushMatrix();
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDepthMask(false);

        for (final ScanResultProvider provider : new ArrayList<>(providers)) {
            renderingList.clear();
            synchronized (renderingResults) {
                for (final ScanResult result : renderingResults) {
                    if (resultOwners.get(result) != provider) {
                        continue;
                    }
                    final AxisAlignedBB bounds = result.getRenderBounds();
                    if (bounds == null || frustum.isBoundingBoxInFrustum(bounds)) {
                        renderingList.add(result);
                    } else {
                        culledThisFrame++;
                    }
                }
            }
            if (!renderingList.isEmpty()) {
                renderedThisFrame += renderingList.size();
                provider.render(entity, renderingList, event.partialTicks);
            }
        }

        // Report once, a few frames in, how many results survived the frustum
        // cull. A large culled count with nothing rendered would point at the
        // culling, not at the drawing.
        if (diagFrame) {
            Scannable.getLog().info(
                "Block scan render dispatch: {} frame(s), {} result(s) in the render list, " +
                    "{} handed to a provider this frame, {} culled this frame.",
                diagRenderFrames, renderingResults.size(), renderedThisFrame, culledThisFrame);
        }

        GL11.glDepthMask(true);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glColor4f(1, 1, 1, 1);
        GL11.glPopMatrix();
    }

    // --------------------------------------------------------------------- //

    public int computeTargetRadius() {
        return MC.gameSettings.renderDistanceChunks * Constants.CHUNK_SIZE - Constants.SCAN_INITIAL_RADIUS;
    }

    public int computeScanGrowthDuration() {
        return Constants.SCAN_GROWTH_DURATION * MC.gameSettings.renderDistanceChunks / Constants.REFERENCE_RENDER_DISTANCE;
    }

    public float computeRadius(final long start, final int duration) {
        final long elapsed = System.currentTimeMillis() - start;
        final double t = Math.min(elapsed, duration);
        final double r1 = targetRadius;
        final double t1 = duration;
        final double b = Constants.SCAN_TIME_OFFSET;
        final double n = 1.0 / ((t1 + b) * (t1 + b) - b * b);
        final double a = -r1 * b * b * n;
        final double c = r1 * n;
        return (float) (Constants.SCAN_INITIAL_RADIUS + a + (t + b) * (t + b) * c);
    }

    // --------------------------------------------------------------------- //

    public boolean isScanning() {
        return collecting;
    }

    public int getProgress() {
        if (computeTicks > 0) {
            return MathHelper.ceiling_float_int(100f * (1f - (float) computeTicks / Constants.SCAN_COMPUTE_DURATION));
        }
        return 100;
    }

    public float getCurrentRadius() {
        if (lastScanCenter == null) {
            return 0;
        }
        return computeRadius(currentStart, growthDuration);
    }

    /**
     * Results are sorted farthest-first relative to the scan center, because the
     * wave front moves outward: the last element is the closest result and can
     * be released as soon as the wave reaches it.
     */
    private static Comparator<ScanResult> distanceComparator(final Vec3 center) {
        return new Comparator<ScanResult>() {
            @Override
            public int compare(final ScanResult a, final ScanResult b) {
                final Vec3 pa = a.getPosition();
                final Vec3 pb = b.getPosition();
                if (pa == null || pb == null) {
                    return 0;
                }
                return Double.compare(pb.squareDistanceTo(center), pa.squareDistanceTo(center));
            }
        };
    }
}
