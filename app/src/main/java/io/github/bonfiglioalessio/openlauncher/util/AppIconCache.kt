package io.github.bonfiglioalessio.openlauncher.util

import android.content.ComponentCallbacks2
import android.content.Context
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.os.UserHandle
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.yield

/** Renders a folder's picked icon (outline glyph or icon pack drawable); null falls back to the preview. */
suspend fun loadFolderCustomIconBitmap(
    context: Context,
    override: AppIconOverride,
    sizePx: Int,
): ImageBitmap? = withContext(Dispatchers.IO) {
    runCatching {
        when (override) {
            is AppIconOverride.Outline -> renderOutlineGlyphBitmap(override.glyph, sizePx).asImageBitmap()
            is AppIconOverride.Pack -> IconPackManager.loadPackDrawable(
                context.packageManager,
                override.packPackage,
                override.drawableName,
                context.resources.displayMetrics.densityDpi,
            )?.toBitmap(width = sizePx, height = sizePx)?.asImageBitmap()
            AppIconOverride.Original -> null
        }
    }.getOrNull()
}

internal fun iconBitmapSizeKb(bitmap: ImageBitmap): Int {
    val bytes = runCatching { bitmap.asAndroidBitmap().allocationByteCount }
        .getOrElse { bitmap.width * bitmap.height * 4 }
    return maxOf(1, (bytes + 1023) / 1024)
}

internal fun shouldContinuePrewarm(
    currentSizeKb: Int,
    incomingSizeKb: Int = 0,
    budgetKb: Int = AppIconCache.PREWARM_BUDGET_KB,
): Boolean = if (incomingSizeKb <= 0) {
    currentSizeKb < budgetKb
} else {
    currentSizeKb + incomingSizeKb <= budgetKb
}

/**
 * Process-wide byte-bounded LRU cache for rasterized app icon bitmaps (capped at 3 MB).
 * Keyed by "packageName|userSerialNumber|sizePx" so Personal and Work/Private profiles never collide.
 */
object AppIconCache {
    private const val MAX_SIZE_KB = 3072 // 3 MB
    // Keep 20% headroom so background prewarm never evicts already-warmed Home favorites on large app lists.
    internal const val PREWARM_BUDGET_KB = (MAX_SIZE_KB * 80) / 100

    @Volatile
    private var activeIconPack: LoadedIconPack? = null

    @Volatile
    private var builtInOutlineEnabled: Boolean = false

    @Volatile
    private var packGeneration: Int = 0

    private val _iconGeneration = MutableStateFlow(0)
    val iconGeneration: StateFlow<Int> = _iconGeneration.asStateFlow()

    private val cache = object : LruCache<String, ImageBitmap>(MAX_SIZE_KB) {
        override fun sizeOf(key: String, value: ImageBitmap): Int = iconBitmapSizeKb(value)
    }

    fun setActiveIconPack(pack: LoadedIconPack?, force: Boolean = false) {
        if (force || builtInOutlineEnabled || activeIconPack?.packageName != pack?.packageName) {
            builtInOutlineEnabled = false
            activeIconPack = pack
            packGeneration++
            _iconGeneration.value = packGeneration
            cache.evictAll()
        }
    }

    fun setBuiltInOutlineMode() {
        if (!builtInOutlineEnabled || activeIconPack != null) {
            builtInOutlineEnabled = true
            activeIconPack = null
            packGeneration++
            _iconGeneration.value = packGeneration
            cache.evictAll()
        }
    }

    fun activeIconPackPackage(): String? =
        if (builtInOutlineEnabled) BUILTIN_OUTLINE_ICON_PACK else activeIconPack?.packageName

    /** A picked icon gets its own entry, so switching back to the default needs no eviction. */
    @Volatile var iconStyleKey: String = "original|wallpaper"

    /** Applies a new style/accent: evicts cached bitmaps and bumps the generation so AppIcon recomposes. */
    fun setIconStyle(newKey: String) {
        if (newKey == iconStyleKey) return
        iconStyleKey = newKey
        packGeneration++
        _iconGeneration.value = packGeneration
        cache.evictAll()
    }

    private fun styled(bitmap: ImageBitmap): ImageBitmap {
        if (iconStyleKey == "original|wallpaper") return bitmap
        return runCatching { applyIconStyle(bitmap.asAndroidBitmap(), iconStyleKey).asImageBitmap() }
            .getOrDefault(bitmap)
    }

