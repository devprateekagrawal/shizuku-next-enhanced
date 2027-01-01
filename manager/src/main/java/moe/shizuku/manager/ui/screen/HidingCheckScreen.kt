package moe.shizuku.manager.ui.screen

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import moe.shizuku.manager.BuildConfig
import moe.shizuku.manager.R
import moe.shizuku.manager.manage.Hiding
import moe.shizuku.manager.manage.HidingCheck
import moe.shizuku.manager.manage.HidingCheck.Kind
import moe.shizuku.manager.manage.HidingGrants
import moe.shizuku.manager.manage.InstalledPackages
import moe.shizuku.manager.manage.Signal
import moe.shizuku.manager.receiver.ShizukuReceiverStarter
import moe.shizuku.manager.service.HidingWatchService
import moe.shizuku.manager.ui.DebugNav
import moe.shizuku.manager.ui.Detail
import moe.shizuku.manager.ui.component.AppIcon
import moe.shizuku.manager.ui.component.AppToast
import moe.shizuku.manager.ui.component.ProtoAction
import moe.shizuku.manager.ui.component.ProtoAvatar
import moe.shizuku.manager.ui.component.ProtoBlock
import moe.shizuku.manager.ui.component.ProtoBtnKind
import moe.shizuku.manager.ui.component.ProtoButton
import moe.shizuku.manager.ui.component.ProtoChevron
import moe.shizuku.manager.ui.component.ProtoFeatureTheme
import moe.shizuku.manager.ui.component.ProtoFloatActions
import moe.shizuku.manager.ui.component.ProtoGroup
import moe.shizuku.manager.ui.component.ProtoHero
import moe.shizuku.manager.ui.component.ProtoIcons
import moe.shizuku.manager.ui.component.ProtoMenuRows
import moe.shizuku.manager.ui.component.ProtoMenuSection
import moe.shizuku.manager.ui.component.ProtoMenuSheet
import moe.shizuku.manager.ui.component.ProtoNote
import moe.shizuku.manager.ui.component.ProtoRow
import moe.shizuku.manager.ui.component.ProtoRowIcon
import moe.shizuku.manager.ui.component.ProtoSearch
import moe.shizuku.manager.ui.component.ProtoStopNote
import moe.shizuku.manager.ui.component.ProtoTone
import moe.shizuku.manager.ui.component.ProtoValue
import moe.shizuku.manager.ui.component.ScrollToTopButton
import moe.shizuku.manager.ui.component.TopAppBar
import moe.shizuku.manager.ui.component.appLabel
import moe.shizuku.manager.ui.component.protoAvatarSize
import moe.shizuku.manager.ui.component.protoFloatActionsInset
import moe.shizuku.manager.ui.component.protoMenuSep
import moe.shizuku.manager.ui.component.protoSheetButtonHeight
import moe.shizuku.manager.ui.component.protoStopNoteBottom
import moe.shizuku.manager.ui.component.protoWarn
import moe.shizuku.manager.ui.theme.Design
import moe.shizuku.manager.ui.theme.LocalDesign
import moe.shizuku.manager.ui.theme.LocalDesignColors
import moe.shizuku.manager.utils.SettingsPage
import moe.shizuku.manager.utils.ShizukuStateMachine

/* ---------- what the pages show ---------- */

/** The last result as the list says it: when, how many settings were visible, and if it still holds. */
internal data class Tested(val whenText: String, val seen: Int, val old: Boolean)

/** An app on a hiding list. [fake] is the sample data of a debug capture: a letter, not an icon. */
internal data class CheckApp(val packageName: String, val label: String, val tested: Tested?, val fake: Boolean = false)

/** An app the sheet offers. */
internal data class PickApp(val packageName: String, val label: String, val listed: Boolean, val fake: Boolean = false)

/** Everything one app's page shows besides the running test. */
internal data class CheckPage(
    val packageName: String,
    val label: String,
    val result: HidingCheck.Result?,
    val whenText: String,
    /** What was visible and still is, each with its reason as the lists are now. */
    val seen: Map<Signal, Kind>,
    /** Something the result depends on was changed after it. */
    val old: Boolean,
    val blocker: HidingCheck.Blocker?,
    val heldLabel: String,
    val failed: Boolean,
    val restartOnOpen: Boolean,
    val dropComputers: Boolean
) {
    /** Visible in the test, and what stood in the way is gone since. */
    val changed: List<Signal> get() = result?.seen.orEmpty().filter { it !in seen }
}

internal sealed interface CheckSheet {
    data class Setting(val signal: Signal) : CheckSheet
    data object Vpn : CheckSheet
    data object Keyboard : CheckSheet
}

private fun labelOf(context: Context, packageName: String): String = runCatching {
    val pm = context.packageManager
    pm.getApplicationInfo(packageName, 0).loadLabel(pm).toString()
}.getOrNull()?.takeIf { it.isNotBlank() } ?: packageName

internal enum class WhenDay { NOW, TODAY, YESTERDAY, OLDER }

/** How a test made at [at] is dated at [now]. A clock set back since then counts as older. */
internal fun whenDay(at: Long, now: Long): WhenDay {
    if (now - at in 0 until 2 * 60_000L) return WhenDay.NOW
    fun day(ms: Long, back: Int = 0) = Calendar.getInstance().run {
        timeInMillis = ms
        add(Calendar.DAY_OF_YEAR, -back)
        get(Calendar.YEAR) * 1000 + get(Calendar.DAY_OF_YEAR)
    }
    return when (day(at)) {
        day(now) -> WhenDay.TODAY
        day(now, 1) -> WhenDay.YESTERDAY
        else -> WhenDay.OLDER
    }
}

