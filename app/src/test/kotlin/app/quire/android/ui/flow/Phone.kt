package app.quire.android.ui.flow

import android.app.Application
import android.content.ComponentName
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.os.SystemClock
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.ui.node.RootForTest
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.test.core.app.ApplicationProvider
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ActivityController
import org.robolectric.shadows.ShadowChoreographer
import java.time.Duration

/**
 * Quire on a made-up phone, which can be read and pressed.
 *
 * The bugs this exists for were not in any one screen. "Read now" went to the Library,
 * a highlight opened the wrong page, and no book could ever be finished, while every
 * screen drew itself perfectly and every function did as it was told. They were in the
 * wiring between, and the only way to test wiring is to press the button and look.
 *
 * It presses what a screen reader would press, so it needs no test tags in the app and
 * no new dependency: a control it cannot find is one TalkBack cannot find either.
 */
class Phone(content: @Composable () -> Unit) {

    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val controller: ActivityController<ComponentActivity>

    /** Somewhere to draw to that nobody looks at. */
    private val scratch = Canvas(Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888))

    init {
        // Frames arrive with the clock. Left to itself Robolectric runs one the moment
        // it is asked for, and an animation that repeats never lets go.
        ShadowChoreographer.setPaused(true)
        ShadowChoreographer.setFrameDelay(Duration.ofMillis(16))
        shadowOf(app.packageManager)
            .addActivityIfNotPresent(ComponentName(app, ComponentActivity::class.java))
        controller = Robolectric.buildActivity(ComponentActivity::class.java)
        controller.get().setTheme(android.R.style.Theme_Material_Light_NoActionBar)
        controller.create()
        controller.get().setContent(content = content)
        controller.start().resume().visible().topActivityResumed(true)
        settle()
    }

    /** Every window, the activity's first and any sheet or dialog over it. */
    private fun windows(): List<View> {
        val manager = Class.forName("android.view.WindowManagerGlobal")
        val views = manager.getDeclaredField("mViews").apply { isAccessible = true }
        @Suppress("UNCHECKED_CAST")
        return (views.get(manager.getMethod("getInstance").invoke(null)) as List<View>).toList()
    }

    /**
     * Lets the database, the disk and the animations catch up.
     *
     * Some real time as well as some pretend: Room and the paginator are on threads of
     * their own. And a draw, because laying out happens on the way to one.
     */
    fun settle() = repeat(10) {
        Thread.sleep(20)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(120))
        windows().filter { it.width > 0 }.forEach { it.draw(scratch) }
    }

    private fun View.composed(): List<RootForTest> = when (this) {
        is RootForTest -> listOf(this)
        is ViewGroup -> (0 until childCount).flatMap { getChildAt(it).composed() }
        else -> emptyList()
    }

    private fun nodes(): List<SemanticsNode> {
        fun SemanticsNode.all(): List<SemanticsNode> = listOf(this) + children.flatMap { it.all() }
        return windows().flatMap { it.composed() }.flatMap { it.semanticsOwner.rootSemanticsNode.all() }
    }

    private val SemanticsNode.says: List<String>
        get() = config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text } +
            config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()

    fun words(): List<String> = nodes().flatMap { it.says }

    fun shows(text: String): Boolean = words().any { text in it }

    /** Waits for something that arrives in its own time, and says what was there if not. */
    fun expect(text: String) {
        repeat(20) { if (shows(text)) return else settle() }
        throw AssertionError("\"$text\" never appeared. On screen: ${words()}")
    }

    /** Presses the thing that says exactly [text], or failing that the one containing it. */
    fun press(text: String) {
        expect(text)
        val saying = nodes().filter { text in it.says }
            .ifEmpty { nodes().filter { node -> node.says.any { text in it } } }
        val target = saying.mapNotNull { node ->
            generateSequence(node) { it.parent }
                .firstOrNull { it.config.getOrNull(SemanticsActions.OnClick) != null }
        }.lastOrNull() ?: throw AssertionError("\"$text\" is on screen and cannot be pressed")
        target.config[SemanticsActions.OnClick].action!!.invoke()
        settle()
    }

    /** A finger, for the Reader, whose page listens to touches and has no buttons on it. */
    fun touch(xFraction: Float, yFraction: Float) {
        val page = windows().last()
        val down = SystemClock.uptimeMillis()
        listOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP).forEach { action ->
            val event = MotionEvent.obtain(
                down, SystemClock.uptimeMillis(), action,
                page.width * xFraction, page.height * yFraction, 0,
            )
            page.dispatchTouchEvent(event)
            event.recycle()
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(40))
        }
        settle()
    }

    fun back() {
        when {
            windows().size == 1 -> controller.get().onBackPressedDispatcher.onBackPressed()
            shows("Close sheet") -> return press("Close sheet")
            else -> listOf(KeyEvent.ACTION_DOWN, KeyEvent.ACTION_UP).forEach {
                windows().last().dispatchKeyEvent(KeyEvent(it, KeyEvent.KEYCODE_BACK))
            }
        }
        settle()
    }

    fun close() {
        controller.pause().stop().destroy()
        shadowOf(Looper.getMainLooper()).idle()
    }
}
