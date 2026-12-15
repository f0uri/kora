package com.youssef.kora.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.youssef.kora.BuildConfig
import com.youssef.kora.data.Channel
import com.youssef.kora.data.KoraRepository
import com.youssef.kora.data.Match
import com.youssef.kora.data.UpdateChecker
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class HomeViewModel(
    private val repository: KoraRepository = KoraRepository(),
    private val updateChecker: UpdateChecker = UpdateChecker(),
) : ViewModel() {

    data class UiState(
        val loading: Boolean = true,
        val refreshing: Boolean = false,
        val matches: List<Match> = emptyList(),
        val channels: List<Channel> = emptyList(),
        val matchesFailed: Boolean = false,
        val matchesStale: Boolean = false,
        val channelsFailed: Boolean = false,
        val channelsLoading: Boolean = true,
        val lastUpdatedMillis: Long? = null,
        val update: UpdateChecker.Update? = null,
    )

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    private var checkingUpdate = false

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, channelsLoading = true) }
            val matches = async { repository.loadMatches() }
            val channels = async { repository.loadChannels() }
            val matchResult = matches.await()
            val channelResult = channels.await()
            _state.update {
                it.copy(
                    loading = false,
                    channelsLoading = false,
                    matches = matchResult.items,
                    matchesFailed = matchResult.failed,
                    matchesStale = matchResult.stale,
                    channels = channelResult.items,
                    channelsFailed = channelResult.failed,
                    lastUpdatedMillis = if (matchResult.failed) it.lastUpdatedMillis else System.currentTimeMillis(),
                )
            }
            checkForUpdate()
        }
    }

    fun refresh(silent: Boolean = false) {
        viewModelScope.launch {
            if (!silent) _state.update { it.copy(refreshing = true) }
            val matchResult = repository.loadMatches()
            _state.update {
                it.copy(
                    refreshing = false,
                    matches = matchResult.items,
                    matchesFailed = matchResult.failed,
                    matchesStale = matchResult.stale,
                    lastUpdatedMillis = if (matchResult.failed) it.lastUpdatedMillis else System.currentTimeMillis(),
                )
            }
            if (silent) return@launch
            val channelResult = repository.loadChannels()
            _state.update {
                it.copy(
                    channelsLoading = false,
                    channels = channelResult.items,
                    channelsFailed = channelResult.failed,
                )
            }
        }
    }

    fun refreshChannels() {
        viewModelScope.launch {
            _state.update { it.copy(channelsLoading = true) }
            val result = repository.loadChannels()
            _state.update {
                it.copy(
                    channelsLoading = false,
                    channels = result.items,
                    channelsFailed = result.failed,
                )
            }
        }
    }

    private fun checkForUpdate() {
        if (checkingUpdate) return
        checkingUpdate = true
        viewModelScope.launch {
            val update = updateChecker.check(BuildConfig.VERSION_NAME)
            if (update != null) _state.update { it.copy(update = update) }
        }
    }
}