private fun whenText(context: Context, at: Long): String {
    val time = android.text.format.DateFormat.getTimeFormat(context).format(Date(at))
    return when (whenDay(at, System.currentTimeMillis())) {
        WhenDay.NOW -> context.getString(R.string.hc_when_now)
        WhenDay.TODAY -> context.getString(R.string.hc_when_today, time)
        WhenDay.YESTERDAY -> context.getString(R.string.hc_when_yesterday, time)
        WhenDay.OLDER -> context.getString(
            R.string.hc_when_date, SimpleDateFormat("d MMM", Locale.getDefault()).format(Date(at)), time
        )
    }
}

private fun loadApps(context: Context): List<CheckApp> {
    val results = HidingCheck.results()
    return Hiding.appsOnAnyList().map { pkg ->
        CheckApp(pkg, labelOf(context, pkg), results[pkg]?.let {
            Tested(whenText(context, it.at), it.seen.size, HidingCheck.changedSince(it, pkg))
        })
    }.sortedBy { it.label.lowercase() }
}

/** Every app a person could open, or installed themselves; the rest of the system is left out. */
private fun loadEveryApp(context: Context): List<PickApp> {
    val pm = context.packageManager
    val listed = Hiding.appsOnAnyList().toSet()
    val launchable = pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
        .mapTo(HashSet()) { it.activityInfo.packageName }
    return InstalledPackages.all(context, 0).filter { pi ->
        val system = (pi.applicationInfo?.flags ?: 0) and ApplicationInfo.FLAG_SYSTEM != 0
        pi.packageName != context.packageName && (!system || pi.packageName in launchable)
    }.map { PickApp(it.packageName, appLabel(pm, it), it.packageName in listed) }
        .sortedBy { it.label.lowercase() }
}

private fun loadPage(context: Context, packageName: String, label: String): CheckPage {
    HidingCheck.refreshNotBack()
    val result = HidingCheck.results()[packageName]
    val blocker = HidingCheck.blocker()
    return CheckPage(
        packageName = packageName,
        label = label,
        result = result,
        whenText = result?.let { whenText(context, it.at) }.orEmpty(),
        seen = result?.let { HidingCheck.stillSeen(it, packageName) }.orEmpty(),
        old = result != null && HidingCheck.changedSince(result, packageName),
        blocker = blocker,
        heldLabel = (blocker as? HidingCheck.Blocker.Held)?.let { labelOf(context, it.packageName) }.orEmpty(),
        failed = HidingCheck.didNotFinish(packageName),
        restartOnOpen = Hiding.isRestartOnOpenEnabled(),
        dropComputers = Hiding.isDropComputersEnabled()
    )
}

/* ---------- small pieces ---------- */

/** `.hc-s`: what a setting, or a whole app, came out as. */
@Composable
private fun Status(text: String, icon: ImageVector? = null, color: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        if (icon != null) Icon(icon, null, Modifier.size(16.dp), tint = color)
        Text(text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = color, maxLines = 1)
    }
}

@Composable
private fun StatusOk(text: String) = Status(text, ProtoIcons.check, LocalDesignColors.current.good)

@Composable
private fun StatusSeen(text: String) = Status(text, ProtoIcons.eye, MaterialTheme.colorScheme.error)

@Composable
private fun KindStatus(kind: Kind) = when {
    kind.seen -> StatusSeen(stringResource(R.string.hc_visible))
    kind == Kind.NONE -> Status(stringResource(R.string.proto_off))
    else -> StatusOk(stringResource(R.string.hc_hidden))
}

/** The prototype sets no letter spacing outside Apple; the Material body style adds half a point. */
@Composable
private fun CheckTheme(content: @Composable () -> Unit) =
    ProtoFeatureTheme(LocalDesignColors.current.hide, LocalDesignColors.current.hideSoft) {
        // Inside the feature theme: that one is a MaterialTheme and sets the text style again.
        if (LocalDesign.current == Design.APPLE) content()
        else ProvideTextStyle(LocalTextStyle.current.copy(letterSpacing = 0.sp), content)
    }

/** `.row{min-height}`: a sheet row has tighter padding but keeps its design's height. */
@Composable
private fun sheetRowHeight(): Dp = when (LocalDesign.current) {
    Design.BENTO -> 58.dp
    Design.APPLE -> 44.dp
    Design.ONEUI -> 62.dp
    Design.EXPRESSIVE -> 64.dp
}

@Composable
private fun Spin() = CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp)

@Composable
private fun Avatar(packageName: String, label: String, fake: Boolean) =
    ProtoAvatar(label, MaterialTheme.colorScheme.primary, if (fake) null else ({ AppIcon(packageName, size = protoAvatarSize()) }))

@Composable
private fun whyText(kind: Kind, signal: Signal, label: String): String = when (kind) {
    Kind.SIGNAL_OFF -> stringResource(R.string.hc_why_signal_off)
    Kind.SESSION -> stringResource(R.string.hc_why_session, stringResource(signal.labelRes).lowercase())
    Kind.VPN_CHOICE -> stringResource(R.string.hc_why_vpn)
    Kind.KEYBOARD_CHOICE -> stringResource(R.string.hc_why_keyboard)
    Kind.CAME_BACK -> stringResource(R.string.hc_why_back)
    else -> stringResource(R.string.hc_why_list, label)
}

@StringRes
private fun fixLabel(kind: Kind): Int? = when (kind) {
    Kind.LIST -> R.string.hc_fix_list
    Kind.SIGNAL_OFF -> R.string.hc_fix_signal_off
    Kind.SESSION -> R.string.hc_fix_session
    Kind.VPN_CHOICE -> R.string.hc_fix_vpn
    Kind.KEYBOARD_CHOICE -> R.string.hc_fix_keyboard
    else -> null
}

