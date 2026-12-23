package org.remingtons.midwaymisc.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class BikeMathTest {
	static final double TOP = 16.0;

	static int ticksToReach(double fromBps, double toBps, double throttle) {
		double s = BikeMath.perTick(fromBps);
		for (int t = 1; t <= 400; t++) {
			s = BikeMath.nextSpeed(s, throttle, TOP, false);
			if (throttle >= 0 ? s * 20 >= toBps - 1e-9 : s * 20 <= toBps + 1e-9) {
				return t;
			}
		}
		return -1;
	}

	@Test
	void reachesTopSpeedInAboutTwoSeconds() {
		int t = ticksToReach(0, TOP, 1);
		assertTrue(t >= 38 && t <= 42, "ticks " + t);
	}

	@Test
	void neverExceedsTopSpeed() {
		double s = 0;
		for (int i = 0; i < 200; i++) {
			s = BikeMath.nextSpeed(s, 1, TOP, false);
		}
		assertEquals(TOP / 20, s, 1e-9);
	}

	@Test
	void brakesFromTopInAboutOneSecond() {
		int t = ticksToReach(TOP, 0, -1);
		assertTrue(t >= 19 && t <= 21, "ticks " + t);
	}

	@Test
	void reversesSlowly() {
		double s = 0;
		for (int i = 0; i < 200; i++) {
			s = BikeMath.nextSpeed(s, -1, TOP, false);
		}
		assertEquals(-3.0 / 20, s, 1e-9);
	}

	@Test
	void coastsDownAboutAQuarterPerSecond() {
		double s = BikeMath.perTick(TOP);
		for (int i = 0; i < 20; i++) {
			s = BikeMath.nextSpeed(s, 0, TOP, false);
		}
		assertEquals(TOP * 0.75, s * 20, 0.01);
	}

	@Test
	void deepWaterCapsSpeed() {
		assertEquals(2.0 / 20, BikeMath.nextSpeed(BikeMath.perTick(TOP), 1, TOP, true), 1e-9);
	}

	@Test
	void turnRateTapersWithSpeed() {
		assertEquals(12.0, BikeMath.turnRate(BikeMath.perTick(2), TOP), 1e-9);
		assertEquals(5.0, BikeMath.turnRate(BikeMath.perTick(TOP), TOP), 1e-9);
		double mid = BikeMath.turnRate(BikeMath.perTick(10), TOP);
		assertTrue(mid < 12 && mid > 5);
	}

	@Test
	void steeringIsRateLimitedAndWrapsAround() {
		assertEquals(5.0, BikeMath.steer(0, 90, 0, BikeMath.perTick(TOP), TOP, true), 1e-9);
		assertEquals(-12.0, BikeMath.steer(0, -90, 0, 0, TOP, true), 1e-9);
		// from 170 to -170 is a 20 degree turn through 180, not 340 the long way
		assertEquals(182.0, BikeMath.steer(170, -170, 0, 0, TOP, true), 1e-9);
		assertEquals(30.0, BikeMath.steer(30, 120, 0, 0, TOP, false), 1e-9, "no steering in the air");
	}

	@Test
	void hopClearsAFence() {
		double vy = BikeMath.hopVelocity(1.5);
		assertEquals(1.5, BikeMath.peakHeight(vy), 0.01);
		assertTrue(BikeMath.peakHeight(0.42) < 1.5, "a normal jump is lower than the hop");
	}

	@Test
	void leanIsCapped() {
		assertEquals(15.0, BikeMath.lean(12, BikeMath.perTick(TOP), TOP), 1e-9);
		assertEquals(0.0, BikeMath.lean(12, 0, TOP), 1e-9);
	}
}
