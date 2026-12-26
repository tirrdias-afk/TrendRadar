package kz.trendradar.app.ui.detail

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kz.trendradar.app.R
import kz.trendradar.app.domain.Comment
import kz.trendradar.app.domain.Story
import kz.trendradar.app.ui.common.CategoryLabel
import kz.trendradar.app.ui.common.ContentMaxWidth
import kz.trendradar.app.ui.common.LoadingState
import kz.trendradar.app.ui.common.label
import kz.trendradar.app.ui.common.SaveButton
import kz.trendradar.app.ui.common.storyMeta

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(viewModel: DetailViewModel, onBack: () -> Unit, onToggleSaved: (Story) -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val story = state.story
    Scaffold(
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = {
                    IconButton(onBack) { Icon(painterResource(R.drawable.ic_back), stringResource(R.string.back)) }
                },
                actions = {
                    if (story != null) {
                        ShareButton(story)
                        SaveButton(story.isSaved) { onToggleSaved(story) }
                    }
                },
            )
        },
    ) { padding ->
        if (story == null) {
            LoadingState(Modifier.padding(padding))
            return@Scaffold
        }
        LazyColumn(
            Modifier.fillMaxSize().padding(padding).imePadding(),
            contentPadding = PaddingValues(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            item(key = "header") { StoryHeader(story, viewModel::setRead, viewModel::setNote) }
            item(key = "status") { CommentsStatus(state, viewModel::loadComments) }
            items(state.comments, key = { it.id }) { CommentItem(it) }
        }
    }
}

/** Тақырып пен сілтемені мессенджерге немесе басқа қолданбаға жібереді. */
@Composable
private fun ShareButton(story: Story) {
    val context = LocalContext.current
    IconButton({
        val send = Intent(Intent.ACTION_SEND)
            .setType("text/plain")
            .putExtra(Intent.EXTRA_TEXT, "${story.title}\n${story.url ?: story.discussionUrl}")
        context.startActivity(Intent.createChooser(send, null))
    }) {
        Icon(painterResource(R.drawable.ic_share), stringResource(R.string.share))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StoryHeader(story: Story, onRead: (Boolean) -> Unit, onNote: (String) -> Unit) {
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    val noBrowser = stringResource(R.string.no_browser)
    val open = { url: String ->
        try {
            uriHandler.openUri(url)
        } catch (_: IllegalArgumentException) { // браузер жоқ немесе сілтеме бұзылған
            Toast.makeText(context, noBrowser, Toast.LENGTH_SHORT).show()
        }
    }
    Column(Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth().padding(horizontal = 20.dp)) {
        CategoryLabel(story)
        Text(story.title, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(vertical = 6.dp))
        Text(
            "${story.author} · ${storyMeta(story)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (!story.text.isNullOrBlank()) {
            HtmlText(story.text, Modifier.padding(top = 14.dp))
        }
        FlowRow(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (story.url != null) {
                Button({ open(story.url) }) { Text(stringResource(R.string.open_article)) }
            }
            OutlinedButton({ open(story.discussionUrl) }) { Text(stringResource(R.string.open_discussion)) }
        }
        if (story.isSaved) SavedTools(story, onRead, onNote)
    }
}

@Composable
private fun SavedTools(story: Story, onRead: (Boolean) -> Unit, onNote: (String) -> Unit) {
    // Өріс өз күйін ұстайды: Room жауабын күтсе, жылдам тергенде курсор секіріп кетер еді.
    var note by rememberSaveable(story.id) { mutableStateOf(story.note) }
    Column(Modifier.padding(top = 12.dp)) {
        Row(
            Modifier
                .toggleable(story.isRead, role = Role.Checkbox, onValueChange = onRead)
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Checkbox(checked = story.isRead, onCheckedChange = null)
            Text(stringResource(R.string.read), style = MaterialTheme.typography.bodyLarge)
        }
        OutlinedTextField(
            value = note,
            onValueChange = {
                note = it
                onNote(it)
            },
            label = { Text(stringResource(R.string.note)) },
            placeholder = { Text(stringResource(R.string.note_hint)) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun CommentsStatus(state: DetailUiState, onRetry: () -> Unit) {
    Column(
        Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.comments), style = MaterialTheme.typography.titleLarge)
            if (state.isLoading) {
                Spacer(Modifier.width(12.dp))
                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
            }
        }
        // Пікірлер кэште бар болса, қате туралы хабар оқуға кедергі жасамайды.
        if (state.error != null && state.comments.isEmpty()) {
            Text(
                stringResource(R.string.comments_not_loaded, stringResource(state.error.label)),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
            TextButton(onRetry, contentPadding = PaddingValues(0.dp)) { Text(stringResource(R.string.retry)) }
        } else if (!state.isLoading && state.comments.isEmpty()) {
            Text(
                stringResource(R.string.comments_empty),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}

@Composable
private fun CommentItem(comment: Comment) {
    // Терең жауаптар тар экранда сығылып қалмауы үшін шегініс 4 деңгеймен шектеледі.
    val indent = comment.depth.coerceAtMost(4) * 12
    Row(
        Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth().height(IntrinsicSize.Min)
            .padding(start = (20 + indent).dp, end = 20.dp, top = 12.dp),
    ) {
        if (comment.depth > 0) {
            Spacer(Modifier.width(2.dp).fillMaxHeight().background(MaterialTheme.colorScheme.outlineVariant))
            Spacer(Modifier.width(10.dp))
        }
        Column {
            Text(comment.author, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
            HtmlText(comment.html)
        }
    }
}

@Composable
private fun HtmlText(html: String, modifier: Modifier = Modifier) {
    val linkColor = MaterialTheme.colorScheme.primary
    val text = remember(html, linkColor) {
        AnnotatedString.fromHtml(
            // HackerNews <p> тегін жаппайды; <br> артық бос жолсыз абзац береді.
            html.replace("<p>", "<br><br>").replace("</p>", ""),
            linkStyles = TextLinkStyles(SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline)),
        )
    }
    Text(text, style = MaterialTheme.typography.bodyMedium, modifier = modifier)
}
