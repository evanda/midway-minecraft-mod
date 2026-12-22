package org.remingtons.midwaymisc.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SpeedMathTest {
	@Test
	void threeTimesIsOnePointTwoBlocksPerTick() {
		assertEquals(1.2, SpeedMath.maxSpeedPerTick(3.0, false), 1e-9);
		assertEquals(24.0, SpeedMath.toBps(SpeedMath.maxSpeedPerTick(3.0, false)), 1e-9);
	}

	@Test
	void waterHalves() {
		assertEquals(0.6, SpeedMath.maxSpeedPerTick(3.0, true), 1e-9);
	}

	@Test
	void multiplierClamps() {
		assertEquals(0.4, SpeedMath.maxSpeedPerTick(0.2, false), 1e-9);
		assertEquals(2.0, SpeedMath.maxSpeedPerTick(9.0, false), 1e-9);
	}

	@Test
	void curveCapNeverExceedsTopSpeed() {
		assertEquals(0.8, SpeedMath.curveCapPerTick(2.0, 3.0, false), 1e-9);
		assertEquals(0.4, SpeedMath.curveCapPerTick(5.0, 1.0, false), 1e-9);
		for (double m = 1; m <= 5; m += 0.5) {
			for (double c = 1; c <= 5; c += 0.5) {
				assertTrue(SpeedMath.curveCapPerTick(c, m, false) <= SpeedMath.maxSpeedPerTick(m, false) + 1e-12);
			}
		}
	}

	@Test
	void limitPicksCurveOrStraight() {
		assertEquals(0.8, SpeedMath.limitFor(true, 3.0, 2.0, false), 1e-9);
		assertEquals(1.2, SpeedMath.limitFor(false, 3.0, 2.0, false), 1e-9);
	}
}