    /** Renders TINTED/THEMED/OUTLINE styles; ORIGINAL returns the bitmap unchanged. */
    internal fun applyIconStyle(bitmap: android.graphics.Bitmap, styleKey: String): android.graphics.Bitmap {
        val (style, accentMode) = styleKey.split('|', limit = 2).let { it.getOrNull(0) to it.getOrNull(1) }
        if (style == null || style == "original") return bitmap
        val accent = when (accentMode) {
            "system" -> 0xFF1C1C1E.toInt()
            "custom" -> 0xFF8B5CF6.toInt()
            else -> 0xFF3B82F6.toInt()
        }
        val size = bitmap.width.coerceAtMost(bitmap.height)
        val out = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(out)
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        val radius = size * 0.24f
        if (style == "tinted" || style == "themed" || style == "squircle" || style == "circle") {
            paint.color = accent and 0x00FFFFFF or (0x55 shl 24)
            if (style == "circle") canvas.drawCircle(size / 2f, size / 2f, size / 2f, paint)
            else canvas.drawRoundRect(android.graphics.RectF(0f, 0f, size.toFloat(), size.toFloat()), radius, radius, paint)
        } else if (style == "glass") {
            paint.color = 0xFFFFFFFF.toInt() and 0x00FFFFFF or (0x44 shl 24)
            canvas.drawRoundRect(android.graphics.RectF(0f, 0f, size.toFloat(), size.toFloat()), radius, radius, paint)
        } else if (style == "neo") {
            paint.color = 0xFFE8E8EC.toInt()
            canvas.drawRoundRect(android.graphics.RectF(0f, 0f, size.toFloat(), size.toFloat()), radius, radius, paint)
        } else if (style == "flat") {
            paint.color = accent
            canvas.drawRoundRect(android.graphics.RectF(0f, 0f, size.toFloat(), size.toFloat()), radius, radius, paint)
        } else if (style == "dots") {
            paint.color = accent and 0x00FFFFFF or (0x33 shl 24)
            canvas.drawRoundRect(android.graphics.RectF(0f, 0f, size.toFloat(), size.toFloat()), radius, radius, paint)
            paint.color = accent
            canvas.drawCircle(size * 0.18f, size * 0.18f, size * 0.04f, paint)
            canvas.drawCircle(size * 0.82f, size * 0.82f, size * 0.04f, paint)
        }
        val scale = if (style == "outline") 0.78f else 0.72f
        val target = (size * scale).toInt().coerceAtLeast(1)
        val src = android.graphics.Rect((bitmap.width - target) / 2, (bitmap.height - target) / 2, (bitmap.width - target) / 2 + target, (bitmap.height - target) / 2 + target)
        val dst = android.graphics.RectF((size - target) / 2f, (size - target) / 2f, (size + target) / 2f, (size + target) / 2f)
        if (style == "themed") {
            // Draw the bitmap normally on the accent tile: SRC_ATOP would tint the
            // whole opaque icon square and hide the glyph.
            canvas.drawBitmap(bitmap, src, dst, paint)
        } else if (style == "outline") {
            paint.colorFilter = android.graphics.PorterDuffColorFilter(0xFFFFFFFF.toInt(), android.graphics.PorterDuff.Mode.SRC_IN)
            canvas.drawBitmap(bitmap, src, dst, paint)
            paint.colorFilter = null
            paint.style = android.graphics.Paint.Style.STROKE
            paint.color = accent
            paint.strokeWidth = (size * 0.03f).coerceAtLeast(1f)
            canvas.drawRoundRect(android.graphics.RectF(1f, 1f, size.toFloat() - 1f, size.toFloat() - 1f), radius, radius, paint)
        } else {
            canvas.drawBitmap(bitmap, src, dst, paint)
        }
        return out
    }
    private fun key(packageName: String, userSerialNumber: Long, sizePx: Int, iconOverrideId: String? = null): String =
        if (iconOverrideId == null) {
            "$packageName|$userSerialNumber|$sizePx|$iconStyleKey"
        } else {
            "$packageName|$userSerialNumber|$sizePx|$iconOverrideId|$iconStyleKey"
        }

    fun getIfCached(
        packageName: String,
        userSerialNumber: Long,
        sizePx: Int,
        iconOverrideId: String? = null,
    ): ImageBitmap? = cache[key(packageName, userSerialNumber, sizePx, iconOverrideId)]

