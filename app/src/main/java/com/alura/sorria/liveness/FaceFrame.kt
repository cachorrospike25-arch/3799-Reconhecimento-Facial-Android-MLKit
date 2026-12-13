package com.alura.sorria.liveness

/**
 * O que a câmera viu em um frame, só com os dados que a prova de vida usa.
 * Não depende do ML Kit nem do Android, para poder ser testado em teste de unidade comum.
 *
 * Os valores do rosto são do rosto principal (o maior do frame). Valores null significam
 * que o ML Kit não conseguiu calcular aquele dado neste frame.
 */
data class FaceFrame(
    val timestampMillis: Long,
    val faceCount: Int,
    val smilingProbability: Float? = null,
    val leftEyeOpenProbability: Float? = null,
    val rightEyeOpenProbability: Float? = null,
    val headEulerAngleY: Float = 0f,
    val mouthOpenRatio: Float? = null,
)
