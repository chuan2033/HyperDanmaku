package com.chuanyi.hyperdanmaku.hook

import android.annotation.SuppressLint
import android.app.Notification
import android.app.Service
import android.content.SharedPreferences
import android.content.res.Configuration
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.os.Handler
import android.service.notification.StatusBarNotification
import android.text.InputFilter
import android.text.Layout
import android.text.Spanned
import android.text.TextPaint
import android.text.TextUtils
import android.view.View
import android.widget.TextView
import com.chuanyi.hyperdanmaku.config.extraApps
import com.chuanyi.hyperdanmaku.config.fullText
import com.chuanyi.hyperdanmaku.config.limitLength
import com.chuanyi.hyperdanmaku.config.maxLandscape
import com.chuanyi.hyperdanmaku.config.maxPortrait
import com.chuanyi.hyperdanmaku.config.steadySpeed
import io.github.libxposed.api.XposedInterface.Chain
import io.github.libxposed.api.XposedInterface.Hooker
import java.lang.reflect.Executable
import java.lang.reflect.Field
import java.lang.reflect.Method
import kotlin.math.ceil
import kotlin.math.max

internal class HookSpec(val id: String, val target: Executable, val hooker: Hooker)

/** Hooks for com.xiaomi.barrage, written against version 3.0.0.260609. */
@SuppressLint("PrivateApi")
internal class BarrageHooks(
    loader: ClassLoader,
    private val prefs: SharedPreferences,
    private val onError: (Throwable) -> Unit,
) {
    private val windowUtils = loader.loadClass("com.xiaomi.barrage.utils.BarrageWindowUtils")
    private val showManager = loader.loadClass("com.xiaomi.barrage.manager.BarrageShowManager")
    private val barrageView = loader.loadClass("com.xiaomi.barrage.controller.IBarrageView")
    private val barrage = loader.loadClass("com.xiaomi.barrage.danmu.model.BaseBarrage")
    private val duration = loader.loadClass("com.xiaomi.barrage.danmu.model.Duration")
    private val factory = loader.loadClass("com.xiaomi.barrage.danmu.model.android.DanmuFactory")
    private val danmuContext = loader.loadClass("com.xiaomi.barrage.danmu.model.android.DanmuContext")
    private val textStuffer = loader.loadClass("com.xiaomi.barrage.danmu.model.android.SpannedCacheStuffer")
    private val preferences = loader.loadClass("com.xiaomi.barrage.settings.BarrageSettingsPreferences")
    private val monitorService = loader.loadClass("com.xiaomi.barrage.service.NotificationMonitorService")

    private val createSpannable = windowUtils.method("createSpannable", Drawable::class.java, String::class.java)
    private val cutWeChatMsg = windowUtils.method("cutWeChatMsg", String::class.java)
    private val windowOrientation = windowUtils.field("currentOrientation")
    private val windowPreferences = windowUtils.field("mPreferences")
    private val windowContext = windowUtils.field("mBarrageContext")
    private val windowMessageView = windowUtils.field("messageView")

    private val managerView = showManager.field("mDanmuView")
    private val addDanmaku = barrageView.method("addDanmaku", barrage)
    private val getCurrentTime = barrageView.method("getCurrentTime")
    private val isPaused = barrageView.method("isPaused")
    private val resume = barrageView.method("resume")
    private val drawHandler = loader.loadClass("com.xiaomi.barrage.ui.widget.BarrageView").field("handler")
    private val getRowNumberIndex = preferences.method("getRowNumberIndex")

    private val barrageText = barrage.field("text")
    private val barrageMsg = barrage.field("barrageMsg")
    private val barrageDrawable = barrage.field("barrageDrawable")
    private val barrageTextSize = barrage.field("textSize")
    private val barragePaintWidth = barrage.field("paintWidth")
    private val barragePaddingLeft = barrage.field("paddingleft")
    private val barragePaddingRight = barrage.field("paddingright")
    private val barragePaddingTop = barrage.field("paddingtop")
    private val barragePaddingBottom = barrage.field("paddingbottom")
    private val getDuration = barrage.method("getDuration")
    private val setDuration = barrage.method("setDuration", duration)
    private val setTime = barrage.method("setTime", Long::class.java)

    private val newDuration = duration.getDeclaredConstructor(Long::class.java).apply { isAccessible = true }
    private val durationValue = duration.field("value")
    private val contextFactory = danmuContext.field("mDanmuFactory")
    private val longestDuration = factory.field("MAX_Duration_Special_Danmaku")
    private val updateMaxDuration = factory.method("updateMaxDanmakuDuration")

    private val supportedPackages = monitorService.field("mBarragePackageList")

    private class Source(val window: Any, val notification: StatusBarNotification)

    /** Notification being turned into a danmaku on the current thread. */
    private val source = ThreadLocal<Source>()
    private val lanes = LaneScheduler(MIN_SPACING_MS)
    /** Incremented whenever the stock app removes all danmaku. */
    @Volatile private var generation = 0

    fun specs(): List<HookSpec> = listOf(
        HookSpec(
            "notification",
            windowUtils.method("addBarrageNotification", StatusBarNotification::class.java, Boolean::class.java),
            ::onAddNotification,
        ),
        HookSpec("enqueue", showManager.method("addDanmu", barrage), ::onEnqueue),
        HookSpec(
            "measure",
            textStuffer.method("measure", barrage, TextPaint::class.java, Boolean::class.java),
            ::onMeasure,
        ),
        HookSpec("clear", windowUtils.method("removeBarrgaeOnScreen"), ::onClear),
        HookSpec("pause", windowUtils.method("pauseDrawBarrage"), ::onClear),
        HookSpec("reply", windowUtils.method("showReplyWindow", barrage), ::onShowReply),
        HookSpec(
            "filter",
            monitorService.method("filterNotification", StatusBarNotification::class.java),
            ::onFilter,
        ),
    )

    private fun onAddNotification(chain: Chain): Any? {
        source.set(Source(chain.thisObject, chain.getArg(0) as StatusBarNotification))
        try {
            return chain.proceed()
        } finally {
            source.remove()
        }
    }

    /** Runs inside addBarrageNotification, right after the stock code cut the text. */
    private fun onEnqueue(chain: Chain): Any? {
        // No source means the settings preview, which should keep its stock behavior.
        val source = source.get() ?: return chain.proceed()
        val danmaku = chain.getArg(0)
        if (prefs.fullText) restoreText(source, danmaku)
        if (!prefs.steadySpeed) return chain.proceed()

        val view = managerView.get(chain.thisObject) ?: return chain.proceed()
        val handler = drawHandler.get(view) as? Handler ?: return chain.proceed()
        val current = generation
        postAfterClear(handler) {
            if (current != generation) return@postAfterClear
            schedule(source.window, view, danmaku)
            addDanmaku.invoke(view, danmaku)
            // Comes after any resume the stock app has requested, so it is rarely needed.
            handler.post {
                guarded { if (current == generation && isPaused.invoke(view) as Boolean) resume.invoke(view) }
            }
        }
        return null
    }

    /**
     * When the last danmaku leaves, the stock app asks the draw thread to pause and clear the screen.
     * A danmaku added before that request is handled gets lost. Nothing is being drawn while the draw
     * thread runs [block], so no new request can show up between the check and the block.
     */
    private fun postAfterClear(handler: Handler, block: () -> Unit) {
        handler.post {
            guarded { if (handler.hasMessages(MSG_CLEAR_ON_SCREEN)) postAfterClear(handler, block) else block() }
        }
    }

    /** Code posted to the app's own threads is not protected by the framework. */
    private inline fun guarded(block: () -> Unit) {
        try {
            block()
        } catch (t: Throwable) {
            onError(t)
        }
    }

    private fun restoreText(source: Source, danmaku: Any) {
        val extras = source.notification.notification.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString() ?: return
        var content = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString() ?: return
        if (source.notification.packageName == WECHAT) {
            content = cutWeChatMsg.invoke(source.window, content) as String
        }
        val limit = when {
            !prefs.limitLength -> 0
            isLandscape(source.window) -> prefs.maxLandscape
            else -> prefs.maxPortrait
        }
        val message = formatMessage(title, content, limit)
        val spannable = createSpannable.invoke(source.window, barrageDrawable.get(danmaku), message)
        barrageText.set(danmaku, spannable)
        barrageMsg.set(danmaku, message)
    }

    /**
     * The stock app gives every danmaku the same time on screen, so longer ones move faster. Derive
     * the speed from a danmaku of the stock maximum length and stretch the duration to match.
     */
    private fun schedule(window: Any, view: Any, danmaku: Any) {
        val textSize = barrageTextSize.getFloat(danmaku)
        val padding = barragePaddingLeft.getInt(danmaku) + barragePaddingRight.getInt(danmaku)
        val text = barrageText.get(danmaku) as CharSequence
        val paint = TextPaint(TextPaint.ANTI_ALIAS_FLAG).apply { this.textSize = textSize }
        val width = max(Layout.getDesiredWidth(text, paint), drawnWidth(text, textSize, paint)) + padding

        val viewWidth = (view as View).width.takeIf { it > 0 } ?: view.resources.displayMetrics.widthPixels
        val stockLength = if (isLandscape(window)) STOCK_MAX_LANDSCAPE else STOCK_MAX_PORTRAIT
        val stockWidth = textSize * stockLength + padding
        val pixelsPerMs = (viewWidth + stockWidth) / (getDuration.invoke(danmaku) as Long)

        val time = newDuration.newInstance(ceil((viewWidth + width) / pixelsPerMs).toLong())
        setDuration.invoke(danmaku, time)
        keepRendering(window, time)

        val rowHeight = textSize + barragePaddingTop.getInt(danmaku) + barragePaddingBottom.getInt(danmaku)
        val visibleRows = (view.height / rowHeight).toInt().coerceAtLeast(1)
        val rows = getRowNumberIndex.invoke(windowPreferences.get(window)) as Int + 1
        val gap = GAP_DP * view.resources.displayMetrics.density
        val start = lanes.schedule(
            now = getCurrentTime.invoke(view) as Long,
            lanes = rows.coerceIn(1, visibleRows),
            viewport = viewWidth,
            entryMs = ceil((width + gap) / pixelsPerMs).toLong(),
        )
        setTime.invoke(danmaku, start)
    }

    /** The renderer forgets danmaku older than its longest known duration (38 s by default). */
    private fun keepRendering(window: Any, time: Any) {
        val factory = contextFactory.get(windowContext.get(window))
        val current = longestDuration.get(factory)
        if (current == null || durationValue.getLong(time) > durationValue.getLong(current)) {
            longestDuration.set(factory, time)
            updateMaxDuration.invoke(factory)
        }
    }

    /**
     * The stock code measures with a different typeface than it draws with. The error grows with the
     * text length and would clip the end of long messages.
     */
    private fun onMeasure(chain: Chain): Any? {
        chain.proceed()
        val danmaku = chain.getArg(0)
        val text = barrageText.get(danmaku)
        if (prefs.fullText && text is Spanned) {
            val needed = drawnWidth(text, barrageTextSize.getFloat(danmaku), chain.getArg(1) as TextPaint)
            if (needed > barragePaintWidth.getFloat(danmaku)) {
                barragePaintWidth.setFloat(danmaku, ceil(needed))
            }
        }
        return null
    }

    /** Mirrors SpannedCacheStuffer.drawText(). */
    private fun drawnWidth(text: CharSequence, textSize: Float, base: TextPaint): Float {
        if (text.length <= ICON_PLACEHOLDER_LENGTH) return 0f
        val paint = TextPaint(base).apply {
            typeface = Typeface.create("mipro-regular", Typeface.NORMAL)
            isFakeBoldText = true
        }
        return textSize + ICON_GAP_PX + paint.measureText(text.toString(), ICON_PLACEHOLDER_LENGTH, text.length)
    }

    private fun onClear(chain: Chain): Any? {
        generation++
        lanes.reset()
        return chain.proceed()
    }

    /** The popup shown after tapping a danmaku has its own length limit; scroll the text instead. */
    private fun onShowReply(chain: Chain): Any? {
        val danmaku = chain.getArg(0)
        if (danmaku != null && prefs.fullText) {
            (windowMessageView.get(chain.thisObject) as? TextView)?.apply {
                filters = emptyArray<InputFilter>()
                isSingleLine = true
                ellipsize = TextUtils.TruncateAt.MARQUEE
                marqueeRepeatLimit = -1
                isSelected = true
            }
        }
        return chain.proceed()
    }

    private fun onFilter(chain: Chain): Any? {
        val notification = chain.getArg(0) as StatusBarNotification
        val packageName = notification.packageName
        val service = chain.thisObject as Service
        if (packageName !in stockPackages(service)) {
            @Suppress("UNCHECKED_CAST")
            val supported = supportedPackages.get(null) as MutableList<String>
            if (packageName in prefs.extraApps) {
                // Media players, downloads and group headers are not messages.
                val ignored = Notification.FLAG_ONGOING_EVENT or Notification.FLAG_GROUP_SUMMARY
                if (notification.notification.flags and ignored != 0) return true
                if (packageName !in supported) supported += packageName
            } else {
                supported -= packageName
            }
        }
        return chain.proceed()
    }

    private var stockPackages: Set<String>? = null

    @SuppressLint("DiscouragedApi")
    private fun stockPackages(service: Service): Set<String> = stockPackages ?: service.resources.run {
        getStringArray(getIdentifier("support_barrage_notification_packages", "array", service.packageName)).toSet()
    }.also { stockPackages = it }

    private fun isLandscape(window: Any) =
        windowOrientation.getInt(window) == Configuration.ORIENTATION_LANDSCAPE

    private companion object {
        const val WECHAT = "com.tencent.mm"
        /** Stock limits of 11 and 31 characters plus the ellipsis, in character widths. */
        const val STOCK_MAX_PORTRAIT = 12
        const val STOCK_MAX_LANDSCAPE = 32
        const val MIN_SPACING_MS = 1200L
        /** DrawHandler message sent by clearDanmakusOnScreen(). */
        const val MSG_CLEAR_ON_SCREEN = 13
        const val GAP_DP = 32
        const val ICON_PLACEHOLDER_LENGTH = 4
        const val ICON_GAP_PX = 11f

        fun Class<*>.method(name: String, vararg types: Class<*>): Method =
            getDeclaredMethod(name, *types).apply { isAccessible = true }

        fun Class<*>.field(name: String): Field = getDeclaredField(name).apply { isAccessible = true }
    }
}