    /**
     * Renders the icon the user picked. Returns null when it cannot be drawn (pack uninstalled,
     * drawable renamed), so the caller falls back to the default icon.
     */
    private fun renderOverride(
        override: AppIconOverride,
        launcherApps: LauncherApps,
        packageName: String,
        activityClassName: String?,
        userHandle: UserHandle,
        sizePx: Int,
        densityDpi: Int,
        packageManager: PackageManager?,
    ): ImageBitmap? = runCatching {
        when (override) {
            is AppIconOverride.Outline ->
                renderOutlineGlyphBitmap(override.glyph, sizePx).asImageBitmap()
            is AppIconOverride.Pack -> {
                val pm = packageManager ?: return@runCatching null
                IconPackManager.loadPackDrawable(pm, override.packPackage, override.drawableName, densityDpi)
                    ?.toBitmap(width = sizePx, height = sizePx)
                    ?.asImageBitmap()
            }
            AppIconOverride.Original -> {
                val activities = launcherApps.getActivityList(packageName, userHandle)
                val target = activities.firstOrNull {
                    activityClassName == null || it.componentName.className == activityClassName
                } ?: activities.firstOrNull() ?: return@runCatching null
                // With an icon pack AppIcon overlays its own profile badge.
                val usesPackBadge = builtInOutlineEnabled || activeIconPack != null
                (if (usesPackBadge) target.getIcon(densityDpi) else target.getBadgedIcon(densityDpi))
                    .toBitmap(width = sizePx, height = sizePx)
                    .asImageBitmap()
            }
        }
    }.getOrNull()

    private fun loadFromIconPack(
        packageName: String,
        activityClassName: String?,
        sizePx: Int,
        densityDpi: Int,
    ): ImageBitmap? {
        val pack = activeIconPack ?: return null
        val rawDrawable = pack.resolveDrawable(packageName, activityClassName, densityDpi) ?: return null
        // Profile badges are overlaid by AppIcon so every icon pack gets the same monochrome badge.
        return runCatching {
            rawDrawable.toBitmap(width = sizePx, height = sizePx).asImageBitmap()
        }.getOrNull()
    }

    suspend fun loadIcon(
        launcherApps: LauncherApps,
        packageName: String,
        activityClassName: String?,
        userHandle: UserHandle,
        userSerialNumber: Long,
        sizePx: Int,
        densityDpi: Int,
        packageManager: PackageManager? = null,
        appLabel: String? = null,
        iconOverrideId: String? = null,
    ): ImageBitmap? {
        val override = AppIconOverride.parse(iconOverrideId)
        if (override != null) {
            val overrideKey = key(packageName, userSerialNumber, sizePx, override.id)
            cache[overrideKey]?.let { return it }
            val startGen = packGeneration
            val rendered = withContext(Dispatchers.IO) {
                renderOverride(
                    override = override,
                    launcherApps = launcherApps,
                    packageName = packageName,
                    activityClassName = activityClassName,
                    userHandle = userHandle,
                    sizePx = sizePx,
                    densityDpi = densityDpi,
                    packageManager = packageManager,
                )
            }
            if (rendered != null) {
                val styledOverride = styled(rendered)
                if (packGeneration == startGen) cache.put(overrideKey, styledOverride)
                return styledOverride
            }
        }

        val cacheKey = key(packageName, userSerialNumber, sizePx)
        cache[cacheKey]?.let { return it }

        val startGen = packGeneration
        val useOutline = builtInOutlineEnabled
        val bitmap = withContext(Dispatchers.IO) {
            if (useOutline) {
                renderBuiltInOutlineIcon(
                    packageName = packageName,
                    appLabel = appLabel,
                    fallbackDrawableProvider = {
                        try {
                            val activities = launcherApps.getActivityList(packageName, userHandle)
                            val target = activities.firstOrNull {
                                activityClassName == null || it.componentName.className == activityClassName
                            } ?: activities.firstOrNull()
                            target?.getIcon(densityDpi)
                        } catch (_: Exception) {
                            null
                        }
                    },
                    sizePx = sizePx,
                )
            } else {
                loadFromIconPack(
                    packageName = packageName,
                    activityClassName = activityClassName,
                    sizePx = sizePx,
                    densityDpi = densityDpi,
                ) ?: try {
                    val activities = launcherApps.getActivityList(packageName, userHandle)
                    val target = activities.firstOrNull {
                        activityClassName == null || it.componentName.className == activityClassName
                    } ?: activities.firstOrNull() ?: return@withContext null
                    (if (activeIconPack != null) target.getIcon(densityDpi) else target.getBadgedIcon(densityDpi))
                        .toBitmap(width = sizePx, height = sizePx)
                        .asImageBitmap()
                } catch (_: Exception) {
                    null
                }
            }
        } ?: return null

        val styled = styled(bitmap)
        if (packGeneration == startGen) {
            cache.put(cacheKey, styled)
        }
        return styled
    }