/** What the app was told, for a setting it could not see. */
@Composable
private fun unseenText(kind: Kind, signal: Signal, safeKeyboard: String?): String = when {
    kind == Kind.SYS -> stringResource(R.string.hc_sys)
    kind == Kind.NONE -> stringResource(
        when (signal) { Signal.VPN -> R.string.hc_none_vpn; Signal.CUSTOM_KEYBOARD -> R.string.hc_none_keyboard; else -> R.string.hc_none }
    )
    signal == Signal.ACCESSIBILITY -> stringResource(R.string.hc_ok_services)
    signal == Signal.VPN -> stringResource(R.string.hc_ok_vpn)
    signal == Signal.CUSTOM_KEYBOARD && safeKeyboard != null -> stringResource(R.string.hc_ok_keyboard, safeKeyboard)
    else -> stringResource(R.string.hc_ok_off)
}

/** A setting's own value on the phone, as [HidingCheck.Result.phone] holds it. */
@Composable
private fun phoneText(signal: Signal, value: String?): String = when (value) {
    null, HidingCheck.OFF -> stringResource(R.string.proto_off)
    HidingCheck.ON -> stringResource(R.string.proto_on)
    HidingCheck.AUTOMATIC -> stringResource(R.string.hc_value_automatic)
    else -> value.toIntOrNull()?.takeIf { signal == Signal.ACCESSIBILITY }
        ?.let { pluralStringResource(R.plurals.hc_value_services, it, it) } ?: value
}

@Composable
private fun hiddenText(signal: Signal, safeKeyboard: String?): String = when (signal) {
    Signal.ACCESSIBILITY -> stringResource(R.string.hc_value_no_services)
    Signal.VPN -> stringResource(R.string.hc_value_no_vpn)
    Signal.CUSTOM_KEYBOARD -> safeKeyboard ?: stringResource(R.string.proto_off)
    else -> stringResource(R.string.proto_off)
}

/** The frame both pages share: the Hiding colour, the title and the scrolling list. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CheckFrame(
    title: String,
    running: Boolean,
    /** No "Shizuku is stopped" banner while a test itself takes Shizuku down. */
    testing: Boolean,
    bottomPadding: Dp,
    onBack: () -> Unit,
    /** Apple's stop note sits closer to the notes of the app page. */
    stopNoteBottom: Dp = protoStopNoteBottom(),
    floatCount: Int = 0,
    floats: @Composable BoxScope.() -> Unit = {},
    content: LazyListScope.() -> Unit
) {
    val context = LocalContext.current
    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(title) },
            windowInsets = watchTopAppBarInsets(),
            navigationIcon = { IconButton(onClick = onBack) { Icon(ProtoIcons.back, contentDescription = null) } }
        )
        Box(Modifier.fillMaxWidth().weight(1f)) {
            val listState = rememberLazyListState()
            val stopped = !running && !testing
            LaunchedEffect(stopped, testing) { if (stopped || testing) listState.scrollToItem(0) }
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = bottomPadding + protoFloatActionsInset(floatCount))
            ) {
                if (stopped) item("stopped") {
                    ProtoBlock(bottom = stopNoteBottom) {
                        ProtoStopNote(
                            title = stringResource(R.string.proto_stopped_title),
                            text = stringResource(R.string.proto_stopped_text),
                            startLabel = stringResource(R.string.action_start),
                            onStart = { ShizukuReceiverStarter.start(context, userInitiated = true, reason = "hiding-check-screen") }
                        )
                    }
                }
                content()
            }
            floats()
            ScrollToTopButton(listState, bottomPadding, Modifier.align(Alignment.BottomEnd), extraBottom = if (floatCount > 0) protoFloatActionsInset(floatCount) else 0.dp)
        }
    }
}

@Composable
private fun rememberRunning(): Boolean {
    var running by remember { mutableStateOf(ShizukuStateMachine.isRunning()) }
    DisposableEffect(Unit) {
        val listener: (ShizukuStateMachine.State) -> Unit = { running = it == ShizukuStateMachine.State.RUNNING }
        ShizukuStateMachine.addListener(listener)
        onDispose { ShizukuStateMachine.removeListener(listener) }
    }
    return running
}

/* ---------- page 1: the apps, each with its last result ---------- */

