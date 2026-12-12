package moe.shizuku.manager.ui.screen

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import moe.shizuku.manager.R
import moe.shizuku.manager.ui.component.Contributor
import moe.shizuku.manager.ui.component.ContributorDetailsDialog
import moe.shizuku.manager.ui.component.ContributorWall
import moe.shizuku.manager.ui.component.ProtoBlock
import moe.shizuku.manager.ui.component.ProtoIcons
import moe.shizuku.manager.ui.component.TopAppBar

/**
 * One UI's Contributors page, opened from the Settings row. The other designs keep the folding
 * credits section on the Settings screen itself.
 *
 * The prototype draws a commits-per-month chart here above a list of people. The app has no
 * per-month numbers, and the stock avatar wall already shows every contributor, so the wall takes
 * the chart's place and there is no second list: each person appears once, and a tap on a face
 * opens the same details dialog as before.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContributorsScreen(onBack: () -> Unit) {
    val contributors = rememberContributors()
    var selected by remember { mutableStateOf<Contributor?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(stringResource(R.string.settings_contributors)) },
            windowInsets = watchTopAppBarInsets(),
            navigationIcon = {
                IconButton(onClick = onBack) { Icon(ProtoIcons.back, contentDescription = null) }
            }
        )
        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
            item("wall") {
                ProtoBlock {
                    ContributorWall(
                        contributors = contributors,
                        onSelect = { selected = it },
                        modifier = Modifier.padding(top = 8.dp)
                    )
                    Text(
                        text = stringResource(R.string.settings_contributors_hint),
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                    )
                }
            }
        }
    }

    selected?.let { contributor ->
        ContributorDetailsDialog(contributor = contributor, onDismiss = { selected = null })
    }
}
