package org.remingtons.midwaymisc.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.remingtons.midwaymisc.logic.RaceLogic.Event;

class RaceLogicTest {
	@Test
	void oneLapInOrder() {
		RaceLogic.Run run = RaceLogic.start(100, 3);
		assertEquals(Event.CHECKPOINT, RaceLogic.pass(run, 1, 3, 1, 140).event());
		assertEquals(Event.CHECKPOINT, RaceLogic.pass(run, 2, 3, 1, 180).event());
		RaceLogic.Result end = RaceLogic.pass(run, 0, 3, 1, 260);
		assertEquals(Event.FINISHED, end.event());
		assertEquals(160, end.ticks());
	}

	@Test
	void skippingACheckpointIsMissed() {
		RaceLogic.Run run = RaceLogic.start(0, 4);
		RaceLogic.pass(run, 1, 4, 1, 40);
		RaceLogic.Result r = RaceLogic.pass(run, 3, 4, 1, 80);
		assertEquals(Event.MISSED, r.event());
		assertEquals(2, r.number());
	}

	@Test
	void recrossingThePreviousGateIsIgnored() {
		RaceLogic.Run run = RaceLogic.start(0, 3);
		RaceLogic.pass(run, 1, 3, 1, 40);
		assertEquals(Event.NONE, RaceLogic.pass(run, 1, 3, 1, 41).event());
		RaceLogic.Run fresh = RaceLogic.start(0, 3);
		assertEquals(Event.NONE, RaceLogic.pass(fresh, 0, 3, 1, 5).event(), "still in the start gate");
	}

	@Test
	void lapsCountUp() {
		RaceLogic.Run run = RaceLogic.start(0, 2);
		RaceLogic.pass(run, 1, 2, 3, 30);
		RaceLogic.Result lap = RaceLogic.pass(run, 0, 2, 3, 60);
		assertEquals(Event.LAP, lap.event());
		assertEquals(2, lap.number());
		RaceLogic.pass(run, 1, 2, 3, 90);
		RaceLogic.pass(run, 0, 2, 3, 120);
		RaceLogic.pass(run, 1, 2, 3, 150);
		assertEquals(Event.FINISHED, RaceLogic.pass(run, 0, 2, 3, 180).event());
	}

	@Test
	void startFinishOnlyCourse() {
		RaceLogic.Run run = RaceLogic.start(0, 1);
		assertEquals(Event.FINISHED, RaceLogic.pass(run, 0, 1, 1, 400).event());
	}

	@Test
	void progressOrdersRiders() {
		RaceLogic.Run a = RaceLogic.start(0, 3);
		RaceLogic.Run b = RaceLogic.start(0, 3);
		RaceLogic.pass(a, 1, 3, 2, 30);
		RaceLogic.pass(a, 2, 3, 2, 60);
		RaceLogic.pass(b, 1, 3, 2, 35);
		assertEquals(true, a.progress(3) > b.progress(3));
	}

	@Test
	void idleTimeout() {
		RaceLogic.Run run = RaceLogic.start(0, 2);
		assertEquals(false, RaceLogic.timedOut(run, 100, 12000));
		assertEquals(true, RaceLogic.timedOut(run, 12001, 12000));
	}

	@Test
	void timeFormat() {
		assertEquals("12.35", RaceLogic.formatTime(247));
		assertEquals("1:03.00", RaceLogic.formatTime(1260));
	}
}
