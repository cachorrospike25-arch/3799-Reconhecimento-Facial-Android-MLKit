package com.alura.sorria.ui.screens.liveness

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alura.sorria.liveness.FaceTracker
import com.alura.sorria.liveness.LivenessSession
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LivenessViewModel @Inject constructor(
    private val faceTracker: FaceTracker
) : ViewModel() {

    /** null = ainda não começou. */
    private val _uiState = MutableStateFlow<LivenessSession.State?>(null)
    val uiState: StateFlow<LivenessSession.State?> = _uiState.asStateFlow()

    private var job: Job? = null

    fun start() {
        job?.cancel()
        val session = LivenessSession.random(startMillis = SystemClock.elapsedRealtime())
        _uiState.value = session.state

        // Tudo roda na thread principal (viewModelScope), a mesma dos frames da câmera,
        // então a sessão nunca é usada por duas threads ao mesmo tempo.
        job = viewModelScope.launch {
            val frames = launch {
                faceTracker.frames.collect { frame -> _uiState.value = session.onFrame(frame) }
            }
            // Confere o tempo limite mesmo se a câmera parar de mandar frames
            while (session.state is LivenessSession.State.InProgress) {
                delay(TICK_MILLIS)
                _uiState.value = session.onTick(SystemClock.elapsedRealtime())
            }
            frames.cancel()
        }
    }

    fun reset() {
        job?.cancel()
        job = null
        _uiState.value = null
    }

    private companion object {
        const val TICK_MILLIS = 100L
    }
}