@Composable
fun HidingCheckScreen(
    bottomPadding: Dp,
    onBack: () -> Unit,
    onOpenApp: (packageName: String, label: String) -> Unit
) {
    val context = LocalContext.current
    val running = rememberRunning()
    val seed = if (BuildConfig.DEBUG) DebugNav.hc else null

    var apps by remember { mutableStateOf<List<CheckApp>?>(null) }
    var slow by remember { mutableStateOf(false) }
    var refresh by remember { mutableIntStateOf(0) }
    var picking by remember(seed) { mutableStateOf(seed == "hc-pick" || seed == "hc-nomatch") }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { refresh++ }
    LaunchedEffect(refresh, seed) {
        if (seed != null) { apps = HidingCheckSeeds.apps(seed); slow = true }
        else apps = withContext(Dispatchers.IO) { loadApps(context) }
    }
    // The lists are usually there at once, and a spinner for one frame is only a flicker.
    LaunchedEffect(Unit) { delay(300); slow = true }

    CheckTheme {
        CheckFrame(stringResource(R.string.hc_title), running, testing = false, bottomPadding, onBack) {
            val list = apps
            if (list == null || list.isNotEmpty()) item("intro") {
                ProtoBlock { ProtoNote(stringResource(R.string.hc_intro), icon = ProtoIcons.hcheck) }
            }
            if (list == null) {
                if (slow) item("loading") {
                    ListEmpty { Spin(); ListEmptyText(stringResource(R.string.hc_loading)) }
                }
                return@CheckFrame
            }
            if (list.isEmpty()) item("empty") {
                ListEmpty {
                    Box(
                        Modifier.padding(bottom = 6.dp).size(64.dp).background(LocalDesignColors.current.techBackground, CircleShape),
                        contentAlignment = Alignment.Center
                    ) { Icon(ProtoIcons.hiding, null, Modifier.size(30.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant) }
                    Text(
                        stringResource(R.string.hc_empty_title), fontSize = 17.sp, lineHeight = 23.8.sp,
                        fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurface
                    )
                    ListEmptyText(stringResource(R.string.hc_empty_plain))
                }
            } else item("apps") {
                ProtoGroup(title = stringResource(R.string.proto_grace_group), rows = list.map { app ->
                    {
                        val t = app.tested
                        ProtoRow(
                            label = app.label,
                            plain = when {
                                t == null -> stringResource(R.string.hc_not_tested_yet)
                                t.old -> stringResource(R.string.hc_changed_since, t.whenText)
                                else -> t.whenText
                            },
                            lead = { Avatar(app.packageName, app.label, app.fake) },
                            onClick = { onOpenApp(app.packageName, app.label) },
                        ) {
                            if (t != null) {
                                if (t.seen > 0) StatusSeen(stringResource(R.string.hc_n_visible, t.seen))
                                else StatusOk(stringResource(R.string.hc_all_hidden))
                            }
                            ProtoChevron()
                        }
                    }
                })
            }
            item("other") {
                ProtoGroup(rows = listOf<@Composable () -> Unit>({
                    ProtoRow(
                        label = stringResource(R.string.hc_other),
                        plain = stringResource(R.string.hc_other_plain),
                        lead = { ProtoRowIcon(ProtoIcons.search, "search") },
                        onClick = { picking = true },
                    ) { ProtoChevron() }
                }))
            }
        }
        if (picking) PickSheet(seed, onDismiss = { picking = false }) { pkg, label ->
            picking = false
            onOpenApp(pkg, label)
        }
    }
}

/** `.hc-empty`: the centred block for loading and for no listed app. */
@Composable
private fun ListEmpty(content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 48.dp, bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) { content() }
}

@Composable
private fun ListEmptyText(text: String) {
    // The page's own text size, which each prototype sets on `.phone`.
    val size = when (LocalDesign.current) { Design.BENTO -> 15.sp; Design.APPLE -> 17.sp; else -> 16.sp }
    Text(
        text, Modifier.widthIn(max = 290.dp), fontSize = size, lineHeight = size * 1.4f,
        textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun PickSheet(seed: String?, onDismiss: () -> Unit, onPick: (String, String) -> Unit) {
    val context = LocalContext.current
    var all by remember { mutableStateOf<List<PickApp>?>(null) }
    var query by remember(seed) { mutableStateOf(if (seed == "hc-nomatch") "netflix" else "") }
    LaunchedEffect(Unit) {
        all = if (seed != null) HidingCheckSeeds.everyApp() else withContext(Dispatchers.IO) { loadEveryApp(context) }
    }
    val q = query.trim()
    val shown = all?.filter { q.isEmpty() || it.label.contains(q, true) || it.packageName.contains(q, true) }

    ProtoMenuSheet(
        bodyText = true,
        title = stringResource(R.string.hc_other),
        doneLabel = stringResource(android.R.string.cancel),
        onDismiss = onDismiss
    ) {
        ProtoMenuSection {
            ProtoMenuRows {
                ProtoSearch(
                    query, { query = it }, stringResource(R.string.hc_search), pageSearch = false,
                    container = MaterialTheme.colorScheme.surfaceContainerHighest
                )
                when {
                    shown == null -> Box(Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) { Spin() }
                    shown.isEmpty() -> Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 28.dp), contentAlignment = Alignment.Center) {
                        ListEmptyText(stringResource(R.string.hc_no_match, q))
                    }
                    // The sheet scrolls by itself, so the list inside needs a height of its own.
                    else -> LazyColumn(Modifier.heightIn(max = (LocalConfiguration.current.screenHeightDp * if (LocalDesign.current == Design.EXPRESSIVE) .58f else .63f).dp)) {
                        itemsIndexed(shown, key = { _, a -> a.packageName }) { i, app ->
                            ProtoRow(
                                label = app.label,
                                modifier = Modifier.heightIn(min = sheetRowHeight()).protoMenuSep(i > 0),
                                plain = stringResource(if (app.listed) R.string.hc_on_list else R.string.hc_not_on_list),
                                lead = { Avatar(app.packageName, app.label, app.fake) },
                                padding = PaddingValues(vertical = 9.dp),
                                onClick = { onPick(app.packageName, app.label) }
                            )
                        }
                    }
                }
            }
        }
    }
}

/* ---------- page 2: one app ---------- */

private tailrec fun Context.activity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.activity()
    else -> null
}

