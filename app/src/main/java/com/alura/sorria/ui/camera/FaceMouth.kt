package com.alura.sorria.ui.camera

import android.graphics.PointF
import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceContour
import kotlin.math.hypot

/**
 * Abertura da boca: distância entre a parte de baixo do lábio de cima e a parte de cima
 * do lábio de baixo (no meio da boca), dividida pela largura da boca.
 *
 * Dividir pela largura deixa o valor igual com o rosto perto ou longe da câmera.
 * Boca fechada fica perto de 0; boca bem aberta passa de 0,4.
 *
 * Precisa de CONTOUR_MODE_ALL no detector. Retorna null se o rosto não tem contornos
 * (o ML Kit só calcula contornos para o rosto mais em destaque).
 */
internal fun Face.mouthOpenRatio(): Float? {
    val upperLip = getContour(FaceContour.UPPER_LIP_BOTTOM)?.points ?: return null
    val lowerLip = getContour(FaceContour.LOWER_LIP_TOP)?.points ?: return null
    if (upperLip.size < 3 || lowerLip.size < 3) return null

    val width = distance(upperLip.first(), upperLip.last())
    if (width <= 0f) return null

    val gap = distance(upperLip[upperLip.size / 2], lowerLip[lowerLip.size / 2])
    return gap / width
}

private fun distance(a: PointF, b: PointF): Float = hypot(a.x - b.x, a.y - b.y)
