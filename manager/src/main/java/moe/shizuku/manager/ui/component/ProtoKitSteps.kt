package moe.shizuku.manager.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import moe.shizuku.manager.ui.theme.LocalDesignColors

private val ProtoStepDone = androidx.compose.ui.graphics.Color(0xFF34C759)

/** One numbered step of `.steps`: a bold title, a plain line, and an optional control under it. */
class ProtoStep(val title: String, val plain: String, val done: Boolean = false, val extra: (@Composable () -> Unit)? = null)

/** `.steps`: numbered how-to steps in one card (One UI: 26px radius, 18/22 padding, 18px apart). */
@Composable
fun ProtoSteps(steps: List<ProtoStep>, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    ProtoBlock(modifier) {
        Column(
            Modifier.fillMaxWidth().background(cs.surfaceContainer, RoundedCornerShape(26.dp)).padding(horizontal = 22.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            steps.forEachIndexed { i, s ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    // `.step.done`: a green tick in place of the number.
                    Box(
                        Modifier.size(26.dp).background(if (s.done) ProtoStepDone else LocalDesignColors.current.techBackground, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (s.done) androidx.compose.material3.Icon(ProtoIcons.check, null, Modifier.size(15.dp), tint = androidx.compose.ui.graphics.Color.White)
                        else Text("${i + 1}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = cs.onSurface)
                    }
                    Column(Modifier.weight(1f)) {
                        Text(s.title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = cs.onSurface, lineHeight = 21.sp)
                        Text(s.plain, fontSize = 13.5.sp, lineHeight = 19.sp, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp))
                        if (s.extra != null) Box(Modifier.padding(top = 10.dp)) { s.extra.invoke() }
                    }
                }
            }
        }
    }
}

/** `.codebox`: a plain line, the command itself (code is the content here), and a Copy button. */
@Composable
fun ProtoCodeBox(plain: String, code: String, copyLabel: String, onCopy: () -> Unit, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    ProtoBlock(modifier) {
        Column(Modifier.fillMaxWidth().background(cs.surfaceContainer, RoundedCornerShape(26.dp)).padding(horizontal = 22.dp, vertical = 18.dp)) {
            Text(plain, fontSize = 14.sp, color = cs.onSurface, lineHeight = 19.sp)
            Text(code, fontSize = 12.sp, lineHeight = 18.sp, fontFamily = FontFamily.Monospace, color = cs.onSurface, modifier = Modifier.padding(vertical = 8.dp))
            ProtoButton(copyLabel, onCopy, kind = ProtoBtnKind.TONAL, icon = ProtoIcons.copy, small = true)
        }
    }
}