@Composable
fun HidingCheckAppScreen(
    packageName: String,
    label: String,
    bottomPadding: Dp,
    onBack: () -> Unit,
    onOpenDetail: (Detail) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val design = LocalDesign.current
    val running = rememberRunning()
    val seed = if (BuildConfig.DEBUG) DebugNav.hc else null
    DisposableEffect(Unit) { onDispose { if (BuildConfig.DEBUG) DebugNav.hc = null } }

    var page by remember { mutableStateOf<CheckPage?>(null) }
    var refresh by remember { mutableIntStateOf(0) }
    var resumed by remember { mutableStateOf(false) }
    var sheet by remember(seed) { mutableStateOf(seed?.let(HidingCheckSeeds::sheet)) }
    // A tap on Test or Stop, until the engine has taken it.
    var asked by remember { mutableStateOf(false) }

    val engineRun by HidingCheck.run.collectAsState()
    val engineNotBack by HidingCheck.notBack.collectAsState()
    val notBack = seed?.let(HidingCheckSeeds::notBack) ?: engineNotBack
    // Kept until the result is loaded, so the page does not fall back to the old one in between.
    var run by remember { mutableStateOf<HidingCheck.Run?>(null) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { resumed = true; refresh++ }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { resumed = false }

    suspend fun load() {
        page = if (seed != null) HidingCheckSeeds.page(seed)
        else withContext(Dispatchers.IO) { loadPage(context, packageName, label) }
    }
    LaunchedEffect(engineRun, seed) {
        val now = seed?.let(HidingCheckSeeds::run) ?: engineRun
        if (now == null) load()
        run = now
    }
    // Another app can take or give up the hidden settings while this is open.
    LaunchedEffect(refresh, resumed, seed) {
        while (true) {
            if (HidingCheck.run.value == null) load()
            if (!resumed || seed != null) break
            delay(BLOCKER_POLL_MS)
        }
    }

    // The test is only as long as its page: leaving ends it and puts the settings back.
    val activity = context.activity()
    fun leave() {
        if (activity?.isChangingConfigurations != true && HidingCheck.run.value?.packageName == packageName) HidingCheck.cancel()
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { leave() }
    DisposableEffect(Unit) { onDispose { leave() } }

    val mine = run?.takeIf { seed != null || it.packageName == packageName }
    val view = LocalView.current
    DisposableEffect(mine != null) {
        view.keepScreenOn = mine != null
        onDispose { view.keepScreenOn = false }
    }

    fun toast(text: String) = AppToast.makeText(context, text, Toast.LENGTH_SHORT).show()

    fun test() {
        if (asked) return
        asked = true
        scope.launch {
            withContext(Dispatchers.IO) { HidingCheck.start(packageName) }
            asked = false
            refresh++
        }
    }

    fun stop() {
        if (asked) return
        asked = true
        scope.launch {
            val stopped = HidingCheck.stop()
            asked = false
            if (stopped) toast(context.getString(R.string.hc_toast_stopped))
        }
    }

    /** Runs [change] off the main thread, tells the watch, and shows what came of it. */
    fun change(text: String? = null, change: suspend () -> Unit) {
        scope.launch {
            withContext(Dispatchers.IO) {
                change()
                HidingWatchService.refresh(context)
            }
            refresh++
            if (text != null) toast(text)
        }
    }

    fun hide(signals: Collection<Signal>, text: String? = null) = change(text) {
        signals.forEach {
            if (!Hiding.isSignalEnabled(it)) Hiding.setSignalEnabled(it, true)
            Hiding.setOnList(it, packageName, true)
        }
        HidingGrants.ensureQuietly()
    }

    fun fix(signal: Signal, kind: Kind) {
        sheet = null
        when (kind) {
            Kind.LIST, Kind.SIGNAL_OFF -> hide(listOf(signal))
            Kind.VPN_CHOICE -> sheet = CheckSheet.Vpn
            Kind.KEYBOARD_CHOICE -> sheet = CheckSheet.Keyboard
            Kind.SESSION -> scope.launch {
                withContext(Dispatchers.IO) { HidingGrants.ensure() }
                if (!HidingGrants.usageAccess()) {
                    toast(context.getString(R.string.hc_toast_usage))
                    SettingsPage.UsageAccess.launch(context)
                }
                refresh++
            }
            else -> Unit
        }
    }

    val p = page
    val name = p?.label ?: label
    val floating = design == Design.ONEUI || design == Design.EXPRESSIVE

    val seen = p?.seen.orEmpty()
    val changed = p?.changed.orEmpty()
    val easy = seen.filterValues { it == Kind.LIST || it == Kind.SIGNAL_OFF }.keys
    val stale = p != null && (p.old || changed.isNotEmpty())
    val tested = p?.result != null
    // One main button at a time: fix first while one tap fixes something, else test again.
    val hideAll = tested && easy.size > 1 && changed.isEmpty()
    val canTest = running && p?.blocker == null && run == null && !asked

    val actions: List<ProtoAction> = when {
        mine != null -> listOf(
            ProtoAction(
                stringResource(R.string.hc_stop), ProtoIcons.stop, ProtoBtnKind.TONAL,
                enabled = !asked && mine.phase != HidingCheck.Phase.RESTORING
            ) { stop() }
        )
        p == null -> emptyList()
        !tested -> listOf(ProtoAction(stringResource(R.string.hc_test), ProtoIcons.hcheck, ProtoBtnKind.PRIMARY, canTest) { test() })
        else -> listOfNotNull(
            if (hideAll) ProtoAction(
                stringResource(R.string.hc_hide_all, easy.size), ProtoIcons.hiding, ProtoBtnKind.PRIMARY,
                enabled = running && p.blocker != HidingCheck.Blocker.Off
            ) { hide(easy, context.getString(R.string.hc_toast_hidden, name)) } else null,
            ProtoAction(
                stringResource(R.string.hc_test_again), ProtoIcons.hcheck,
                if (hideAll || !(stale || seen.isNotEmpty())) ProtoBtnKind.TONAL else ProtoBtnKind.PRIMARY, canTest
            ) { test() }
        )
    }

    val hero: @Composable (ImageVector, String, String, ProtoTone) -> Unit = { icon, title, plain, tone ->
        ProtoBlock {
            ProtoHero(
                tallTitle = true,
                icon = icon, title = title, plain = plain, tone = tone,
                accent = LocalDesignColors.current.hide, amberIcon = true,
                actions = if (floating || actions.isEmpty()) null else ({
                    actions.forEach { a ->
                        ProtoButton(
                            a.label, a.onClick, Modifier.weight(1f), kind = a.kind, icon = a.icon, enabled = a.enabled,
                            onColor = design == Design.BENTO && tone != ProtoTone.OFF,
                            solid = a.kind == ProtoBtnKind.PRIMARY && tested
                        )
                    }
                })
            )
        }
    }

    CheckTheme {
        CheckFrame(
            title = name, running = running, testing = mine != null, bottomPadding = bottomPadding, onBack = onBack,
            stopNoteBottom = if (design == Design.APPLE) 12.dp else protoStopNoteBottom(),
            floatCount = if (floating) actions.size else 0,
            floats = { if (floating) ProtoFloatActions(actions, bottomPadding) }
        ) {
            if (mine != null) {
                item("run") {
                    hero(ProtoIcons.hcheck, stringResource(R.string.hc_run_title, name), stringResource(R.string.hc_run_plain), ProtoTone.OK)
                }
                item("progress") { Progress(mine) }
                item("results") {
                    ProtoGroup(title = stringResource(R.string.hc_results), rows = Signal.entries.map { signal ->
                        {
                            val (icon, iconName) = signal.protoIcon()
                            ProtoRow(label = stringResource(signal.labelRes), lead = { ProtoRowIcon(icon, iconName) }) {
                                val kind = mine.done[signal]
                                if (kind != null) KindStatus(kind)
                                else if (mine.reading == signal) Spin()
                                else Status(stringResource(R.string.hc_waiting))
                            }
                        }
                    })
                }
                return@CheckFrame
            }
            if (p == null) return@CheckFrame

            when (p.blocker) {
                HidingCheck.Blocker.Off -> item("off") {
                    Warning(
                        stringResource(R.string.hc_off_title), stringResource(R.string.hc_off_plain, name),
                        act = stringResource(R.string.hc_fix_signal_off)
                    ) { change { Hiding.setOn(true) } }
                }
                HidingCheck.Blocker.Paused -> item("paused") {
                    Warning(
                        stringResource(R.string.hc_paused_title), stringResource(R.string.hc_paused_plain, name),
                        act = stringResource(R.string.hiding_resume), actIcon = ProtoIcons.play
                    ) {
                        sendHidingAction(context, Hiding.ACTION_RESUME_HIDING)
                        scope.launch { delay(400); refresh++ }
                    }
                }
                is HidingCheck.Blocker.Held -> item("held") {
                    Warning(
                        stringResource(R.string.hc_held_title, p.heldLabel), stringResource(R.string.hc_held_plain, p.heldLabel),
                        icon = ProtoIcons.grace, act = stringResource(R.string.hc_held_again)
                    ) { refresh++ }
                }
                null -> Unit
            }
            if (p.failed) item("failed") {
                Warning(stringResource(R.string.hc_failed_title), stringResource(R.string.hc_failed_plain))
            }
            notBack.forEach { signal ->
                item("notback-${signal.name}") {
                    val setting = stringResource(signal.labelRes)
                    Warning(
                        stringResource(R.string.hc_notback_title, setting), stringResource(R.string.hc_notback_plain),
                        act = stringResource(R.string.hc_notback_act), actIcon = ProtoIcons.restart
                    ) {
                        scope.launch {
                            HidingCheck.retryPutBack()
                            if (signal !in HidingCheck.notBack.value) toast(context.getString(R.string.hc_toast_back, setting))
                            refresh++
                        }
                    }
                }
            }

            val result = p.result
            if (result == null) {
                item("ready") {
                    hero(ProtoIcons.hcheck, stringResource(R.string.hc_ready_title, name), stringResource(R.string.hc_ready_plain), ProtoTone.OFF)
                }
                item("steps") {
                    ProtoGroup(title = stringResource(R.string.hc_steps), rows = listOf<@Composable () -> Unit>(
                        { StepRow(ProtoIcons.hiding, "hiding", stringResource(R.string.hc_step_hide), stringResource(R.string.hc_step_hide_plain, name)) },
                        { StepRow(ProtoIcons.eye, "eye", stringResource(R.string.hc_step_read), stringResource(R.string.hc_step_read_plain)) },
                        { StepRow(ProtoIcons.restart, "restart", stringResource(R.string.hc_step_back), stringResource(R.string.hc_step_back_plain)) }
                    ))
                }
                return@CheckFrame
            }

            item("done") {
                // "Tested today, 21:40": the same words, inside a sentence.
                val at = p.whenText.replaceFirstChar { it.lowercase() }
                when {
                    seen.isNotEmpty() -> hero(
                        ProtoIcons.eye,
                        pluralStringResource(R.plurals.hc_seen_title, seen.size, name, seen.size),
                        when {
                            stale -> stringResource(R.string.hc_seen_plain_old)
                            easy.size == seen.size -> pluralStringResource(R.plurals.hc_seen_plain_easy, seen.size, at)
                            else -> stringResource(R.string.hc_seen_plain, at)
                        },
                        ProtoTone.WARN
                    )
                    stale -> hero(
                        ProtoIcons.hcheck, stringResource(R.string.hc_stale_title), stringResource(R.string.hc_stale_plain, name), ProtoTone.OFF
                    )
                    else -> hero(
                        ProtoIcons.check, stringResource(R.string.hc_clean_title, name), stringResource(R.string.hc_clean_plain, at), ProtoTone.OK
                    )
                }
            }

            fun settings(key: String, title: @Composable () -> String, signals: List<Signal>) {
                if (signals.isNotEmpty()) item(key) {
                    ProtoGroup(title = title(), rows = signals.map { signal ->
                        {
                            val kind = seen[signal] ?: result.kinds.getValue(signal)
                            val (icon, iconName) = signal.protoIcon()
                            val fix = if (kind.seen) fixLabel(kind) else null
                            ProtoRow(
                                label = stringResource(signal.labelRes),
                                plain = if (kind.seen) whyText(kind, signal, name) else unseenText(kind, signal, result.safeKeyboard),
                                lead = { ProtoRowIcon(icon, iconName) },
                                below = if (fix == null) null else ({
                                    ProtoButton(
                                        stringResource(fix), { fix(signal, kind) }, Modifier.padding(top = 8.dp),
                                        small = true, enabled = running
                                    )
                                }),
                                onClick = { sheet = CheckSheet.Setting(signal) },
                            ) { KindStatus(kind); ProtoChevron() }
                        }
                    })
                }
            }

            settings("seen", { stringResource(R.string.hc_group_seen, name) }, Signal.entries.filter { it in seen })
            if (changed.isNotEmpty()) item("changed") {
                ProtoGroup(title = stringResource(R.string.hc_group_changed), rows = changed.map { signal ->
                    {
                        val (icon, iconName) = signal.protoIcon()
                        ProtoRow(
                            label = stringResource(signal.labelRes), plain = stringResource(R.string.hc_changed_plain),
                            lead = { ProtoRowIcon(icon, iconName) },
                        ) { Status(stringResource(R.string.hc_not_tested)) }
                    }
                })
            }
            settings(
                "hidden", { stringResource(R.string.hc_group_hidden, name) },
                Signal.entries.filter { result.kinds[it] == Kind.OK || result.kinds[it] == Kind.SYS }
            )
            settings("none", { stringResource(R.string.hc_group_none) }, Signal.entries.filter { result.kinds[it] == Kind.NONE })

            item("opens") {
                ProtoGroup(title = stringResource(R.string.hc_group_opens, name), rows = listOf<@Composable () -> Unit>(
                    {
                        OpensRow(
                            ProtoIcons.restart, "restart", stringResource(R.string.hiding_restart_on_open),
                            stringResource(if (p.restartOnOpen) R.string.hc_restart_on else R.string.hc_restart_off), p.restartOnOpen
                        ) { onOpenDetail(Detail.HIDING) }
                    },
                    {
                        OpensRow(
                            ProtoIcons.display, "display", stringResource(R.string.proto_hiding_drop_computers),
                            stringResource(if (p.dropComputers) R.string.hc_drop_on else R.string.hc_drop_off), p.dropComputers
                        ) { onOpenDetail(Detail.HIDING) }
                    }
                ))
            }
            item("foot") {
                val side = when (design) { Design.BENTO -> 24.dp; Design.APPLE -> 36.dp; Design.ONEUI -> 44.dp; Design.EXPRESSIVE -> 28.dp }
                val size = if (design == Design.BENTO) 12.5.sp else 13.sp
                Text(
                    stringResource(R.string.hc_foot, name), fontSize = size, lineHeight = size * 1.4f,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = side, end = side, bottom = 16.dp)
                )
            }
        }

        when (val s = sheet) {
            null -> Unit
            is CheckSheet.Setting -> p?.result?.let { result ->
                SettingSheet(
                    signal = s.signal, kind = seen[s.signal] ?: result.kinds.getValue(s.signal), result = result, name = name,
                    running = running, onDismiss = { sheet = null }, onFix = { fix(s.signal, it) },
                    onOpen = { d -> sheet = null; onOpenDetail(d) }
                )
            }
            CheckSheet.Vpn -> VpnSheet(seed != null, { sheet = null }) { pkg ->
                sheet = null
                if (seed == null) change { Hiding.chooseVpnClient(pkg) }
            }
            CheckSheet.Keyboard -> KeyboardSheet(seed != null, { sheet = null }) { id ->
                sheet = null
                if (seed == null) change { Hiding.chooseSafeKeyboard(id) }
            }
        }
    }
}

private const val BLOCKER_POLL_MS = 2_000L

/** A note with an amber icon: what stands in the way of a test, or what went wrong in the last one. */
@Composable
private fun Warning(
    title: String,
    text: String,
    icon: ImageVector = ProtoIcons.warn,
    act: String? = null,
    actIcon: ImageVector? = null,
    onAct: () -> Unit = {}
) = ProtoBlock {
    ProtoNote(
        text, title = title, icon = icon, iconTint = protoWarn(),
        actions = if (act == null) null else ({
            ProtoButton(
                act, onAct, kind = ProtoBtnKind.PRIMARY, icon = actIcon, small = true,
                minHeight = if (LocalDesign.current == Design.BENTO) 34.dp else null
            )
        })
    )
}

/** `.hc-prog`: what the test is doing, over a thin bar. */
@Composable
private fun Progress(run: HidingCheck.Run) {
    val step = when (run.phase) {
        HidingCheck.Phase.HIDING -> 0
        HidingCheck.Phase.READING -> (run.reading?.let(Signal.entries::indexOf) ?: 0) + 1
        HidingCheck.Phase.RESTORING -> Signal.entries.size
    }
    ProtoBlock {
        Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 4.dp)) {
            Text(
                when (run.phase) {
                    HidingCheck.Phase.HIDING -> stringResource(R.string.hc_run_hiding)
                    HidingCheck.Phase.READING -> stringResource(R.string.hc_run_reading, run.reading?.let { stringResource(it.labelRes) }.orEmpty())
                    HidingCheck.Phase.RESTORING -> stringResource(R.string.hc_run_back)
                },
                fontSize = 14.sp, lineHeight = 19.6.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            )
            Box(
                Modifier.padding(top = 8.dp).fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp))
                    .background(LocalDesignColors.current.techBackground)
            ) {
                Box(Modifier.fillMaxWidth((8 + step * 13) / 100f).height(3.dp).background(MaterialTheme.colorScheme.primary))
            }
        }
    }
}

