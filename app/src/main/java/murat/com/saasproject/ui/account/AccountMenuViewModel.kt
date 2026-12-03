package murat.com.saasproject.ui.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import murat.com.saasproject.data.ServiceLocator
import murat.com.saasproject.data.repository.AuthRepository
import murat.com.saasproject.ui.common.Event
import murat.com.saasproject.util.PushTokenManager

sealed interface AccountMenuEvent {
    data object SignedOut : AccountMenuEvent
    data class Failure(val message: String?) : AccountMenuEvent
}

/** Hesap menüsü: yalnızca çıkış. */
class AccountMenuViewModel(
    private val authRepository: AuthRepository = ServiceLocator.authRepository
) : ViewModel() {

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _events = MutableStateFlow<Event<AccountMenuEvent>?>(null)
    val events: StateFlow<Event<AccountMenuEvent>?> = _events.asStateFlow()

    val currentUserEmail: String? get() = authRepository.currentUserEmail

    fun signOut(deviceId: String) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                PushTokenManager.removeToken(deviceId)
                _events.value = Event(AccountMenuEvent.SignedOut)
            } finally {
                _isLoading.value = false
            }
        }
    }
}
