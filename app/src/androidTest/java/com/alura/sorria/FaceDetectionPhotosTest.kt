package com.alura.sorria

import android.graphics.BitmapFactory
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.alura.sorria.ui.camera.createFaceDetector
import com.alura.sorria.ui.camera.mouthOpenRatio
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.Face
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * Roda o mesmo detector do app em fotos locais.
 *
 * Coloque as fotos (.jpg/.png) em app/src/androidTest/assets/faces/.
 * A pasta é ignorada pelo git, então as fotos não vão para o repositório.
 * Sem fotos, o teste é pulado.
 */
@RunWith(AndroidJUnit4::class)
class FaceDetectionPhotosTest {

    private val testContext = InstrumentationRegistry.getInstrumentation().context

    @Test
    fun detectaUmRostoEmCadaFoto() {
        val photos = testContext.assets.list(FACES_DIR).orEmpty()
            .filter { it.endsWith(".jpg", true) || it.endsWith(".jpeg", true) || it.endsWith(".png", true) }
        assumeTrue("Nenhuma foto em assets/$FACES_DIR", photos.isNotEmpty())

        val detector = createFaceDetector()
        try {
            val semRosto = photos.filter { name ->
                val faces = detect(detector, name)
                faces.forEachIndexed { i, face ->
                    Log.i(
                        TAG,
                        "$name rosto#$i pose=${pose(face.headEulerAngleY)} " +
                            "rotY=%.1f rotZ=%.1f rotX=%.1f sorriso=%s olhoEsq=%s olhoDir=%s boca=%s caixa=%s".format(
                                face.headEulerAngleY, face.headEulerAngleZ, face.headEulerAngleX,
                                face.smilingProbability, face.leftEyeOpenProbability,
                                face.rightEyeOpenProbability,
                                face.mouthOpenRatio()?.let { "%.2f".format(it) },
                                face.boundingBox
                            )
                    )
                }
                faces.isEmpty()
            }
            assertTrue("Nenhum rosto detectado em: $semRosto", semRosto.isEmpty())
        } finally {
            detector.close()
        }
    }

    private fun detect(
        detector: com.google.mlkit.vision.face.FaceDetector,
        assetName: String
    ): List<Face> {
        val bitmap = testContext.assets.open("$FACES_DIR/$assetName").use(BitmapFactory::decodeStream)
        val latch = CountDownLatch(1)
        var result: List<Face> = emptyList()
        var error: Exception? = null
        detector.process(InputImage.fromBitmap(bitmap, 0))
            .addOnSuccessListener { result = it }
            .addOnFailureListener { error = it }
            .addOnCompleteListener { latch.countDown() }
        assertTrue("Tempo esgotado em $assetName", latch.await(30, TimeUnit.SECONDS))
        error?.let { throw AssertionError("Falha em $assetName", it) }
        return result
    }

    /** headEulerAngleY positivo = rosto virado para a esquerda da imagem. */
    private fun pose(rotY: Float) = when {
        rotY > 12f -> "virado-esquerda"
        rotY < -12f -> "virado-direita"
        else -> "frontal"
    }

    private companion object {
        const val FACES_DIR = "faces"
        const val TAG = "FaceDetectionPhotos"
    }
}
