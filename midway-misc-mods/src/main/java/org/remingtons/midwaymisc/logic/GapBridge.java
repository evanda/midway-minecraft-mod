package org.remingtons.midwaymisc.logic;

/**
 * Decides whether a cart that just ran off a rail may cross a single missing rail. See DESIGN.md,
 * section "Single-gap tolerance". Pure logic: no Minecraft classes.
 */
public final class GapBridge {
	/** Hard cap; config values above this are clamped. */
	public static final int MAX_GAP = 1;

	public record Params(boolean enabled, int maxGapBlocks, double minBridgeSpeedBps) {
	}

	/** A planned crossing: the empty block, the rail to land on, and the heights involved. */
	public record Plan(BlockPosLite gap, BlockPosLite target, Dir heading, int exitHeight) {
	}

	private GapBridge() {
	}

	/**
	 * @param lastRail       the last rail block the cart was on
	 * @param lastShape      that rail's shape
	 * @param heading        the direction the cart left that rail (see {@link RailShapeLite#exitDirection})
	 * @param speedBps       the cart's horizontal speed in blocks per second
	 * @param railsSinceLast rail blocks travelled since the previous bridge (or a large number if none)
	 * @return the plan, or null to let vanilla handle the cart
	 */
	public static Plan plan(RailView view, Params params, BlockPosLite lastRail, RailShapeLite lastShape, Dir heading,
			double speedBps, int railsSinceLast) {
		if (!params.enabled() || Math.min(params.maxGapBlocks(), MAX_GAP) < 1) {
			return null;
		}
		if (lastRail == null || lastShape == null || heading == null) {
			return null;
		}
		if (speedBps < params.minBridgeSpeedBps()) {
			return null;
		}
		if (railsSinceLast < 1) {
			return null;
		}
		if (!lastShape.connects(heading)) {
			return null;
		}
		boolean uphill = lastShape.risesToward(heading);
		int h = lastRail.y() + (uphill ? 1 : 0);

		BlockPosLite gap = new BlockPosLite(lastRail.x() + heading.dx, h, lastRail.z() + heading.dz);
		if (view.railAt(gap.x(), gap.y(), gap.z()) != null) {
			return null; // not a gap: vanilla should still be on rails
		}
		if (!view.isPassable(gap.x(), gap.y(), gap.z())) {
			return null; // a wall stops the cart
		}

		int[] heights = uphill ? new int[] {h, h + 1} : new int[] {h, h - 1};
		for (int targetY : heights) {
			BlockPosLite target = new BlockPosLite(lastRail.x() + 2 * heading.dx, targetY, lastRail.z() + 2 * heading.dz);
			RailShapeLite shape = view.railAt(target.x(), target.y(), target.z());
			if (shape != null) {
				if (!acceptsArrival(shape, heading, targetY - h)) {
					return null;
				}
				return new Plan(gap, target, heading, h);
			}
		}
		return null;
	}

	/** Whether a rail accepts a cart arriving while moving toward {@code heading}, {@code dy} blocks above the exit height. */
	static boolean acceptsArrival(RailShapeLite shape, Dir heading, int dy) {
		if (!shape.connects(heading.opposite())) {
			return false;
		}
		if (dy > 0) {
			return shape.risesToward(heading); // continuing up the same slope
		}
		if (dy < 0) {
			return !shape.risesToward(heading); // flat or going down
		}
		return true;
	}

	/** Ticks after which a crossing is abandoned and the cart falls. Keeps carts from flying more than 2 blocks. */
	public static int maxBridgeTicks(double speedPerTick) {
		double s = Math.max(speedPerTick, 1.0e-3);
		return (int) Math.ceil(2.0 / s) + 2;
	}

	/** Linear height along the crossing, from the exit height to the target rail height, by progress 0..1. */
	public static double heightAt(double exitY, double targetY, double progress) {
		double p = Math.max(0.0, Math.min(1.0, progress));
		return exitY + (targetY - exitY) * p;
	}
}
