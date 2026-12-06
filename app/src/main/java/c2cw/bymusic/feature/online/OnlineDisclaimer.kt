package c2cw.bymusic.feature.online

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.edit
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import c2cw.bymusic.R
import c2cw.bymusic.core.data.datastore.PreferencesKeys
import c2cw.bymusic.core.data.datastore.dataStore
import io.github.suqi8.coui.kmp.basic.Icon
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.layout.DialogButtonBar
import io.github.suqi8.coui.kmp.layout.DialogButtonBarAction
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.window.WindowDialog
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * "用在线音乐前，先看这几条" (mockup 06). Shown the first time the online page opens; after
 * "我知道了" it is not shown again and can be reread from Settings → 在线音乐使用说明.
 *
 * @param onDecline null when reread from settings (only one button then).
 */
@Composable
fun OnlineDisclaimerDialog(
    onAccept: () -> Unit,
    onDecline: (() -> Unit)?
) {
    val colors = COUITheme.colorScheme
    WindowDialog(
        show = true,
        onDismissRequest = { onDecline?.invoke() ?: onAccept() },
        title = stringResource(R.string.online_disclaimer_title),
        customContent = {
            Column(
                modifier = Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    Modifier.size(40.dp).background(colors.backgroundElevated, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(painterResource(R.drawable.shield), null, modifier = Modifier.size(22.dp), tint = colors.primary)
                }
                val first = stringResource(R.string.online_disclaimer_1_lead)
                val firstBold = stringResource(R.string.online_disclaimer_1_bold)
                val firstTail = stringResource(R.string.online_disclaimer_1_tail)
                Text(
                    buildAnnotatedString {
                        append("1. ")
                        append(first)
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(firstBold) }
                        append(firstTail)
                    },
                    style = COUITheme.textStyles.bodyM, color = colors.labelPrimary
                )
                listOf(
                    R.string.online_disclaimer_2,
                    R.string.online_disclaimer_3,
                    R.string.online_disclaimer_4,
                    R.string.online_disclaimer_5
                ).forEachIndexed { index, res ->
                    Text("${index + 2}. " + stringResource(res), style = COUITheme.textStyles.bodyM, color = colors.labelPrimary)
                }
            }
        },
    ) {
        DialogButtonBar(
            negative = onDecline?.let {
                DialogButtonBarAction(text = stringResource(R.string.online_disclaimer_decline), onClick = it)
            },
            positive = DialogButtonBarAction(
                text = stringResource(R.string.online_disclaimer_accept),
                recommended = true,
                onClick = onAccept,
            ),
        )
    }
}

/** null until the stored value is read, so the dialog never flashes for people who accepted. */
@Composable
fun rememberOnlineDisclaimerAccepted(): Boolean? {
    val context = LocalContext.current
    val flow: Flow<Boolean?> = remember(context) {
        context.dataStore.data.map { it[PreferencesKeys.ONLINE_DISCLAIMER_ACCEPTED] ?: false }
    }
    val accepted by flow.collectAsStateWithLifecycle(initialValue = null)
    return accepted
}

suspend fun android.content.Context.acceptOnlineDisclaimer() {
    dataStore.edit { it[PreferencesKeys.ONLINE_DISCLAIMER_ACCEPTED] = true }
}
