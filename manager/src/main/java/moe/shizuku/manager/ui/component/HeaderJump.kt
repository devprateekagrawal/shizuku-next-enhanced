package moe.shizuku.manager.ui.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import moe.shizuku.manager.R
import moe.shizuku.manager.ui.Detail
import moe.shizuku.manager.ui.screen.labEntries
import moe.shizuku.manager.ui.theme.Design
import moe.shizuku.manager.ui.theme.LocalDesign

/*
 * The One UI and Material Expressive headers carry a Search button on every page, and a More
 * button on a page with no tools of its own (prototypes/engine/oneui.js and expressive.js, the
 * `ou-bar` / `mx-bar` row). In the prototype both are inert; here they work:
 *
 * - Search puts the cursor in the page's own search box when it has one on screen, and otherwise
 *   opens a search over every place in the app (the tabs and the Labs tools).
 * - More opens a short menu of places reached from anywhere: Settings, the log, device info.
 */

/** The search box of the page on screen, if it has one. One per page ([CollapsingTitleHost]). */
@Stable
class PageSearch {
    var target by mutableStateOf<FocusRequester?>(null)
}

val LocalPageSearch = staticCompositionLocalOf<PageSearch?> { null }

/** Marks a text field as its page's search box, so the header's Search button focuses it. */
@Composable
fun Modifier.pageSearchTarget(): Modifier {
    val holder = LocalPageSearch.current ?: return this
    val requester = remember { FocusRequester() }
    DisposableEffect(holder, requester) {
        holder.target = requester
        onDispose { if (holder.target === requester) holder.target = null }
    }
    return this.focusRequester(requester)
}

/** Where the header's Search and More can go: a tab by index, or a detail screen. */
class AppJump(
    val openTab: (Int) -> Unit,
    val openDetail: (Detail) -> Unit,
)

val LocalAppJump = staticCompositionLocalOf<AppJump?> { null }

/** Index of the Settings tab in the pager (ShizukuApp `tabs`). */
private const val SETTINGS_TAB = 4

/** The header's Search button and the sheet it may open. */
@Composable
internal fun HeaderSearchButton() {
    val pageSearch = LocalPageSearch.current
    var sheet by remember { mutableStateOf(false) }
    ProtoToolButton(ProtoIcons.search, stringResource(R.string.header_search), onClick = {
        val target = pageSearch?.target
        if (target != null) runCatching { target.requestFocus() }.onFailure { sheet = true }
        else sheet = true
    })
    if (sheet) AppSearchSheet { sheet = false }
}

/** The header's More button and its menu. */
@Composable
internal fun HeaderMoreButton() {
    var sheet by remember { mutableStateOf(false) }
    ProtoToolButton(ProtoIcons.more, stringResource(R.string.header_more), onClick = { sheet = true })
    if (sheet) {
        val jump = LocalAppJump.current
        val close = { sheet = false }
        ProtoMenuSheet(
            title = stringResource(R.string.header_more),
            doneLabel = stringResource(R.string.proto_done),
            onDismiss = close
        ) {
            ProtoMenuSection {
                ProtoMenuRows {
                    JumpRow(ProtoIcons.settings, "settings", stringResource(R.string.tab_settings), stringResource(R.string.header_more_settings_plain)) {
                        close(); jump?.openTab?.invoke(SETTINGS_TAB)
                    }
                    JumpRow(ProtoIcons.log, "log", stringResource(R.string.tab_log), stringResource(R.string.labs_plain_log)) {
                        close(); jump?.openDetail?.invoke(Detail.LOG)
                    }
                    JumpRow(ProtoIcons.phone, "phone", stringResource(R.string.tab_device_info), stringResource(R.string.labs_plain_devinfo)) {
                        close(); jump?.openDetail?.invoke(Detail.DEVICE_INFO)
                    }
                }
            }
        }
    }
}

private class Place(val icon: ImageVector, val name: String, val label: String, val plain: String, val go: () -> Unit)

/** Search over every place in the app: the five tabs and every Labs tool. */
@Composable
private fun AppSearchSheet(onDismiss: () -> Unit) {
    val jump = LocalAppJump.current
    val design = LocalDesign.current
    var query by remember { mutableStateOf("") }
    val tabs = listOf(
        Place(ProtoIcons.home, "home", stringResource(R.string.tab_home), stringResource(R.string.header_home_plain)) { jump?.openTab?.invoke(0) },
        Place(ProtoIcons.apps, "apps", stringResource(R.string.tab_apps), stringResource(R.string.header_apps_sub)) { jump?.openTab?.invoke(1) },
        if (design == Design.APPLE) Place(ProtoIcons.hiding, "hiding", stringResource(R.string.tab_hiding), stringResource(R.string.labs_plain_hiding)) { jump?.openTab?.invoke(2) }
        else Place(ProtoIcons.modules, "modules", stringResource(R.string.tab_modules), stringResource(R.string.header_modules_sub)) { jump?.openTab?.invoke(2) },
        Place(ProtoIcons.labs, "labs", stringResource(R.string.tab_labs), stringResource(R.string.header_labs_sub)) { jump?.openTab?.invoke(3) },
        Place(ProtoIcons.settings, "settings", stringResource(R.string.tab_settings), stringResource(R.string.header_more_settings_plain)) { jump?.openTab?.invoke(SETTINGS_TAB) },
    )
    val tools = labEntries(design).map { e ->
        Place(e.icon, e.detail.name.lowercase(), stringResource(e.labelRes), stringResource(e.plainRes)) { jump?.openDetail?.invoke(e.detail) }
    }
    // Letters and digits only, so "wifi" finds "Wi-Fi passwords" and "appops" finds "App ops".
    fun key(t: String) = t.filter { it.isLetterOrDigit() }.lowercase()
    val q = key(query)
    val shown = (tabs + tools).filter { q.isEmpty() || q in key(it.label) || q in key(it.plain) }
    ProtoMenuSheet(
        title = stringResource(R.string.header_search_title),
        plain = stringResource(R.string.header_search_plain),
        doneLabel = stringResource(R.string.proto_done),
        onDismiss = onDismiss
    ) {
        ProtoMenuSection {
            ProtoSearch(query, { query = it }, stringResource(R.string.header_search_hint), pageSearch = false,
                container = MaterialTheme.colorScheme.surfaceContainerHighest)
        }
        ProtoMenuSection {
            Box(Modifier.heightIn(max = 420.dp)) {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    if (shown.isEmpty()) {
                        ProtoNote(stringResource(R.string.header_search_none))
                    } else ProtoMenuRows {
                        shown.forEach { p -> JumpRow(p.icon, p.name, p.label, p.plain) { onDismiss(); p.go() } }
                    }
                }
            }
        }
    }
}

@Composable
private fun JumpRow(icon: ImageVector, name: String, label: String, plain: String, onClick: () -> Unit) {
    ProtoRow(
        label = label,
        plain = plain,
        lead = { ProtoRowIcon(icon, name) },
        onClick = onClick,
    ) { ProtoChevron() }
}
