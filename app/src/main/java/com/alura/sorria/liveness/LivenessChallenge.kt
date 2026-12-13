package com.alura.sorria.liveness

import kotlin.math.abs

/**
 * Gestos que a prova de vida pode pedir.
 *
 * Cada gesto precisa de uma mudança (ex.: rosto neutro e depois sorriso), e não só de um
 * estado. Assim uma foto parada não passa, mesmo que mostre alguém sorrindo ou de boca aberta.
 */
enum class LivenessChallenge(val instruction: String) {
    BLINK("Pisque os dois olhos"),
    SMILE("Sorria"),
    OPEN_MOUTH("Abra bem a boca"),
    TURN_HEAD("Vire a cabeça para o lado e volte");

    internal fun newDetector(): ChallengeDetector = when (this) {
        BLINK -> ChallengeDetector(
            Step(frames = 2) { it.eyesOpen()?.let { open -> open > EYE_OPEN } },
            Step(frames = 1) { it.eyesOpen()?.let { open -> open < EYE_CLOSED } },
            Step(frames = 2) { it.eyesOpen()?.let { open -> open > EYE_OPEN } },
        )

        SMILE -> ChallengeDetector(
            Step(frames = 2) { it.smilingProbability?.let { p -> p < NOT_SMILING } },
            Step(frames = 3) { it.smilingProbability?.let { p -> p > SMILING } },
        )

        OPEN_MOUTH -> ChallengeDetector(
            Step(frames = 2) { it.mouthOpenRatio?.let { r -> r < MOUTH_CLOSED } },
            Step(frames = 3) { it.mouthOpenRatio?.let { r -> r > MOUTH_OPEN } },
        )

        TURN_HEAD -> ChallengeDetector(
            Step(frames = 2) { abs(it.headEulerAngleY) < HEAD_CENTER },
            Step(frames = 2) { abs(it.headEulerAngleY) > HEAD_TURNED },
            Step(frames = 2) { abs(it.headEulerAngleY) < HEAD_CENTER },
        )
    }

    internal companion object {
        const val EYE_OPEN = 0.6f
        const val EYE_CLOSED = 0.3f
        const val NOT_SMILING = 0.3f
        const val SMILING = 0.8f
        const val MOUTH_CLOSED = 0.2f
        const val MOUTH_OPEN = 0.35f
        const val HEAD_CENTER = 10f
        const val HEAD_TURNED = 25f

        /**
         * Olhos abertos = o menos aberto dos dois. Assim "piscar" exige fechar os dois,
         * e "abertos" exige os dois abertos.
         */
        private fun FaceFrame.eyesOpen(): Float? {
            val left = leftEyeOpenProbability ?: return null
            val right = rightEyeOpenProbability ?: return null
            return minOf(left, right)
        }
    }
}

/**
 * Uma etapa do gesto: [matches] precisa dar true em [frames] frames seguidos.
 * Se [matches] der null (dado indisponível no frame), o frame é ignorado.
 */
internal class Step(val frames: Int, val matches: (FaceFrame) -> Boolean?)

/** Passa pelas etapas em ordem. Termina quando a última etapa é confirmada. */
internal class ChallengeDetector(private vararg val steps: Step) {
    private var index = 0
    private var count = 0

    val isDone: Boolean get() = index >= steps.size

    /** @return true quando o gesto foi concluído. */
    fun onFrame(frame: FaceFrame): Boolean {
        if (isDone) return true
        val step = steps[index]
        when (step.matches(frame)) {
            true -> {
                count++
                if (count >= step.frames) {
                    index++
                    count = 0
                }
            }

            false -> count = 0
            null -> Unit
        }
        return isDone
    }
}
