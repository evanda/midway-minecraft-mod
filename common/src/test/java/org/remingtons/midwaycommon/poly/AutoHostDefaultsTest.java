package org.remingtons.midwaycommon.poly;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Shared test: {@code gradle/mod.gradle} copies it into each mod next to that mod's copy of the shared helpers. */
class AutoHostDefaultsTest {
	@Test
	void messageNamesWhatEachInstalledModAdds() {
		assertEquals("This server uses a resource pack for the roadsters, dirt bikes, crystals and forges.",
				AutoHostDefaults.message(true, true, true));
		assertEquals("This server uses a resource pack for the roadsters and dirt bikes.", AutoHostDefaults.message(true, false, false));
		assertEquals("This server uses a resource pack for the crystals.", AutoHostDefaults.message(false, true, false));
		assertEquals("This server uses a resource pack for the forges.", AutoHostDefaults.message(false, false, true));
		assertEquals("This server uses a resource pack for the crystals and forges.", AutoHostDefaults.message(false, true, true));
	}

	@Test
	void enablesReadsTheEnabledFlag() {
		assertTrue(AutoHostDefaults.enables("{\"enabled\":true,\"required\":true}"));
		assertFalse(AutoHostDefaults.enables("{\"enabled\":false}"));
		assertFalse(AutoHostDefaults.enables("{}"));
	}

	@Test
	void namespaceIsFilledInByTheBuild() {
		assertFalse(Poly.NAMESPACE.contains("@"), "the build replaces the namespace token");
		assertEquals("org.remingtons." + Poly.NAMESPACE.replace("_", "") + ".poly", getClass().getPackageName());
	}
}
