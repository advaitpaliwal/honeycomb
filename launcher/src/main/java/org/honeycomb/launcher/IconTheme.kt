package org.honeycomb.launcher

import android.Manifest
import android.content.ComponentName
import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Resources
import android.database.Cursor
import android.database.MatrixCursor
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.util.DisplayMetrics
import androidx.compose.ui.graphics.toArgb
import org.honeycomb.launcher.design.Native
import org.xml.sax.Attributes
import org.xml.sax.helpers.DefaultHandler
import org.xmlpull.v1.XmlPullParser
import java.io.InputStream
import java.util.Calendar
import javax.xml.parsers.SAXParserFactory
import kotlin.math.abs
import kotlin.math.roundToInt

/** Metadata for a discovered third-party Android icon pack. */
data class IconPackInfo(
    val packageName: String,
    val label: String,
)

/** Parsed contents of an Android icon pack's `appfilter.xml`. */
data class AppFilterData(
    /** Exact normalized `pkg/full.ClassName` -> drawable resource name. */
    val componentDrawables: Map<String, String> = emptyMap(),
    /** Fallback `pkg` -> first declared drawable resource name when exact activity differs. */
    val packageDrawables: Map<String, String> = emptyMap(),
    /** Exact normalized `pkg/full.ClassName` -> dynamic calendar drawable prefix (e.g. `calendar_`). */
    val calendarPrefixes: Map<String, String> = emptyMap(),
    val iconBacks: List<String> = emptyList(),
    val iconMasks: List<String> = emptyList(),
    val iconUpons: List<String> = emptyList(),
    val scale: Float = 1f,
) {
    val hasFallbackTemplate: Boolean
        get() = iconBacks.isNotEmpty() || iconMasks.isNotEmpty() || iconUpons.isNotEmpty() || scale != 1f
}

/**
 * Normalizes a `ComponentInfo{pkg/cls}` string from `appfilter.xml` into `(pkg, pkg/fullClassName)`.
 * Handles both fully qualified (`com.foo/com.foo.Main`) and shorthand (`com.foo/.Main`) forms.
 */
internal fun parseComponentInfo(raw: String?): Pair<String, String>? {
    if (raw.isNullOrBlank()) return null
    val inner = raw.trim().removePrefix("ComponentInfo{").removeSuffix("}").trim()
    val slash = inner.indexOf('/')
    if (slash <= 0 || slash >= inner.lastIndex) return null
    val pkg = inner.substring(0, slash).trim()
    val rawCls = inner.substring(slash + 1).trim()
    if (pkg.isEmpty() || rawCls.isEmpty()) return null
    val fullCls = when {
        rawCls.startsWith(".") -> "$pkg$rawCls"
        '.' !in rawCls -> "$pkg.$rawCls"
        else -> rawCls
    }
    return pkg to "$pkg/$fullCls"
}

/** Parses standard ADW / Nova / Apex / Lawnchair `appfilter.xml` into [AppFilterData]. */
internal fun parseAppFilterXml(parser: XmlPullParser): AppFilterData {
    val componentDrawables = LinkedHashMap<String, String>()
    val packageDrawables = LinkedHashMap<String, String>()
    val calendarPrefixes = LinkedHashMap<String, String>()
    val iconBacks = ArrayList<String>()
    val iconMasks = ArrayList<String>()
    val iconUpons = ArrayList<String>()
    var scale = 1f

    var event = parser.eventType
    while (event != XmlPullParser.END_DOCUMENT) {
        if (event == XmlPullParser.START_TAG) {
            when (parser.name?.lowercase()) {
                "item" -> {
                    val comp = parser.getAttributeValue(null, "component")
                    val drawable = parser.getAttributeValue(null, "drawable")?.trim()
                    val parsed = parseComponentInfo(comp)
                    if (parsed != null && !drawable.isNullOrEmpty()) {
                        val (pkg, normalized) = parsed
                        componentDrawables[normalized] = drawable
                        packageDrawables.putIfAbsent(pkg, drawable)
                    }
                }
                "calendar" -> {
                    val comp = parser.getAttributeValue(null, "component")
                    val prefix = parser.getAttributeValue(null, "prefix")?.trim()
                    val parsed = parseComponentInfo(comp)
                    if (parsed != null && !prefix.isNullOrEmpty()) {
                        calendarPrefixes[parsed.second] = prefix
                    }
                }
                "iconback" -> {
                    for (i in 0 until parser.attributeCount) {
                        val v = parser.getAttributeValue(i)?.trim()
                        if (!v.isNullOrEmpty()) iconBacks.add(v)
                    }
                }
                "iconmask" -> {
                    for (i in 0 until parser.attributeCount) {
                        val v = parser.getAttributeValue(i)?.trim()
                        if (!v.isNullOrEmpty()) iconMasks.add(v)
                    }
                }
                "iconupon" -> {
                    for (i in 0 until parser.attributeCount) {
                        val v = parser.getAttributeValue(i)?.trim()
                        if (!v.isNullOrEmpty()) iconUpons.add(v)
                    }
                }
                "scale" -> {
                    val rawFactor = parser.getAttributeValue(null, "factor")?.toFloatOrNull()
                    if (rawFactor != null && rawFactor in 0.25f..1.5f) {
                        scale = rawFactor
                    }
                }
            }
        }
        event = parser.next()
    }

    return AppFilterData(
        componentDrawables = componentDrawables,
        packageDrawables = packageDrawables,
        calendarPrefixes = calendarPrefixes,
        iconBacks = iconBacks,
        iconMasks = iconMasks,
        iconUpons = iconUpons,
        scale = scale,
    )
}

