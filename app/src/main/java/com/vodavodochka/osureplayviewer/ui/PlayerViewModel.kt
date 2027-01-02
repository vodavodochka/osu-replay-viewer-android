package com.vodavodochka.osureplayviewer.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vodavodochka.osureplayviewer.data.repository.BeatmapRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PlayerUiState(
    val loadedReplay: BeatmapRepository.LoadedReplay? = null,
    val isLoading: Boolean = false,
    val loadingStatus: String = "Loading...",
    val loadingError: String? = null,
    val customOsrUri: Uri? = null
)

@HiltViewModel
class PlayerViewModel @Inject constructor(
    private val beatmapRepository: BeatmapRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(PlayerUiState())
    val uiState: StateFlow<PlayerUiState> = _uiState.asStateFlow()
    private var job: Job? = null

    fun loadCustomReplay(uri: Uri) {
        val previousJob = job
        val oldReplay = _uiState.value.loadedReplay

        _uiState.update {
            it.copy(
                customOsrUri = uri,
                isLoading = true,
                loadingStatus = "Reading .osr file...",
                loadingError = null,
                loadedReplay = null
            )
        }

        job = viewModelScope.launch(Dispatchers.IO) {
            previousJob?.cancelAndJoin()
            oldReplay?.extractedOsz?.cleanup()

            try {
                val loaded = beatmapRepository.loadReplayFromUri(
                    uri = uri,
                    onStatusUpdate = { status ->
                        _uiState.update { state -> state.copy(loadingStatus = status) }
                    }
                )

                _uiState.update {
                    it.copy(
                        loadedReplay = loaded,
                        isLoading = false
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        loadingError = e.message ?: "Failed to load replay from file"
                    )
                }
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(loadingError = null, isLoading = false) }
    }

    override fun onCleared() {
        _uiState.value.loadedReplay?.extractedOsz?.cleanup()
    }
}
