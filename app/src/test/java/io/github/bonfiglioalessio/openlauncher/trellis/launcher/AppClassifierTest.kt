package io.github.bonfiglioalessio.openlauncher.trellis.launcher

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppClassifierTest {
    @Test fun systemPackages() {
        assertTrue(AppClassifier.isSystemPackage("com.android.settings"))
        assertTrue(AppClassifier.isSystemPackage("com.google.android.gms"))
        assertTrue(AppClassifier.isSystemPackage("android"))
        assertTrue(AppClassifier.isSystemPackage("com.samsung.android.messaging"))
    }
    @Test fun userPackages() {
        assertFalse(AppClassifier.isSystemPackage("com.spotify.music"))
        assertFalse(AppClassifier.isSystemPackage("org.mozilla.firefox"))
        assertFalse(AppClassifier.isSystemPackage("io.github.sammy1881.trellis"))
    }
}
