package org.remingtons.midwaymisc.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PackSourceTest {
	private static final String BASE = "https://github.com/o/r/releases/download";
	private static final String HASH = "0123456789abcdef0123456789abcdef01234567";

	@Test
	void packIsOnTheReleaseForTheModVersion() {
		assertEquals(BASE + "/v2.2.1/midway-misc-resource-pack.zip", PackSource.packUrl(BASE, "2.2.1+mc26.4.1"));
		assertEquals(BASE + "/v2.2.1/midway-misc-resource-pack.zip", PackSource.packUrl(BASE + "/", "2.2.1"));
		assertEquals(BASE + "/v2.2.1/midway-misc-resource-pack.zip.sha1", PackSource.sha1Url(BASE, "2.2.1+mc26.4.1"));
	}

	@Test
	void readsSha1FilesAsSha1sumWritesThem() {
		assertEquals(HASH, PackSource.parseSha1(HASH + "\n"));
		assertEquals(HASH, PackSource.parseSha1(HASH.toUpperCase() + "  midway-misc-resource-pack.zip\n"));
		assertNull(PackSource.parseSha1("Not Found"));
		assertNull(PackSource.parseSha1(""));
		assertNull(PackSource.parseSha1(null));
	}

	@Test
	void usesTheReleaseOnlyWhenItIsTheSamePack() {
		assertTrue(PackSource.useRelease(true, HASH, HASH.toUpperCase()));
		assertFalse(PackSource.useRelease(false, HASH, HASH), "the setting is off");
		assertFalse(PackSource.useRelease(true, null, HASH), "GitHub couldn't be read");
		assertFalse(PackSource.useRelease(true, HASH, "ffffffffffffffffffffffffffffffffffffffff"), "the server's pack differs");
	}
}