    suspend fun prewarmAll(
        launcherApps: LauncherApps,
        apps: List<AppInfo>,
        sizePx: Int,
        densityDpi: Int,
        packageManager: PackageManager? = null,
    ) = withContext(Dispatchers.IO) {
        if (apps.isEmpty() || sizePx <= 0) return@withContext
        val startGen = packGeneration
        val useOutline = builtInOutlineEnabled
        // Apps with a picked icon are drawn on demand by AppIcon.
        val uncachedByUser = apps
            .filter { it.iconOverrideId == null && getIfCached(it.packageName, it.userSerialNumber, sizePx) == null }
            .groupBy { it.userHandle }

        prewarmLoop@ for ((userHandle, userApps) in uncachedByUser) {
            if (packGeneration != startGen || !shouldContinuePrewarm(cache.size())) break@prewarmLoop
            var exactMap: HashMap<Pair<String, String>, LauncherActivityInfo>? = null
            var pkgFallbackMap: HashMap<String, LauncherActivityInfo>? = null
            var ipcLoaded = false

            for (app in userApps) {
                if (packGeneration != startGen || !shouldContinuePrewarm(cache.size())) break@prewarmLoop
                val cacheKey = key(app.packageName, app.userSerialNumber, sizePx)
                if (cache[cacheKey] != null) continue

                if (useOutline) {
                    val directGlyph = resolveOutlineGlyph(app.packageName, app.systemLabel)
                    if (directGlyph != null) {
                        val rendered = renderBuiltInOutlineIcon(
                            packageName = app.packageName,
                            appLabel = app.systemLabel,
                            fallbackDrawableProvider = { null },
                            sizePx = sizePx,
                        )
                        if (rendered != null && packGeneration == startGen) {
                            val styledRendered = styled(rendered)
                            if (!shouldContinuePrewarm(cache.size(), iconBitmapSizeKb(styledRendered))) {
                                break@prewarmLoop
                            }
                            cache.put(cacheKey, styledRendered)
                        }
                        yield()
                        continue
                    }
                } else {
                    val themed = loadFromIconPack(
                        packageName = app.packageName,
                        activityClassName = app.activityClassName,
                        sizePx = sizePx,
                        densityDpi = densityDpi,
                    )
                    if (themed != null) {
                        if (packGeneration == startGen) {
                            val styledThemed = styled(themed)
                            if (!shouldContinuePrewarm(cache.size(), iconBitmapSizeKb(styledThemed))) {
                                break@prewarmLoop
                            }
                            cache.put(cacheKey, styledThemed)
                        }
                        yield()
                        continue
                    }
                }

                if (!ipcLoaded) {
                    ipcLoaded = true
                    val activities = try {
                        launcherApps.getActivityList(null, userHandle)
                    } catch (_: Exception) {
                        emptyList()
                    }
                    exactMap = HashMap(activities.size)
                    pkgFallbackMap = HashMap(activities.size)
                    for (activity in activities) {
                        val pkg = activity.componentName.packageName
                        exactMap[pkg to activity.componentName.className] = activity
                        pkgFallbackMap.putIfAbsent(pkg, activity)
                    }
                }

                val target = app.activityClassName?.let { exactMap?.get(app.packageName to it) }
                    ?: pkgFallbackMap?.get(app.packageName)
                    ?: continue
                try {
                    val bitmap = if (useOutline) {
                        renderBuiltInOutlineIcon(
                            packageName = app.packageName,
                            appLabel = app.systemLabel,
                            fallbackDrawableProvider = { target.getIcon(densityDpi) },
                            sizePx = sizePx,
                        )
                    } else {
                        (if (activeIconPack != null) target.getIcon(densityDpi) else target.getBadgedIcon(densityDpi))
                            .toBitmap(width = sizePx, height = sizePx)
                            .asImageBitmap()
                    }
                    if (bitmap != null && packGeneration == startGen) {
                        val styledBitmap = styled(bitmap)
                        if (!shouldContinuePrewarm(cache.size(), iconBitmapSizeKb(styledBitmap))) {
                            break@prewarmLoop
                        }
                        cache.put(cacheKey, styledBitmap)
                    }
                } catch (_: Exception) {
                    // Skip broken icon
                }
                yield()
            }
        }
    }

    internal fun putForTest(
        packageName: String,
        userSerialNumber: Long,
        sizePx: Int,
        bitmap: ImageBitmap,
    ) {
        cache.put(key(packageName, userSerialNumber, sizePx), bitmap)
    }

    fun evict(packageName: String, userSerialNumber: Long? = null) {
        val prefix = if (userSerialNumber != null) {
            "$packageName|$userSerialNumber|"
        } else {
            "$packageName|"
        }
        cache.snapshot().keys
            .filter { it.startsWith(prefix) }
            .forEach { cache.remove(it) }
    }

    @Suppress("DEPRECATION")
    fun trimMemory(level: Int) {
        when {
            level >= ComponentCallbacks2.TRIM_MEMORY_MODERATE -> cache.evictAll()
            level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW -> cache.trimToSize(0)
            else -> cache.trimToSize(MAX_SIZE_KB / 2)
        }
    }

    fun clear() {
        packGeneration++
        _iconGeneration.value = packGeneration
        cache.evictAll()
    }

    fun sizeKb(): Int = cache.size()
}