/** Helper to parse an `appfilter.xml` [InputStream] (from `assets/appfilter.xml` or JVM unit tests). */
internal fun parseAppFilterStream(stream: InputStream): AppFilterData {
    val componentDrawables = LinkedHashMap<String, String>()
    val packageDrawables = LinkedHashMap<String, String>()
    val calendarPrefixes = LinkedHashMap<String, String>()
    val iconBacks = ArrayList<String>()
    val iconMasks = ArrayList<String>()
    val iconUpons = ArrayList<String>()
    var scale = 1f

    val factory = SAXParserFactory.newInstance().apply { isNamespaceAware = false }
    factory.newSAXParser().parse(
        stream,
        object : DefaultHandler() {
            override fun startElement(uri: String?, localName: String?, qName: String?, attrs: Attributes?) {
                val tag = (qName ?: localName)?.lowercase() ?: return
                val a = attrs ?: return
                when (tag) {
                    "item" -> {
                        val comp = a.getValue("component")
                        val drawable = a.getValue("drawable")?.trim()
                        val parsed = parseComponentInfo(comp)
                        if (parsed != null && !drawable.isNullOrEmpty()) {
                            componentDrawables[parsed.second] = drawable
                            packageDrawables.putIfAbsent(parsed.first, drawable)
                        }
                    }
                    "calendar" -> {
                        val comp = a.getValue("component")
                        val prefix = a.getValue("prefix")?.trim()
                        val parsed = parseComponentInfo(comp)
                        if (parsed != null && !prefix.isNullOrEmpty()) {
                            calendarPrefixes[parsed.second] = prefix
                        }
                    }
                    "iconback" -> for (i in 0 until a.length) a.getValue(i)?.trim()?.takeIf { it.isNotEmpty() }?.let(iconBacks::add)
                    "iconmask" -> for (i in 0 until a.length) a.getValue(i)?.trim()?.takeIf { it.isNotEmpty() }?.let(iconMasks::add)
                    "iconupon" -> for (i in 0 until a.length) a.getValue(i)?.trim()?.takeIf { it.isNotEmpty() }?.let(iconUpons::add)
                    "scale" -> {
                        val f = a.getValue("factor")?.toFloatOrNull()
                        if (f != null && f in 0.25f..1.5f) scale = f
                    }
                }
            }
        },
    )

    return AppFilterData(
        componentDrawables = componentDrawables,
        packageDrawables = packageDrawables,
        calendarPrefixes = calendarPrefixes,
        iconBacks = iconBacks,
        iconMasks = iconMasks,
        iconUpons = iconUpons,
        scale = scale,
    )
}

