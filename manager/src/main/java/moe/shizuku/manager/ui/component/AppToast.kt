package moe.shizuku.manager.ui.component

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import moe.shizuku.manager.ui.theme.Design

/**
 * The prototype's toast (`.toast`): a dark pill above the tab bar, drawn by the app, for One UI.
 * Called the way [Toast.makeText] is, so a screen swaps the class name and nothing else. When no
 * screen of the app is showing, or another design is in use, it falls back to the system toast.
 */
object AppToast {
    class Item(val text: String, val long: Boolean, val id: Long)

    var current by mutableStateOf<Item?>(null)
        private set

    @Volatile
    internal var hosts = 0

    private val main = Handler(Looper.getMainLooper())
    private var next = 0L

    class Pending(private val context: Context, private val text: String, private val duration: Int) {
        fun show() {
            main.post {
                if (hosts > 0 && Design.current() == Design.ONEUI) {
                    current = Item(text, duration == Toast.LENGTH_LONG, ++next)
                } else {
                    Toast.makeText(context, text, duration).show()
                }
            }
        }
    }

    fun makeText(context: Context, text: CharSequence?, duration: Int) =
        Pending(context, text?.toString().orEmpty(), duration)

    fun makeText(context: Context, @StringRes res: Int, duration: Int) =
        Pending(context, context.getString(res), duration)

    internal fun clear(id: Long) {
        if (current?.id == id) current = null
    }
}

/** Draws [AppToast] over the whole window: 150 dp up from the bottom, as the One UI frame has it. */
@Composable
fun AppToastHost() {
    DisposableEffect(Unit) {
        AppToast.hosts++
        onDispose { AppToast.hosts-- }
    }
    val item = AppToast.current
    LaunchedEffect(item?.id) {
        val shown = item ?: return@LaunchedEffect
        delay(if (shown.long) 3500 else 2200)
        AppToast.clear(shown.id)
    }
    // Kept while the pill fades out, so it does not empty first.
    val last = remember { arrayOf("") }
    if (item != null) last[0] = item.text
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        AnimatedVisibility(visible = item != null, enter = fadeIn(), exit = fadeOut()) {
            Text(
                text = item?.text ?: last[0],
                color = Color.White,
                fontSize = 13.5.sp,
                lineHeight = 19.6.sp, // inherits the frame body 14px/1.4
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .padding(bottom = 150.dp)
                    .widthIn(max = 324.dp)
                    .background(Color(0xF01E1E20), RoundedCornerShape(99.dp))
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            )
        }
    }
}
