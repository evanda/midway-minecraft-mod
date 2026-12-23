package org.remingtons.midwaymisc.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class PassDetectorTest {
	/** Runs two carts on straight lines and counts greetings. Velocities in blocks per tick. */
	private static int run(PassDetector d, double ax, double az, double avx, double avz, double bx, double bz, double bvx,
			double bvz, int ticks, long startTick) {
		int count = 0;
		for (int t = 0; t < ticks; t++) {
			PassDetector.Sample a = new PassDetector.Sample(1, ax + avx * t, 64, az + avz * t, avx, avz);
			PassDetector.Sample b = new PassDetector.Sample(2, bx + bvx * t, 64, bz + bvz * t, bvx, bvz);
			if (d.observe(a, b, startTick + t)) {
				count++;
			}
			d.prune(startTick + t);
		}
		return count;
	}

	@Test
	void headOnPassFiresOnce() {
		PassDetector d = new PassDetector(PassDetector.Params.defaults());
		// parallel tracks 2 blocks apart, 1 block per tick each way
		assertEquals(1, run(d, -20, 0, 1, 0, 20, 2, -1, 0, 40, 0));
	}

	@Test
	void crossingFires() {
		PassDetector d = new PassDetector(PassDetector.Params.defaults());
		assertEquals(1, run(d, -20, 0, 1, 0, 0.5, -20, 0, 1, 40, 0));
	}

	@Test
	void overtakeDoesNot() {
		PassDetector d = new PassDetector(PassDetector.Params.defaults());
		assertEquals(0, run(d, -10, 0, 1.2, 0, 0, 2, 0.4, 0, 40, 0));
	}

	@Test
	void outOfRadiusDoesNot() {
		PassDetector d = new PassDetector(PassDetector.Params.defaults());
		assertEquals(0, run(d, -20, 0, 1, 0, 20, 5, -1, 0, 40, 0));
	}

	@Test
	void slowCartsDoNot() {
		PassDetector d = new PassDetector(PassDetector.Params.defaults());
		assertEquals(0, run(d, -2, 0, 0.1, 0, 2, 1, -0.1, 0, 40, 0));
	}

	@Test
	void drivingPastAParkedCartFires() {
		PassDetector d = new PassDetector(PassDetector.Params.defaults());
		assertEquals(1, run(d, -20, 0, 1, 0, 0, 2, 0, 0, 40, 0));
	}

	@Test
	void pairCooldownBlocksAnImmediateSecondPass() {
		PassDetector d = new PassDetector(PassDetector.Params.defaults());
		assertEquals(1, run(d, -20, 0, 1, 0, 20, 2, -1, 0, 40, 0));
		assertEquals(0, run(d, -20, 0, 1, 0, 20, 2, -1, 0, 40, 40));
		assertEquals(1, run(d, -20, 0, 1, 0, 20, 2, -1, 0, 40, 400));
	}
}