@Composable
private fun StepRow(icon: ImageVector, iconName: String, label: String, plain: String) =
    ProtoRow(label = label, plain = plain, lead = { ProtoRowIcon(icon, iconName) })

@Composable
private fun OpensRow(icon: ImageVector, iconName: String, label: String, plain: String, on: Boolean, onClick: () -> Unit) =
    ProtoRow(label = label, plain = plain, lead = { ProtoRowIcon(icon, iconName) }, onClick = onClick) {
        ProtoValue(stringResource(if (on) R.string.proto_on else R.string.proto_off))
        ProtoChevron()
    }

/* ---------- sheets ---------- */

/** One setting: what it is on the phone, what the app reads, and the way to change it. */
@Composable
private fun SettingSheet(
    signal: Signal,
    kind: Kind,
    result: HidingCheck.Result,
    name: String,
    running: Boolean,
    onDismiss: () -> Unit,
    onFix: (Kind) -> Unit,
    onOpen: (Detail) -> Unit
) {
    val setting = stringResource(signal.labelRes)
    val onPhone = phoneText(signal, result.phone[signal])
    ProtoMenuSheet(
        bodyText = true,
        title = setting,
        plain = when {
            kind.seen -> whyText(kind, signal, name)
            kind == Kind.NONE -> stringResource(R.string.hc_row_none)
            kind == Kind.SYS -> stringResource(R.string.hc_sys)
            else -> stringResource(R.string.hc_row_hidden, name)
        },
        doneLabel = stringResource(R.string.proto_close),
        onDismiss = onDismiss
    ) {
        ProtoMenuSection {
            ProtoMenuRows {
                ProtoRow(label = stringResource(R.string.hc_row_phone), modifier = Modifier.heightIn(min = sheetRowHeight()), padding = PaddingValues(vertical = 9.dp)) { ProtoValue(onPhone) }
                ProtoRow(
                    label = stringResource(R.string.hc_row_app, name), modifier = Modifier.heightIn(min = sheetRowHeight()).protoMenuSep(true),
                    padding = PaddingValues(vertical = 9.dp)
                ) { ProtoValue(if (kind.seen || kind == Kind.NONE) onPhone else hiddenText(signal, result.safeKeyboard)) }
            }
        }
        ProtoMenuSection {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val fix = if (kind.seen) fixLabel(kind) else null
                if (fix != null) ProtoButton(
                    stringResource(fix), { onFix(kind) }, Modifier.fillMaxWidth(), kind = ProtoBtnKind.PRIMARY,
                    minHeight = protoSheetButtonHeight(), enabled = running, sheet = true
                )
                val detail = AppToggleFeature.entries.firstOrNull { it.signal == signal }?.let { Detail.of(it) }
                if (detail != null) ProtoButton(
                    stringResource(R.string.hc_row_open, setting), { onOpen(detail) }, Modifier.fillMaxWidth(),
                    minHeight = protoSheetButtonHeight(), sheet = true
                )
            }
        }
    }
}

