package li.cil.scannable.api.scanning;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Vec3;

import java.util.Collection;
import java.util.List;
import java.util.function.Consumer;

/**
 * Provides the actual scanning logic for a scanner module. One provider instance
 * is shared by all modules of the same type.
 * <p>
 * Scanning is incremental: {@link #initialize} is called once, then
 * {@link #computeScanResults} once per tick until the compute duration is over,
 * then {@link #reset}. Results collected during the compute phase are then
 * released gradually while the scan wave expands, and finally rendered by
 * {@link #render}.
 */
public interface ScanResultProvider {
    /**
     * The energy cost of a single scan using the specified module.
     *
     * @param player the player performing the scan.
     * @param module the module stack.
     * @return the energy cost in RF.
     */
    int getEnergyCost(final EntityPlayer player, final ItemStack module);

    /**
     * Called when a scan starts.
     *
     * @param player    the player performing the scan.
     * @param modules   the active module stacks.
     * @param center    the center of the scan.
     * @param radius    the radius of the scan.
     * @param scanTicks the number of ticks available for computing results.
     */
    @SideOnly(Side.CLIENT)
    void initialize(final EntityPlayer player, final Collection<ItemStack> modules, final Vec3 center, final float radius, final int scanTicks);

    /**
     * Called once per tick while the scan is being computed. Results must be
     * passed to the callback; they will be released gradually afterwards.
     *
     * @param callback the callback to report results to.
     */
    @SideOnly(Side.CLIENT)
    void computeScanResults(final Consumer<ScanResult> callback);

    /**
     * Whether a result should still be rendered. Called right before a result
     * is added to the render list, which allows providers to drop results that
     * are no longer valid (e.g. the block was broken).
     *
     * @param result the result to check.
     * @return whether the result is still valid.
     */
    @SideOnly(Side.CLIENT)
    boolean isValid(final ScanResult result);

    /**
     * Render the results of a completed scan.
     *
     * @param entity       the entity the results are rendered for.
     * @param results      the results to render.
     * @param partialTicks the partial tick time for interpolation.
     */
    @SideOnly(Side.CLIENT)
    void render(final Entity entity, final List<ScanResult> results, final float partialTicks);

    /**
     * Called when a scan ends, to release any state held by the provider.
     */
    @SideOnly(Side.CLIENT)
    void reset();
}
