package com.alura.sorria.liveness

import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Canal entre a câmera (que já roda o tempo todo na tela inicial) e quem precisa dos
 * dados do rosto, como a prova de vida. Assim não é preciso abrir a câmera duas vezes.
 */
@Singleton
class FaceTracker @Inject constructor() {
    private val _frames = MutableSharedFlow<FaceFrame>(
        extraBufferCapacity = 16,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val frames: SharedFlow<FaceFrame> = _frames.asSharedFlow()

    fun publish(frame: FaceFrame) {
        _frames.tryEmit(frame)
    }
}
