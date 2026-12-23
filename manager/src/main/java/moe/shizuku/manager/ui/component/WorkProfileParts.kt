package moe.shizuku.manager.ui.component

import android.content.Context
import android.content.pm.PackageInfo
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import moe.shizuku.manager.R
import moe.shizuku.manager.ShizukuSettings
import moe.shizuku.manager.manage.WorkProfiles

/**
 * The work profile's pieces shared by every app list: the briefcase glyph, the Work badge, the
 * orange briefcase on a work copy's avatar, the Profile filter and the notes above a list.
 * Prototype: prototypes/engine/features/f5-workprofile.js.
 */
object WorkIcons {
    /** `ICONS.work` of the prototype: a briefcase. */
    val work: ImageVector by lazy {
        val b = ImageVector.Builder("work", 24.dp, 24.dp, 24f, 24f)
        listOf(
            "M5,7h14a2,2 0 0 1 2,2v9a2,2 0 0 1 -2,2h-14a2,2 0 0 1 -2,-2v-9a2,2 0 0 1 2,-2z",
            "M9 7V5a1 1 0 0 1 1-1h4a1 1 0 0 1 1 1v2M3 13h18",
        ).forEach {
            b.addPath(
                pathData = addPathNodes(it), fill = null, stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
            )
        }
        b.build()
    }

    /** The avatar overlay's glyph: a thicker briefcase without the middle line. */
    val workSmall: ImageVector by lazy {
        val b = ImageVector.Builder("work-small", 24.dp, 24.dp, 24f, 24f)
        listOf("M5,7h14a2,2 0 0 1 2,2v9a2,2 0 0 1 -2,2h-14a2,2 0 0 1 -2,-2v-9a2,2 0 0 1 2,-2z", "M9 7V5h6v2").forEach {
            b.addPath(
                pathData = addPathNodes(it), fill = null, stroke = SolidColor(Color.White),
                strokeLineWidth = 2.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
            )
        }
        b.build()
    }
}

/** The Profile section of the list filter sheets. */
enum class ProfileFilter {
    ALL, PERSONAL, WORK;

    fun keeps(pi: PackageInfo): Boolean = when (this) {
        ALL -> true
        PERSONAL -> !WorkProfiles.isWork(pi)
        WORK -> WorkProfiles.isWork(pi)
    }

    companion object {
        /** The debug seed's starting filter, or All. */
        fun initial(): ProfileFilter = when (WorkProfiles.seed?.profile) {
            "work" -> WORK
            "personal" -> PERSONAL
            else -> ALL
        }
    }
}

/** What a list knows about the phone's other users. */
data class WorkState(
    /** A work profile exists and its apps are listed (Shizuku is running). */
    val live: Boolean = false,
    /** Its apps are paused. */
    val paused: Boolean = false,
    /** A work profile was seen before, so the stopped note can say where its apps went. */
    val seen: Boolean = false,
)

private const val KEY_SEEN = "work_profile_seen"

/** Reads the work profile's state off the main thread, again whenever [keys] change. */
@Composable
fun rememberWorkState(vararg keys: Any?): WorkState {
    val context = LocalContext.current
    val state by produceState(WorkState(seen = seenBefore()), *keys) {
        value = withContext(Dispatchers.IO) { readWorkState(context) }
    }
    return state
}

private fun seenBefore(): Boolean =
    WorkProfiles.seed != null || runCatching { ShizukuSettings.getPreferences().getBoolean(KEY_SEEN, false) }.getOrDefault(false)

fun readWorkState(context: Context): WorkState {
    val others = WorkProfiles.otherUsers()
    if (others.isNotEmpty() && WorkProfiles.seed == null) {
        runCatching { ShizukuSettings.getPreferences().edit().putBoolean(KEY_SEEN, true).apply() }
    }
    return WorkState(
        live = others.isNotEmpty(),
        paused = others.any { WorkProfiles.isPaused(context, it) },
        seen = others.isNotEmpty() || seenBefore(),
    )
}

/** The Work badge text of a row: "Work", "Work · paused" or "Work · removed". */
@Composable
fun workBadge(paused: Boolean, removed: Boolean = false): String = stringResource(
    when {
        removed -> R.string.wp_badge_removed
        paused -> R.string.wp_badge_paused
        else -> R.string.wp_badge
    }
)

/** `.row.wp-row .av::after`: an orange briefcase on the avatar's bottom-right corner. */
@Composable
fun WorkAvatar(work: Boolean, content: @Composable () -> Unit) {
    if (!work) {
        content()
        return
    }
    Box {
        content()
        Box(
            Modifier
                .align(Alignment.BottomEnd)
                .offset(4.dp, 4.dp)
                .size(16.dp)
                .background(Color(0xFFE8710A), CircleShape)
                .border(2.dp, MaterialTheme.colorScheme.surfaceContainerLowest, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(WorkIcons.workSmall, null, Modifier.size(9.dp), tint = Color.White)
        }
    }
}

/** The Profile chips of a list filter sheet, with their counts and the one-line explanation. */
@Composable
fun ProfileFilterSection(filter: ProfileFilter, apps: List<PackageInfo>, onPick: (ProfileFilter) -> Unit) {
    val work = apps.count { WorkProfiles.isWork(it) }
    ProtoMenuSection(stringResource(R.string.wp_profile_section)) {
        ProtoChips {
            ProtoChip(stringResource(R.string.wp_profile_all, apps.size), filter == ProfileFilter.ALL, { onPick(ProfileFilter.ALL) })
            ProtoChip(stringResource(R.string.wp_profile_personal, apps.size - work), filter == ProfileFilter.PERSONAL, { onPick(ProfileFilter.PERSONAL) })
            ProtoChip(stringResource(R.string.wp_profile_work, work), filter == ProfileFilter.WORK, { onPick(ProfileFilter.WORK) })
        }
        Text(
            stringResource(R.string.wp_profile_note),
            fontSize = 13.sp, lineHeight = 18.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}

/**
 * The notes a list gains (prototype `wpNotes`): where work apps went while Shizuku is stopped,
 * a paused work profile, and the active Profile filter with Show all. Each in its own block.
 */
@Composable
fun WorkListNotes(state: WorkState, running: Boolean, filter: ProfileFilter, onShowAll: () -> Unit) {
    if (state.seen && !running) ProtoBlock {
        ProtoNote(stringResource(R.string.wp_stopped_note), icon = WorkIcons.work)
    }
    if (state.live && running && state.paused) ProtoBlock {
        ProtoNote(
            stringResource(R.string.wp_paused_list), title = stringResource(R.string.wp_paused_title),
            icon = WorkIcons.work, iconTint = protoWarn()
        )
    }
    if (state.live && running && filter != ProfileFilter.ALL) ProtoBlock {
        ProtoNote(
            stringResource(if (filter == ProfileFilter.WORK) R.string.wp_filter_note_work else R.string.wp_filter_note_personal),
            icon = ProtoIcons.filter,
            actions = { ProtoButton(stringResource(R.string.wp_show_all), onShowAll, kind = ProtoBtnKind.TONAL, small = true) }
        )
    }
}

/** The empty line of a list the Profile filter emptied. */
@Composable
fun profileEmptyText(filter: ProfileFilter): String? = when (filter) {
    ProfileFilter.WORK -> stringResource(R.string.wp_empty_work)
    ProfileFilter.PERSONAL -> stringResource(R.string.wp_empty_personal)
    ProfileFilter.ALL -> null
}
