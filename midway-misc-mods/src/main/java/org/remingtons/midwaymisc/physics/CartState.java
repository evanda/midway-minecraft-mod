package org.remingtons.midwaymisc.physics;

import net.minecraft.core.BlockPos;
import org.remingtons.midwaymisc.logic.Dir;
import org.remingtons.midwaymisc.logic.RailShapeLite;

/** Per-cart fields added to every minecart by mixin. Not saved; a reloaded cart simply starts fresh. */
public interface CartState {
	BlockPos midwayMisc$lastRailPos();

	RailShapeLite midwayMisc$lastRailShape();

	void midwayMisc$recordRail(BlockPos pos, RailShapeLite shape);

	int midwayMisc$railsSinceBridge();

	Bridge midwayMisc$bridge();

	double[] midwayMisc$lastFront();

	void midwayMisc$setLastFront(double[] front);

	void midwayMisc$setBridge(Bridge bridge);

	/** An active crossing. */
	final class Bridge {
		public final BlockPos target;
		public final Dir heading;
		public final double speedPerTick;
		public final double startAlong;
		public final double targetAlong;
		public final double startY;
		public final double targetY;
		public final double line;
		public final int maxTicks;
		public int ticks;

		public Bridge(BlockPos target, Dir heading, double speedPerTick, double startAlong, double targetAlong, double startY,
				double targetY, double line, int maxTicks) {
			this.target = target;
			this.heading = heading;
			this.speedPerTick = speedPerTick;
			this.startAlong = startAlong;
			this.targetAlong = targetAlong;
			this.startY = startY;
			this.targetY = targetY;
			this.line = line;
			this.maxTicks = maxTicks;
		}
	}
}