@Composable
private fun ChoiceSheet(title: String, plain: String, choices: List<Pair<String, String>>?, empty: String, onDismiss: () -> Unit, onPick: (String) -> Unit) {
    ProtoMenuSheet(bodyText = true, title = title, plain = plain, doneLabel = stringResource(android.R.string.cancel), onDismiss = onDismiss) {
        ProtoMenuSection {
            ProtoMenuRows {
                if (choices?.isEmpty() == true) ProtoRow(label = empty, modifier = Modifier.heightIn(min = sheetRowHeight()), padding = PaddingValues(vertical = 9.dp))
                choices.orEmpty().forEachIndexed { i, (id, label) ->
                    ProtoRow(
                        label = label, modifier = Modifier.heightIn(min = sheetRowHeight()).protoMenuSep(i > 0), padding = PaddingValues(vertical = 9.dp),
                        onClick = { onPick(id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun VpnSheet(sample: Boolean, onDismiss: () -> Unit, onPick: (String) -> Unit) {
    val context = LocalContext.current
    var apps by remember { mutableStateOf(if (sample) HidingCheckSeeds.vpnApps else null) }
    LaunchedEffect(Unit) {
        if (!sample) apps = withContext(Dispatchers.IO) { Hiding.vpnCandidates().map { it to labelOf(context, it) }.sortedBy { it.second.lowercase() } }
    }
    ChoiceSheet(stringResource(R.string.hc_vpn_title), stringResource(R.string.hc_vpn_plain), apps, stringResource(R.string.hc_none_vpn), onDismiss, onPick)
}

@Composable
private fun KeyboardSheet(sample: Boolean, onDismiss: () -> Unit, onPick: (String) -> Unit) {
    var keyboards by remember { mutableStateOf(if (sample) HidingCheckSeeds.keyboards else null) }
    LaunchedEffect(Unit) { if (!sample) keyboards = withContext(Dispatchers.IO) { Hiding.enabledKeyboards() } }
    ChoiceSheet(
        stringResource(R.string.hiding_kbd_safe), stringResource(R.string.hiding_kbd_pick_plain),
        keyboards?.map { it.id to it.label }, stringResource(R.string.hiding_kbd_pick_empty), onDismiss, onPick
    )
}
