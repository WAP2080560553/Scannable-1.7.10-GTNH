package li.cil.scannable.api.scanning;

import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.Vec3;

/**
 * A single result of a scan. This is what gets rendered by the scanner overlay.
 */
public interface ScanResult {
    /**
     * The position at which the result's label should be rendered.
     *
     * @return the center position of the result.
     */
    Vec3 getPosition();

    /**
     * The bounds used to frustum-cull this result and to determine whether the
     * viewer is inside of it (in which case it is rendered differently).
     *
     * @return the render bounds, or {@code null} if the result should never be culled.
     */
    AxisAlignedBB getRenderBounds();
}
