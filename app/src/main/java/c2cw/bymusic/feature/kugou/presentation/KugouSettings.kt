package c2cw.bymusic.feature.kugou.presentation

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import c2cw.bymusic.R
import c2cw.bymusic.feature.kugou.data.KugouNotice
import c2cw.bymusic.feature.kugou.data.validMobile
import c2cw.bymusic.feature.kugou.data.validSmsCode

@Composable
internal fun noticeText(notice: KugouNotice): String = if (notice.resource == R.string.kugou_service_error) {
    val operation = stringResource(notice.args[0] as Int)
    stringResource(notice.resource, operation, notice.args[1])
} else if (notice.args.isEmpty()) stringResource(notice.resource)
else stringResource(notice.resource, *notice.args.toTypedArray())

@Composable
internal fun KugouSettings(viewModel: KugouViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val session by viewModel.sessionState.collectAsStateWithLifecycle()
    val user = session.user
    val auto by viewModel.auto.collectAsStateWithLifecycle(initialValue = false)
    val reward by viewModel.reward.collectAsStateWithLifecycle()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle, state.qr) {
        val ticket = state.qr ?: return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) { viewModel.pollQr(ticket) }
    }
    val enabled = !state.busy
    Text(stringResource(R.string.kugou_service_scope))
    state.notice?.let { Text(noticeText(it)) }
    if (user != null) {
        Text(stringResource(R.string.kugou_signed_in, user.orEmpty()))
        reward?.let { Text(noticeText(it)) }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.kugou_auto), Modifier.weight(1f))
            Switch(checked = auto, onCheckedChange = viewModel::setAuto, enabled = enabled)
        }
        Button(onClick = viewModel::claim, enabled = enabled) { Text(stringResource(R.string.kugou_claim)) }
        TextButton(onClick = viewModel::logout, enabled = enabled) { Text(stringResource(R.string.kugou_logout)) }
        return
    }
    if (state.notice == null) reward?.let { Text(noticeText(it)) }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(enabled = enabled && !state.smsMode, onClick = { viewModel.mode(true) }) {
            Text(stringResource(R.string.kugou_sms_login))
        }
        TextButton(enabled = enabled && state.smsMode, onClick = { viewModel.mode(false) }) {
            Text(stringResource(R.string.kugou_qr_login))
        }
    }
    if (state.smsMode) {
        OutlinedTextField(state.mobile, viewModel::mobile, modifier = Modifier.fillMaxWidth(), enabled = enabled,
            label = { Text(stringResource(R.string.kugou_mobile)) }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone))
        OutlinedButton(onClick = viewModel::send, enabled = enabled && validMobile(state.mobile) && state.seconds == 0) {
            Text(if (state.seconds == 0) stringResource(R.string.kugou_send_code)
                else stringResource(R.string.kugou_send_again, state.seconds))
        }
        OutlinedTextField(state.code, viewModel::code, modifier = Modifier.fillMaxWidth(), enabled = enabled,
            label = { Text(stringResource(R.string.kugou_code)) }, singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword))
        state.accounts.forEach { candidate ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                RadioButton(selected = candidate == state.selected, enabled = enabled, onClick = { viewModel.select(candidate) })
                Text(stringResource(R.string.kugou_user_id, candidate))
            }
        }
        Button(onClick = viewModel::signIn, enabled = enabled && state.sentTo == state.mobile && validSmsCode(state.code) &&
            (state.accounts.isEmpty() || state.selected != null)) { Text(stringResource(R.string.kugou_sign_in)) }
    } else {
        Button(onClick = viewModel::getQr, enabled = enabled) { Text(stringResource(R.string.kugou_get_qr)) }
        val png = state.qr?.png
        val bitmap = remember(png) { png?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() } }
        bitmap?.let { Image(it, stringResource(R.string.kugou_qr_login), Modifier.size(216.dp)) }
    }
}
