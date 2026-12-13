package com.alura.sorria.ui.camera

/**
 * Decide quando "abrir a boca" deve disparar uma ação, a partir da abertura da boca
 * calculada a cada frame (ver [com.google.mlkit.vision.face.Face.mouthOpenRatio]).
 *
 * - A boca só conta como aberta depois de [framesToConfirm] frames seguidos acima de
 *   [openThreshold], para não disparar com a fala ou com um frame ruim.
 * - Dispara uma única vez por abertura: é preciso fechar a boca (abaixo de
 *   [closeThreshold]) antes de disparar de novo.
 * - Depois de disparar, espera [cooldownMillis] antes de aceitar outra abertura.
 *
 * Não usa nenhuma classe do Android, então roda em teste de unidade comum.
 */
class MouthOpenDetector(
    private val openThreshold: Float = DEFAULT_OPEN_THRESHOLD,
    private val closeThreshold: Float = DEFAULT_CLOSE_THRESHOLD,
    private val framesToConfirm: Int = DEFAULT_FRAMES_TO_CONFIRM,
    private val cooldownMillis: Long = DEFAULT_COOLDOWN_MILLIS,
) {
    init {
        require(closeThreshold < openThreshold) { "closeThreshold precisa ser menor que openThreshold" }
        require(framesToConfirm >= 1) { "framesToConfirm precisa ser pelo menos 1" }
    }

    private var isOpen = false
    private var openFrames = 0
    private var lastTriggerAt: Long? = null

    /**
     * @param ratio abertura da boca no frame atual, ou null se não há rosto/contorno.
     * @param nowMillis relógio monotônico (ex.: SystemClock.elapsedRealtime()).
     * @return true quando a ação deve ser disparada neste frame.
     */
    fun update(ratio: Float?, nowMillis: Long): Boolean {
        if (ratio == null) {
            isOpen = false
            openFrames = 0
            return false
        }

        if (isOpen) {
            if (ratio < closeThreshold) {
                isOpen = false
                openFrames = 0
            }
            return false
        }

        if (ratio < openThreshold) {
            openFrames = 0
            return false
        }

        openFrames++
        if (openFrames < framesToConfirm) return false

        isOpen = true
        val last = lastTriggerAt
        if (last != null && nowMillis - last < cooldownMillis) return false

        lastTriggerAt = nowMillis
        return true
    }

    companion object {
        /** Distância entre os lábios / largura da boca. Boca fechada fica perto de 0. */
        const val DEFAULT_OPEN_THRESHOLD = 0.35f
        const val DEFAULT_CLOSE_THRESHOLD = 0.20f
        const val DEFAULT_FRAMES_TO_CONFIRM = 3
        const val DEFAULT_COOLDOWN_MILLIS = 3_000L
    }
}
