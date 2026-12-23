package org.remingtons.midwaymisc.logic;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class FacingTest {
	@Test
	void frontFollowsVelocity() {
		assertArrayEquals(new double[] {1, 0}, Facing.resolve(0.5, 0, null, 0, 1), 1e-9);
	}

	@Test
	void holdsWhenStopped() {
		double[] last = {0, -1};
		assertArrayEquals(last, Facing.resolve(0.001, 0, last, 1, 0), 1e-9);
	}

	@Test
	void flipsOnReversal() {
		double[] last = {1, 0};
		assertArrayEquals(new double[] {-1, 0}, Facing.resolve(-0.3, 0, last, 0, 0), 1e-9);
	}

	@Test
	void startsFromRiderLook() {
		assertArrayEquals(new double[] {0, -1}, Facing.resolve(0, 0, null, 0, -2), 1e-9);
	}

	@Test
	void driverSitsOnTheLeft() {
		// facing north, left is west (-x)
		double[] driver = Facing.seatOffset(new double[] {0, -1}, 0, 2, 0.22);
		assertArrayEquals(new double[] {-0.22, 0}, driver, 1e-9);
		double[] passenger = Facing.seatOffset(new double[] {0, -1}, 1, 2, 0.22);
		assertArrayEquals(new double[] {0.22, 0}, passenger, 1e-9);
	}

	@Test
	void singleRiderCentered() {
		assertArrayEquals(new double[] {0, 0}, Facing.seatOffset(new double[] {1, 0}, 0, 1, 0.22), 1e-9);
	}

	@Test
	void yawMatchesMinecraft() {
		assertEquals(0f, Facing.yawOf(new double[] {0, 1}), 1e-4);
		assertEquals(90f, Facing.yawOf(new double[] {-1, 0}), 1e-4);
		assertEquals(-90f, Facing.yawOf(new double[] {1, 0}), 1e-4);
	}

	@Test
	void stoppedCarPointsAlongItsRailNotAcross() {
		java.util.Set<Dir> eastWest = java.util.EnumSet.of(Dir.EAST, Dir.WEST);
		assertArrayEquals(new double[] {1, 0}, Facing.alongRail(eastWest, 0, 0), 1e-9);
		assertArrayEquals(new double[] {-1, 0}, Facing.alongRail(eastWest, -0.3, 0.9), 1e-9);
		assertArrayEquals(new double[] {1, 0}, Facing.alongRail(eastWest, 0.2, -0.9), 1e-9);
	}

	@Test
	void noRailKeepsTheLook() {
		assertArrayEquals(new double[] {0.6, 0.8}, Facing.alongRail(java.util.List.of(), 0.6, 0.8), 1e-9);
	}
}
