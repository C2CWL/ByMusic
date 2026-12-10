package c2cw.bymusic.feature.kugou.presentation

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import c2cw.bymusic.R
import c2cw.bymusic.feature.kugou.data.KugouAccount
import c2cw.bymusic.feature.kugou.data.KugouApi
import c2cw.bymusic.feature.kugou.data.KugouError
import c2cw.bymusic.feature.kugou.data.KugouNotice
import c2cw.bymusic.feature.kugou.data.KugouSms
import c2cw.bymusic.feature.kugou.data.QrTicket
import c2cw.bymusic.feature.kugou.data.SmsResult
import c2cw.bymusic.feature.kugou.data.validMobile
import c2cw.bymusic.feature.kugou.data.validSmsCode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal data class KugouState(
    val busy: Boolean = true,
    val smsMode: Boolean = true,
    val mobile: String = "",
    val code: String = "",
    val sentTo: String? = null,
    val seconds: Int = 0,
    val accounts: List<String> = emptyList(),
    val selected: String? = null,
    val qr: QrTicket? = null,
    val notice: KugouNotice? = null,
)

internal class KugouViewModel(
    private val account: KugouAccount,
    private val api: KugouApi,
) : ViewModel() {
    private val sms = KugouSms(api)
    private val _state = MutableStateFlow(KugouState())
    val state = _state.asStateFlow()
    val sessionState = account.sessionState
    val reward = account.reward
    val auto = account.auto
    private var qrDeadline = 0L

    init { operation { account.load() } }

    private fun operation(block: suspend () -> Unit) {
        _state.update { it.copy(busy = true, notice = null) }
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: KugouError) {
                _state.update { it.copy(notice = KugouNotice(e.resource, e.args)) }
            } catch (_: Exception) {
                _state.update { it.copy(notice = KugouNotice(R.string.kugou_storage_error)) }
            } finally {
                _state.update { it.copy(busy = false) }
            }
        }
    }

    fun mode(sms: Boolean) = _state.update { it.copy(smsMode = sms, qr = null, code = "", accounts = emptyList(), selected = null, notice = null) }
    fun mobile(value: String) {
        if (value.length <= 11 && value.all { it in '0'..'9' }) {
            _state.update { it.copy(mobile = value, code = "", accounts = emptyList(), selected = null) }
        }
    }
    fun code(value: String) {
        if (value.length <= 8 && value.all { it in '0'..'9' }) {
            _state.update { it.copy(code = value, accounts = emptyList(), selected = null) }
        }
    }
    fun select(user: String) = _state.update { it.copy(selected = user) }

    fun send() {
        val current = _state.value
        if (current.busy || current.seconds > 0 || !validMobile(current.mobile)) return
        _state.update { it.copy(seconds = 60, sentTo = null, code = "", accounts = emptyList(), selected = null) }
        val end = SystemClock.elapsedRealtime() + 60_000
        viewModelScope.launch {
            while (_state.value.seconds > 0) {
                delay(500)
                val seconds = ((end - SystemClock.elapsedRealtime() + 999) / 1000).coerceAtLeast(0).toInt()
                _state.update { it.copy(seconds = seconds) }
            }
        }
        operation {
            sms.send(current.mobile)
            _state.update { it.copy(sentTo = current.mobile, notice = KugouNotice(R.string.kugou_sms_sent)) }
        }
    }

    fun signIn() {
        val current = _state.value
        if (current.busy || current.sentTo != current.mobile || !validSmsCode(current.code) ||
            (current.accounts.isNotEmpty() && current.selected == null)) return
        operation {
            when (val result = sms.login(current.mobile, current.code, current.selected)) {
                is SmsResult.SelectAccount -> _state.update {
                    it.copy(accounts = result.users, selected = null, notice = KugouNotice(R.string.kugou_choose_account))
                }
                is SmsResult.LoggedIn -> {
                    account.save(result.session)
                    _state.update { KugouState(busy = true, seconds = it.seconds) }
                }
            }
        }
    }

    fun getQr() {
        if (_state.value.busy) return
        _state.update { it.copy(qr = null) }
        operation {
            val ticket = api.createQr()
            qrDeadline = SystemClock.elapsedRealtime() + 180_000
            _state.update { it.copy(qr = ticket, notice = KugouNotice(R.string.kugou_waiting_qr)) }
        }
    }

    suspend fun pollQr(ticket: QrTicket) {
        while (_state.value.qr === ticket) {
            delay(3_000)
            try {
                val (status, loggedIn) = if (SystemClock.elapsedRealtime() < qrDeadline) api.checkQr(ticket) else 0 to null
                if (_state.value.qr !== ticket) return
                when (status) {
                    0 -> {
                        _state.update { it.copy(qr = null, notice = KugouNotice(R.string.kugou_qr_expired)) }
                        return
                    }
                    2 -> _state.update { it.copy(notice = KugouNotice(R.string.kugou_confirm_qr)) }
                    4 -> {
                        _state.update { it.copy(qr = null) }
                        operation { account.save(requireNotNull(loggedIn)) }
                        return
                    }
                }
            } catch (e: KugouError) {
                if (_state.value.qr === ticket) _state.update { it.copy(qr = null, notice = KugouNotice(e.resource, e.args)) }
                return
            }
        }
    }

    fun setAuto(value: Boolean) = operation {
        account.setAuto(value)
        if (value) account.claim(automatic = true)
    }
    fun claim() = operation { account.claim() }
    fun logout() = operation { account.logout() }
}
