package com.alura.sorria.ui.camera

import androidx.annotation.OptIn
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import com.alura.sorria.liveness.FaceFrame
import com.alura.sorria.ui.components.TextCustom
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetector
import com.google.mlkit.vision.face.FaceDetectorOptions
import com.google.mlkit.vision.face.FaceLandmark


@OptIn(ExperimentalGetImage::class)
@Composable
fun CameraScreen(
    onMouthOpen: () -> Unit = {}
) {
    val viewModel = hiltViewModel<CameraViewModel>()
    val state by viewModel.uiState.collectAsState()
    // O analisador é criado uma vez só; assim ele sempre chama a versão mais nova do callback
    val currentOnMouthOpen by rememberUpdatedState(onMouthOpen)

    val context = LocalContext.current.applicationContext

    val faceDetector = remember { createFaceDetector() }
    DisposableEffect(faceDetector) {
        onDispose { faceDetector.close() }
    }

    val cameraAnalyzer = remember {
        CameraAnalyzer { imageProxy ->
            val mediaImage = imageProxy.image
            if (mediaImage == null) {
                imageProxy.close()
                return@CameraAnalyzer
            }

            val image =
                InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)

            faceDetector.process(image)
                .addOnSuccessListener { faces ->
                    // O maior rosto é o mais em destaque, o único que tem contornos
                    val face = faces.maxByOrNull { it.boundingBox.width() * it.boundingBox.height() }
                    face?.let { viewModel.onFaceDetected(it) }

                    val mouthOpenRatio = face?.mouthOpenRatio()
                    viewModel.publishFrame(
                        FaceFrame(
                            timestampMillis = viewModel.now(),
                            faceCount = faces.size,
                            smilingProbability = face?.smilingProbability,
                            leftEyeOpenProbability = face?.leftEyeOpenProbability,
                            rightEyeOpenProbability = face?.rightEyeOpenProbability,
                            headEulerAngleY = face?.headEulerAngleY ?: 0f,
                            mouthOpenRatio = mouthOpenRatio,
                        )
                    )

                    if (viewModel.onMouthOpenRatio(mouthOpenRatio)) {
                        currentOnMouthOpen()
                    }
                }
                // O frame precisa ser fechado, senão o CameraX para de entregar novos frames
                .addOnCompleteListener { imageProxy.close() }
        }
    }

    // 1 Camera Controller
    val cameraController = remember {
        LifecycleCameraController(context).apply {
            cameraSelector = CameraSelector.DEFAULT_FRONT_CAMERA
            setEnabledUseCases(CameraController.IMAGE_ANALYSIS)
            setImageAnalysisAnalyzer(
                ContextCompat.getMainExecutor(context), cameraAnalyzer
            )
        }
    }


    // 2 Camera Preview
    CameraPreview(cameraController = cameraController)

    // 3 Overlay
    Column(
        modifier = Modifier
            .fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        state.faceDimensions?.let { faceDimensions ->
            TextCustom(
                text = "Dimensões rosto: $faceDimensions",
            )
        }
        state.smileProb?.let {
            TextCustom(
                text = "Probabilidade de sorriso: $it",
            )
        }
        state.mouthOpenRatio?.let {
            TextCustom(
                text = "Abertura da boca: ${"%.2f".format(it)}",
            )
        }
    }
}

internal fun createFaceDetector(): FaceDetector = FaceDetection.getClient(
    FaceDetectorOptions.Builder()
        .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
        .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
        .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
        // Contornos dos lábios, usados para saber se a boca está aberta
        .setContourMode(FaceDetectorOptions.CONTOUR_MODE_ALL)
        .build()
)

private fun CameraViewModel.onFaceDetected(face: Face) {
    setFaceDimensions(face.boundingBox)
    setSmileProb(face.smilingProbability)
    setMainReferencePoints(
        rightEye = face.getLandmark(FaceLandmark.RIGHT_EYE)?.position,
        leftEye = face.getLandmark(FaceLandmark.LEFT_EYE)?.position,
        nose = face.getLandmark(FaceLandmark.NOSE_BASE)?.position,
        mouth = face.getLandmark(FaceLandmark.MOUTH_BOTTOM)?.position,
        rotY = face.headEulerAngleY,
        rotZ = face.headEulerAngleZ,
        rotX = face.headEulerAngleX
    )
}

@Composable
private fun TestScreen(
    state: CameraUiState
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
    ) {
        TextCustom(
            text = state.mainText,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
        )

        state.let {
            TextCustom("Olho direito: ${it.rightEye}")
            TextCustom("Olho esquerdo: ${it.leftEye}")

            TextCustom("Nariz: ${it.nose}")

            TextCustom("Boca: ${it.mouth}")

            TextCustom("Rotação horizontal: ${it.rotY}")
            TextCustom("Rotação vertical: ${it.rotZ}")
            TextCustom("Rotação frontal: ${it.rotX}")
        }
    }
}


