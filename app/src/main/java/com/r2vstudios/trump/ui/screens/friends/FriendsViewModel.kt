package com.r2vstudios.trump.ui.screens.friends

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.r2vstudios.trump.data.firebase.FriendAction
import com.r2vstudios.trump.data.firebase.FriendList
import com.r2vstudios.trump.data.firebase.FriendPlayer
import com.r2vstudios.trump.data.firebase.FriendsRepository
import com.r2vstudios.trump.data.firebase.friendError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal data class FriendsUiState(
    val list: FriendList? = null,
    val loadFailed: Boolean = false,
    val busy: Boolean = false,
    val searchResult: FriendPlayer? = null,
    val error: Int? = null
)

internal class FriendsViewModel(uid: String) : ViewModel() {
    private val repository = FriendsRepository(uid)
    private val _state = MutableStateFlow(FriendsUiState())
    val state = _state.asStateFlow()
    private var observer: Job? = null

    init {
        observe()
    }

    fun observe() {
        observer?.cancel()
        _state.update { it.copy(loadFailed = false) }
        observer = viewModelScope.launch {
            try {
                repository.observe().collect { list ->
                    _state.update { it.copy(list = list) }
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _state.update { it.copy(loadFailed = true) }
            }
        }
    }

    fun clearSearch() {
        _state.update { it.copy(searchResult = null, error = null) }
    }

    fun clearError() {
        _state.update { it.copy(error = null) }
    }

    fun claim(username: String) = perform { repository.claim(username) }

    fun search(username: String) = perform {
        val result = repository.search(username)
        _state.update { it.copy(searchResult = result) }
    }

    fun change(action: FriendAction, player: FriendPlayer) = perform {
        repository.change(action, player.uid)
        if (action == FriendAction.BLOCK || action == FriendAction.DECLINE || action == FriendAction.REMOVE) {
            clearSearch()
        }
    }

    fun invite(player: FriendPlayer, roomCode: String, onSent: () -> Unit) = perform {
        repository.invite(player.uid, roomCode)
        onSent()
    }

    private fun perform(action: suspend () -> Unit) {
        if (_state.value.busy) return
        _state.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            try {
                action()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _state.update { it.copy(error = error.friendError()) }
            } finally {
                _state.update { it.copy(busy = false) }
            }
        }
    }
}