/** Loaded third-party icon pack with cached [AppFilterData] and drawable resolution. */
class LoadedIconPack internal constructor(
    val packageName: String,
    private val res: Resources,
    val filter: AppFilterData,
) {
    private fun loadPackDrawable(drawableName: String?): Drawable? {
        if (drawableName.isNullOrBlank()) return null
        val id = res.getIdentifier(drawableName, "drawable", packageName)
        if (id == 0) return null
        return runCatching {
            res.getDrawableForDensity(id, DisplayMetrics.DENSITY_XXXHIGH, null) ?: res.getDrawable(id, null)
        }.getOrNull()
    }

    private fun pickTemplate(list: List<String>, seed: Int): Drawable? {
        if (list.isEmpty()) return null
        val idx = abs(seed) % list.size
        return loadPackDrawable(list[idx])
    }

    /**
     * Resolves [component]'s icon from this pack, or composites unthemed fallback (`iconback` / `iconmask` /
     * `iconupon` / `scale`) around [fallbackIcon]. Returns null if the pack neither maps nor templates this app.
     */
    fun resolveIcon(component: ComponentName, fallbackIcon: Drawable, px: Int): Drawable? {
        val fullCls = if (component.className.startsWith(".")) {
            "${component.packageName}${component.className}"
        } else {
            component.className
        }
        val exactKey = "${component.packageName}/$fullCls"

        // 1. Dynamic calendar icon (<calendar prefix="calendar_"/> -> calendar_<day>)
        filter.calendarPrefixes[exactKey]?.let { prefix ->
            val day = Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
            loadPackDrawable("$prefix$day")?.let { return it }
        }

        // 2. Exact ComponentInfo match, then package-level match
        val mappedName = filter.componentDrawables[exactKey] ?: filter.packageDrawables[component.packageName]
        loadPackDrawable(mappedName)?.let { return it }

        // 3. Unthemed fallback template compositing (iconback + scaled/masked icon + iconupon)
        if (!filter.hasFallbackTemplate) return null
        val seed = exactKey.hashCode()
        val back = pickTemplate(filter.iconBacks, seed)
        val mask = pickTemplate(filter.iconMasks, seed)
        val upon = pickTemplate(filter.iconUpons, seed)
        if (back == null && mask == null && upon == null) return null

        val out = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        back?.let {
            it.setBounds(0, 0, px, px)
            it.draw(canvas)
        }

        val effectiveScale = if (filter.scale in 0.25f..1.25f) filter.scale else 0.78f
        val targetSize = (px * effectiveScale).roundToInt().coerceIn(1, px)
        val offset = (px - targetSize) / 2

        val iconLayer = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        val iconCanvas = Canvas(iconLayer)
        fallbackIcon.mutate().let { d ->
            d.setBounds(offset, offset, offset + targetSize, offset + targetSize)
            d.draw(iconCanvas)
        }

        if (mask != null) {
            val maskBmp = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
            val maskCanvas = Canvas(maskBmp)
            mask.setBounds(0, 0, px, px)
            mask.draw(maskCanvas)
            val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT)
            }
            iconCanvas.drawBitmap(maskBmp, 0f, 0f, maskPaint)
            maskBmp.recycle()
        }

        canvas.drawBitmap(iconLayer, 0f, 0f, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        iconLayer.recycle()

        upon?.let {
            it.setBounds(0, 0, px, px)
            it.draw(canvas)
        }

        return BitmapDrawable(res, out)
    }
}

/**
 * Honeycomb's icon styling engine:
 *  - **Default**: full-colour native app icons.
 *  - **Themed icons**: wallpaper-tinted Material You monochrome icons (synced with Android Settings > Wallpaper & style
 *    via [IconThemeProvider]).
 *  - **Third-party icon packs**: standard ADW / Nova / Apex / Lawnchair icon packs (`appfilter.xml` + unthemed
 *    `iconback` / `iconmask` / `iconupon` / `scale` fallback).
 */
object IconTheme {
    private const val PREFS = "icon_theme"
    private const val KEY = "themed"
    private const val KEY_PACK = "icon_pack"

    private val ICON_PACK_ACTIONS = listOf(
        "org.adw.launcher.THEMES",
        "com.novalauncher.THEME",
        "com.anddoes.launcher.THEME",
        "com.gau.go.launcherex.theme",
        "com.teslacoilsw.launcher.THEME",
        "com.fede.launcher.THEME_ICONPACK",
    )

    @Volatile
    private var cachedPack: LoadedIconPack? = null

    fun clearCache() {
        cachedPack = null
    }

