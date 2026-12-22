package org.remingtons.midwaymisc.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class HeadlightAnimationTest {
	@Test
	void timeline() {
		assertEquals(0f, HeadlightAnimation.at(0).angle(), 1e-6);
		assertFalse(HeadlightAnimation.at(0).lit());
		assertEquals(0.5f, HeadlightAnimation.at(3).angle(), 1e-6);
		assertEquals(1f, HeadlightAnimation.at(6).angle(), 1e-6);
		assertTrue(HeadlightAnimation.at(8).lit());
		assertFalse(HeadlightAnimation.at(11).lit());
		assertTrue(HeadlightAnimation.at(15).lit());
		assertFalse(HeadlightAnimation.at(19).lit());
		assertEquals(1f, HeadlightAnimation.at(19).angle(), 1e-6);
		assertEquals(0.5f, HeadlightAnimation.at(24).angle(), 1e-6);
		assertTrue(HeadlightAnimation.at(27).done());
		assertEquals(0f, HeadlightAnimation.at(27).angle(), 1e-6);
	}
}
