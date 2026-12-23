package io.github.bonfiglioalessio.openlauncher.trellis.launcher

/** Pure system-package classification (unit tested on the JVM). */
object AppClassifier {
    private val prefixes = listOf(
        "com.android.", "com.google.android.", "android.", "com.qualcomm.",
        "com.motorola.", "com.samsung.", "com.sec.android.", "com.oneplus.",
        "com.xiaomi.", "com.huawei.", "com.oppo.", "com.vivo.", "com.realme.",
    )

    fun isSystemPackage(packageName: String): Boolean =
        packageName.equals("android", ignoreCase = true) ||
            prefixes.any { packageName.startsWith(it, ignoreCase = true) }
}
