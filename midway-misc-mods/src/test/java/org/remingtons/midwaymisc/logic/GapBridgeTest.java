package org.remingtons.midwaymisc.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class GapBridgeTest {
	static final GapBridge.Params ON = new GapBridge.Params(true, 1, 2.0);
	static final double FAST = 24.0;

	private static GapBridge.Plan plan(MapRailView v, int x, int y, RailShapeLite shape, Dir heading) {
		return GapBridge.plan(v, ON, new BlockPosLite(x, y, 0), shape, heading, FAST, 10);
	}

	@Test
	void singleGapOnFlatTrackCrosses() {
		MapRailView v = new MapRailView().eastWest(0, 4, 64).eastWest(6, 10, 64);
		GapBridge.Plan p = plan(v, 4, 64, RailShapeLite.EAST_WEST, Dir.EAST);
		assertNotNull(p);
		assertEquals(new BlockPosLite(5, 64, 0), p.gap());
		assertEquals(new BlockPosLite(6, 64, 0), p.target());
	}

	@Test
	void westboundToo() {
		MapRailView v = new MapRailView().eastWest(0, 4, 64).eastWest(6, 10, 64);
		GapBridge.Plan p = plan(v, 6, 64, RailShapeLite.EAST_WEST, Dir.WEST);
		assertNotNull(p);
		assertEquals(new BlockPosLite(4, 64, 0), p.target());
	}

	@Test
	void twoMissingRailsRefused() {
		MapRailView v = new MapRailView().eastWest(0, 4, 64).eastWest(7, 10, 64);
		assertNull(plan(v, 4, 64, RailShapeLite.EAST_WEST, Dir.EAST));
	}

	@Test
	void endOfTrackRefused() {
		MapRailView v = new MapRailView().eastWest(0, 4, 64);
		assertNull(plan(v, 4, 64, RailShapeLite.EAST_WEST, Dir.EAST));
	}

	@Test
	void blockInGapRefused() {
		MapRailView v = new MapRailView().eastWest(0, 4, 64).eastWest(6, 10, 64).solid(5, 64, 0);
		assertNull(plan(v, 4, 64, RailShapeLite.EAST_WEST, Dir.EAST));
	}

	@Test
	void slowCartRefused() {
		MapRailView v = new MapRailView().eastWest(0, 4, 64).eastWest(6, 10, 64);
		assertNull(GapBridge.plan(v, ON, new BlockPosLite(4, 64, 0), RailShapeLite.EAST_WEST, Dir.EAST, 1.5, 10));
	}

	@Test
	void needsARailBetweenBridges() {
		MapRailView v = new MapRailView().eastWest(0, 4, 64).eastWest(6, 10, 64);
		assertNull(GapBridge.plan(v, ON, new BlockPosLite(4, 64, 0), RailShapeLite.EAST_WEST, Dir.EAST, FAST, 0));
		assertNotNull(GapBridge.plan(v, ON, new BlockPosLite(4, 64, 0), RailShapeLite.EAST_WEST, Dir.EAST, FAST, 1));
	}

	@Test
	void disabledOrZeroGapRefused() {
		MapRailView v = new MapRailView().eastWest(0, 4, 64).eastWest(6, 10, 64);
		BlockPosLite last = new BlockPosLite(4, 64, 0);
		assertNull(GapBridge.plan(v, new GapBridge.Params(false, 1, 2.0), last, RailShapeLite.EAST_WEST, Dir.EAST, FAST, 10));
		assertNull(GapBridge.plan(v, new GapBridge.Params(true, 0, 2.0), last, RailShapeLite.EAST_WEST, Dir.EAST, FAST, 10));
	}

	@Test
	void maxGapAboveOneIsClampedToOne() {
		MapRailView v = new MapRailView().eastWest(0, 4, 64).eastWest(7, 10, 64);
		BlockPosLite last = new BlockPosLite(4, 64, 0);
		assertNull(GapBridge.plan(v, new GapBridge.Params(true, 5, 2.0), last, RailShapeLite.EAST_WEST, Dir.EAST, FAST, 10));
	}

	@Test
	void headingMustMatchTheRail() {
		MapRailView v = new MapRailView().eastWest(0, 4, 64).eastWest(6, 10, 64);
		assertNull(plan(v, 4, 64, RailShapeLite.EAST_WEST, Dir.NORTH));
	}

	@Test
	void gapRightAfterACurve() {
		// curve at (4,64,0) joins west and south; cart leaves heading south over a gap at z=1 to a north-south rail at z=2
		MapRailView v = new MapRailView().rail(4, 64, 0, RailShapeLite.SOUTH_WEST).rail(4, 64, 2, RailShapeLite.NORTH_SOUTH);
		Dir heading = RailShapeLite.SOUTH_WEST.exitDirection(0.0, 1.0);
		assertEquals(Dir.SOUTH, heading);
		GapBridge.Plan p = GapBridge.plan(v, ON, new BlockPosLite(4, 64, 0), RailShapeLite.SOUTH_WEST, heading, FAST, 10);
		assertNotNull(p);
		assertEquals(new BlockPosLite(4, 64, 2), p.target());
	}

	@Test
	void curveExitFromSidewaysVelocity() {
		// entering a south-east curve from the east side means moving west; the exit is south
		assertEquals(Dir.SOUTH, RailShapeLite.SOUTH_EAST.exitDirection(-1.0, 0.0));
	}

	@Test
	void gapIntoCurveThatOpensTowardTheCart() {
		// heading east; the curve at x=6 joins west and north, so it opens back toward the cart
		MapRailView v = new MapRailView().eastWest(0, 4, 64).rail(6, 64, 0, RailShapeLite.NORTH_WEST);
		assertNotNull(plan(v, 4, 64, RailShapeLite.EAST_WEST, Dir.EAST));
	}

	@Test
	void gapIntoCurveFacingTheWrongWayRefused() {
		// the curve at x=6 joins east and north: no west opening for an eastbound cart
		MapRailView v = new MapRailView().eastWest(0, 4, 64).rail(6, 64, 0, RailShapeLite.NORTH_EAST);
		assertNull(plan(v, 4, 64, RailShapeLite.EAST_WEST, Dir.EAST));
	}

	@Test
	void gapAtTopOfSlopeToSameLevel() {
		// slope at x=4 rises east from y=64 to 65; the gap is at (5,65); flat rail continues at (6,65)
		MapRailView v = new MapRailView().rail(4, 64, 0, RailShapeLite.ASCENDING_EAST).eastWest(6, 10, 65);
		GapBridge.Plan p = plan(v, 4, 64, RailShapeLite.ASCENDING_EAST, Dir.EAST);
		assertNotNull(p);
		assertEquals(65, p.exitHeight());
		assertEquals(new BlockPosLite(5, 65, 0), p.gap());
		assertEquals(new BlockPosLite(6, 65, 0), p.target());
	}

	@Test
	void gapOnAClimbToTheSameSlope() {
		MapRailView v = new MapRailView().rail(4, 64, 0, RailShapeLite.ASCENDING_EAST).rail(6, 66, 0, RailShapeLite.ASCENDING_EAST);
		GapBridge.Plan p = plan(v, 4, 64, RailShapeLite.ASCENDING_EAST, Dir.EAST);
		assertNotNull(p);
		assertEquals(new BlockPosLite(6, 66, 0), p.target());
	}

	@Test
	void climbOntoAFlatRailOneHigherRefused() {
		MapRailView v = new MapRailView().rail(4, 64, 0, RailShapeLite.ASCENDING_EAST).eastWest(6, 8, 66);
		assertNull(plan(v, 4, 64, RailShapeLite.ASCENDING_EAST, Dir.EAST));
	}

	@Test
	void gapOnTheWayDownToOneLower() {
		// slope at x=4 falls toward the east (rises west); exit at y=64; next rail one lower at (6,63)
		MapRailView v = new MapRailView().rail(4, 64, 0, RailShapeLite.ASCENDING_WEST).eastWest(6, 10, 63);
		GapBridge.Plan p = plan(v, 4, 64, RailShapeLite.ASCENDING_WEST, Dir.EAST);
		assertNotNull(p);
		assertEquals(new BlockPosLite(6, 63, 0), p.target());
	}

	@Test
	void flatTrackCannotJumpUpOneBlock() {
		MapRailView v = new MapRailView().eastWest(0, 4, 64).eastWest(6, 10, 65);
		assertNull(plan(v, 4, 64, RailShapeLite.EAST_WEST, Dir.EAST));
	}

	@Test
	void flatTrackMayDropOneBlock() {
		MapRailView v = new MapRailView().eastWest(0, 4, 64).eastWest(6, 10, 63);
		assertNotNull(plan(v, 4, 64, RailShapeLite.EAST_WEST, Dir.EAST));
	}

	@Test
	void sameLevelRailPreferredOverLower() {
		MapRailView v = new MapRailView().eastWest(0, 4, 64).eastWest(6, 10, 64).eastWest(6, 10, 63);
		assertEquals(64, plan(v, 4, 64, RailShapeLite.EAST_WEST, Dir.EAST).target().y());
	}

	@Test
	void safetyStopNeverAllowsMoreThanTwoBlocksOfFlight() {
		for (double speed : new double[] {0.1, 0.4, 1.2, 2.0}) {
			int ticks = GapBridge.maxBridgeTicks(speed);
			assertTrue(ticks >= Math.ceil(1.0 / speed), "enough time to cross one block at " + speed);
			assertTrue((ticks - 2) * speed <= 2.0 + speed, "no more than about 2 blocks at " + speed);
		}
	}

	@Test
	void heightRampsLinearly() {
		assertEquals(64.0, GapBridge.heightAt(64, 63, 0), 1e-9);
		assertEquals(63.5, GapBridge.heightAt(64, 63, 0.5), 1e-9);
		assertEquals(63.0, GapBridge.heightAt(64, 63, 2.0), 1e-9);
	}
}
