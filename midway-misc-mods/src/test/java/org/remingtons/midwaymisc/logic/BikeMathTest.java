package org.remingtons.midwaymisc.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class BikeMathTest {
	static final double TOP = 16.0;

	@Test
	void leanIsCapped() {
		assertEquals(15.0, BikeMath.lean(12, BikeMath.perTick(TOP), TOP), 1e-9);
		assertEquals(-15.0, BikeMath.lean(-12, BikeMath.perTick(TOP), TOP), 1e-9);
		assertEquals(0.0, BikeMath.lean(12, 0, TOP), 1e-9);
	}

	@Test
	void horseJumpStrengthClearsTheAskedHeight() {
		for (double blocks : new double[] {1.0, 2.25, 4.0}) {
			double j = BikeMath.horseJumpStrength(blocks);
			assertEquals(blocks, BikeMath.horseJumpHeight(j), 1e-6, "jump strength for " + blocks + " blocks");
		}
		assertTrue(BikeMath.horseJumpStrength(2.25) < BikeMath.horseJumpStrength(4.0), "higher hops need more strength");
	}
}