    fun themed(ctx: Context): Boolean = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY, false)

    fun setThemed(ctx: Context, on: Boolean) {
        val edit = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY, on)
        if (on) edit.remove(KEY_PACK)
        edit.apply()
        clearCache()
        AppCache.refresh()
    }

    /** Active third-party icon pack package name, or null when using Default or Themed icons. */
    fun iconPack(ctx: Context): String? =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_PACK, null)?.takeIf { it.isNotBlank() }

    /** Activates [packageName] as the icon pack (or clears it when null) and reloads every app icon. */
    fun setIconPack(ctx: Context, packageName: String?) {
        val edit = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
        if (packageName.isNullOrBlank()) {
            edit.remove(KEY_PACK)
        } else {
            edit.putString(KEY_PACK, packageName).putBoolean(KEY, false)
        }
        edit.apply()
        clearCache()
        AppCache.refresh()
    }

    /** Human-readable summary of the active icon style for Honeycomb Settings. */
    fun summary(ctx: Context): String {
        val packPkg = iconPack(ctx)
        if (packPkg != null) {
            val label = runCatching {
                val ai = ctx.packageManager.getApplicationInfo(packPkg, 0)
                ctx.packageManager.getApplicationLabel(ai).toString()
            }.getOrNull()
            if (!label.isNullOrBlank()) return label
        }
        return if (themed(ctx)) "Themed icons" else "Default"
    }

    /** Discovers all installed standard Android icon packs on this device, sorted alphabetically. */
    fun installedPacks(ctx: Context): List<IconPackInfo> {
        val pm = ctx.packageManager
        val found = LinkedHashMap<String, IconPackInfo>()
        for (action in ICON_PACK_ACTIONS) {
            val matches = runCatching {
                pm.queryIntentActivities(Intent(action), PackageManager.GET_META_DATA)
            }.getOrDefault(emptyList())
            for (ri in matches) {
                val pkg = ri.activityInfo?.packageName ?: continue
                if (pkg == ctx.packageName || pkg in found) continue
                val label = runCatching {
                    val ai = pm.getApplicationInfo(pkg, 0)
                    pm.getApplicationLabel(ai).toString()
                }.getOrElse { ri.loadLabel(pm).toString() }
                found[pkg] = IconPackInfo(pkg, label)
            }
        }
        return found.values.sortedBy { it.label.lowercase() }
    }

    /** Loads and caches the currently selected icon pack, or null if none is active or the pack was uninstalled. */
    fun loadActivePack(ctx: Context): LoadedIconPack? {
        val pkg = iconPack(ctx) ?: return null
        cachedPack?.takeIf { it.packageName == pkg }?.let { return it }
        val loaded = loadPack(ctx, pkg)
        if (loaded == null) {
            // Pack was uninstalled or invalid -> fail gracefully to stock icons
            cachedPack = null
            return null
        }
        cachedPack = loaded
        return loaded
    }

    internal fun loadPack(ctx: Context, packageName: String): LoadedIconPack? = runCatching {
        val res = ctx.packageManager.getResourcesForApplication(packageName)
        val xmlId = res.getIdentifier("appfilter", "xml", packageName)
        val filter = if (xmlId != 0) {
            res.getXml(xmlId).use { parser -> parseAppFilterXml(parser) }
        } else {
            res.assets.open("appfilter.xml").use { stream -> parseAppFilterStream(stream) }
        }
        LoadedIconPack(packageName, res, filter)
    }.getOrNull()

    /** A themed icon's two colours, from the phone's scheme. */
    class Colours(val background: Int, val glyph: Int)

    /** The themed colours when the switch is on (and no icon pack is active), else null (full-colour icons). */
    fun colours(ctx: Context): Colours? = if (iconPack(ctx) != null || !themed(ctx)) null else Native.scheme(ctx).let {
        Colours(it.secondaryContainer.toArgb(), it.onSecondaryContainer.toArgb())
    }
}

/**
 * The provider Wallpaper & style talks to (see [IconTheme]): `content://<package>.grid_control/icon_themed`, one row with
 * `boolean_value` 1 or 0; an update with `boolean_value` sets it. Only a caller holding BIND_WALLPAPER (the system's
 * wallpaper and style app) may read or write it, as Launcher3 and Lawnchair require.
 */
class IconThemeProvider : ContentProvider() {
    override fun onCreate() = true

    private fun allowed(): Boolean = context?.checkCallingPermission(Manifest.permission.BIND_WALLPAPER) == PackageManager.PERMISSION_GRANTED

    private fun themedPath(uri: Uri) = uri.pathSegments.firstOrNull() == ICON_THEMED

    override fun query(uri: Uri, projection: Array<out String>?, selection: String?, selectionArgs: Array<out String>?, sortOrder: String?): Cursor? {
        if (!allowed()) throw SecurityException("requires ${Manifest.permission.BIND_WALLPAPER}")
        if (!themedPath(uri)) return null
        return MatrixCursor(arrayOf(BOOLEAN_VALUE)).apply { addRow(arrayOf(if (IconTheme.themed(context!!)) 1 else 0)) }
    }

    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int {
        if (!allowed()) throw SecurityException("requires ${Manifest.permission.BIND_WALLPAPER}")
        if (!themedPath(uri) || values?.containsKey(BOOLEAN_VALUE) != true) return 0
        IconTheme.setThemed(context!!, values.getAsBoolean(BOOLEAN_VALUE) == true)
        context!!.contentResolver.notifyChange(uri, null)
        return 1
    }

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null.also { update(uri, values, null, null) }
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?) = 0
    override fun getType(uri: Uri) = "vnd.android.cursor.dir/launcher_grid"

    companion object {
        const val ICON_THEMED = "icon_themed"
        const val BOOLEAN_VALUE = "boolean_value"
    }
}
