package com.alura.sorria.ui.camera

import android.graphics.PointF
import android.graphics.Rect
import android.os.SystemClock
import androidx.lifecycle.ViewModel
import com.alura.sorria.liveness.FaceFrame
import com.alura.sorria.liveness.FaceTracker
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject

@HiltViewModel
class CameraViewModel @Inject constructor(
    private val faceTracker: FaceTracker
) : ViewModel() {
    private val _uiState = MutableStateFlow(
        CameraUiState("Dimensões rosto")
    )
    var uiState = _uiState.asStateFlow()

    private val mouthOpenDetector = MouthOpenDetector()

    /** Repassa o frame analisado para quem usa os dados do rosto (ex.: prova de vida). */
    fun publishFrame(frame: FaceFrame) {
        faceTracker.publish(frame)
    }

    fun now(): Long = SystemClock.elapsedRealtime()

    /**
     * Guarda a abertura da boca do frame atual e diz se a ação de "abrir a boca"
     * deve ser disparada agora. Recebe null quando não há rosto no frame.
     */
    fun onMouthOpenRatio(ratio: Float?): Boolean {
        _uiState.update { it.copy(mouthOpenRatio = ratio) }
        return mouthOpenDetector.update(ratio, now())
    }

    fun setFaceDimensions(faceDimensions: Rect) {
        _uiState.update {
            it.copy(faceDimensions = faceDimensions)
        }
    }

    fun setSmileProb(smileProb: Float?) {
        _uiState.update {
            it.copy(
                smileProb = smileProb,
            )
        }
    }

    fun setMainReferencePoints(
        rightEye: PointF?,
        leftEye: PointF?,
        nose: PointF?,
        mouth: PointF?,
        rotY: Float,
        rotZ: Float,
        rotX: Float
    ) {
        _uiState.update {
            it.copy(
                rightEye = rightEye,
                leftEye = leftEye,
                nose = nose,
                mouth = mouth,
                rotY = rotY,
                rotZ = rotZ,
                rotX = rotX
            )
        }
    }

    fun setMainText(value: String) {
        _uiState.update {
            it.copy(mainText = value)
        }
    }
}