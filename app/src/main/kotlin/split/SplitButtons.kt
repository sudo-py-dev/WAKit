package com.wakit.app.split

import android.text.format.Formatter
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.wakit.app.R
import com.wakit.app.ui.Beside
import com.wakit.app.ui.MainButton
import com.wakit.app.ui.SideButton
import com.wakit.app.ui.theme.Space

/** What the person can do now. One main button, whatever happens. */
@Composable
fun SplitButtons(
    state: SplitState,
    hasWhatsApp: Boolean,
    actions: SplitActions,
) = Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(Space.s), Alignment.CenterHorizontally) {
    val work = state.work
    when {
        state.isBusy -> Busy(state, actions.onCancel)
        work is Work.Stopped -> Stopped(state, work, hasWhatsApp, actions)
        else -> Ready(state, hasWhatsApp, actions)
    }
}

@Composable
private fun Busy(
    state: SplitState,
    onCancel: () -> Unit,
) {
    val total = state.job?.parts?.size ?: 0
    val text =
        when (val work = state.work) {
            is Work.Making -> stringResource(R.string.part_of, work.part, total)
            else -> stringResource(R.string.saving)
        }
    Text(text, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = MaterialTheme.typography.titleMedium)
    LinearProgressIndicator({ state.progress }, Modifier.fillMaxWidth().padding(vertical = Space.s))
    Quiet(stringResource(R.string.you_can_leave))
    SideButton(R.drawable.ic_close, stringResource(R.string.cancel), onCancel)
}

@Composable
private fun Quiet(text: String) =
    Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)

@Composable
private fun Ready(
    state: SplitState,
    hasWhatsApp: Boolean,
    actions: SplitActions,
) {
    val job = state.job ?: return
    if (job.saved) Quiet(stringResource(R.string.saved_in_gallery))
    if (hasWhatsApp) {
        MainButton(R.drawable.ic_send, sendText(job), actions.onSend)
        if (job.saved) {
            OtherVideo(actions)
        } else {
            Beside(
                { SideButton(R.drawable.ic_download, stringResource(R.string.save), actions.onSave, it) },
                { OtherVideo(actions, it) },
            )
        }
    } else {
        MainButton(
            R.drawable.ic_download,
            stringResource(R.string.save_to_gallery),
            actions.onSave,
            enabled = !job.saved,
        )
        OtherVideo(actions)
    }
}

/** WhatsApp takes only so many at once, and then the button says which ones go now. */
@Composable
internal fun sendText(job: SplitJob): String {
    val group = nextGroup(job.sent, job.parts.size)
    val isAll = group.first == 1 && group.last == job.parts.size
    return if (isAll) {
        stringResource(R.string.send_to_whatsapp)
    } else {
        stringResource(R.string.send_group, group.first, group.last)
    }
}

@Composable
private fun OtherVideo(
    actions: SplitActions,
    modifier: Modifier = Modifier,
) = SideButton(R.drawable.ic_video_library, stringResource(R.string.other_video), actions.onChoose, modifier)

@Composable
private fun Stopped(
    state: SplitState,
    work: Work.Stopped,
    hasWhatsApp: Boolean,
    actions: SplitActions,
) {
    val job = state.job ?: return
    val again = if (job.next == Next.SAVE || !hasWhatsApp) actions.onSave else actions.onSend
    Text(
        messageFor(work.problem, work.missingBytes),
        Modifier.padding(bottom = Space.s).semantics { liveRegion = LiveRegionMode.Polite },
        color = MaterialTheme.colorScheme.error,
        textAlign = TextAlign.Center,
    )
    when (work.problem) {
        Problem.VIDEO_GONE, Problem.NOT_A_VIDEO, Problem.CANNOT_DECODE ->
            return MainButton(R.drawable.ic_video_library, stringResource(R.string.choose_another), actions.onChoose)
        Problem.TOO_SHARP -> {
            val lower = if (job.quality == Quality.ORIGINAL) Quality.P1080 else Quality.P720
            MainButton(R.drawable.ic_high_quality, stringResource(R.string.use_quality, stringResource(lower.label)), {
                actions.onQuality(lower)
                again()
            })
        }
        else -> MainButton(R.drawable.ic_refresh, stringResource(R.string.try_again), again)
    }
    OtherVideo(actions)
}

@Composable
fun messageFor(
    problem: Problem,
    missingBytes: Long = 0,
): String =
    when (problem) {
        Problem.NOT_A_VIDEO -> stringResource(R.string.problem_not_a_video)
        Problem.VIDEO_GONE -> stringResource(R.string.problem_gone)
        Problem.NO_SPACE ->
            if (missingBytes > 0) {
                stringResource(
                    R.string.problem_space,
                    Formatter.formatShortFileSize(LocalContext.current, missingBytes),
                )
            } else {
                stringResource(R.string.problem_space_copy)
            }
        Problem.TOO_SHARP -> stringResource(R.string.problem_sharp)
        Problem.CANNOT_DECODE -> stringResource(R.string.problem_decode)
        Problem.CANNOT_SAVE -> stringResource(R.string.problem_save)
        Problem.FAILED -> stringResource(R.string.problem_failed)
    }
