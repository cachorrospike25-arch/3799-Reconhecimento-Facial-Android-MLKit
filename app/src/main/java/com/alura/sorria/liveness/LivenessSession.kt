package com.alura.sorria.liveness

import kotlin.random.Random

/**
 * Uma tentativa de prova de vida: pede os [challenges] em ordem, um de cada vez.
 *
 * Falha se:
 * - um gesto não for feito em [stepTimeoutMillis];
 * - o rosto sumir da câmera por mais de [maxFaceLossMillis] (depois de ter aparecido);
 * - aparecer mais de um rosto por [multipleFacesFrames] frames seguidos.
 *
 * Não é thread-safe: chame [onFrame] e [onTick] sempre da mesma thread.
 */
class LivenessSession(
    val challenges: List<LivenessChallenge>,
    startMillis: Long,
    val stepTimeoutMillis: Long = DEFAULT_STEP_TIMEOUT_MILLIS,
    private val maxFaceLossMillis: Long = DEFAULT_MAX_FACE_LOSS_MILLIS,
    private val multipleFacesFrames: Int = DEFAULT_MULTIPLE_FACES_FRAMES,
) {
    init {
        require(challenges.isNotEmpty()) { "A prova de vida precisa de pelo menos um gesto" }
    }

    sealed interface State {
        data class InProgress(
            /** Começa em 1. */
            val step: Int,
            val total: Int,
            val challenge: LivenessChallenge,
            val millisLeft: Long,
            val stepTimeoutMillis: Long,
            val faceVisible: Boolean,
        ) : State

        object Passed : State {
            override fun toString() = "Passed"
        }

        data class Failed(val reason: FailureReason) : State
    }

    enum class FailureReason(val message: String) {
        TIMEOUT("O tempo para fazer o gesto acabou"),
        FACE_LOST("O rosto saiu da câmera"),
        MULTIPLE_FACES("Apareceu mais de um rosto na câmera"),
    }

    private var index = 0
    private var detector = challenges[0].newDetector()
    private var stepStartedAt = startMillis
    private var lastFaceSeenAt: Long? = null
    private var faceVisible = false
    private var multipleFacesCount = 0

    var state: State = inProgress(startMillis)
        private set

    fun onFrame(frame: FaceFrame): State {
        if (state !is State.InProgress) return state
        val now = frame.timestampMillis

        if (frame.faceCount > 1) {
            multipleFacesCount++
            if (multipleFacesCount >= multipleFacesFrames) return fail(FailureReason.MULTIPLE_FACES)
        } else {
            multipleFacesCount = 0
        }

        faceVisible = frame.faceCount >= 1
        if (faceVisible) {
            lastFaceSeenAt = now
            if (frame.faceCount == 1 && detector.onFrame(frame)) {
                index++
                if (index >= challenges.size) {
                    state = State.Passed
                    return state
                }
                detector = challenges[index].newDetector()
                stepStartedAt = now
            }
        }

        return onTick(now)
    }

    /** Confere os tempos limite. Chame de tempos em tempos, mesmo sem frames novos. */
    fun onTick(nowMillis: Long): State {
        if (state !is State.InProgress) return state

        val lastSeen = lastFaceSeenAt
        state = when {
            lastSeen != null && nowMillis - lastSeen > maxFaceLossMillis -> State.Failed(FailureReason.FACE_LOST)
            nowMillis - stepStartedAt > stepTimeoutMillis -> State.Failed(FailureReason.TIMEOUT)
            else -> inProgress(nowMillis)
        }
        return state
    }

    private fun fail(reason: FailureReason): State {
        state = State.Failed(reason)
        return state
    }

    private fun inProgress(nowMillis: Long) = State.InProgress(
        step = index + 1,
        total = challenges.size,
        challenge = challenges[index],
        millisLeft = (stepTimeoutMillis - (nowMillis - stepStartedAt)).coerceAtLeast(0),
        stepTimeoutMillis = stepTimeoutMillis,
        faceVisible = faceVisible,
    )

    companion object {
        const val DEFAULT_STEP_TIMEOUT_MILLIS = 7_000L
        const val DEFAULT_MAX_FACE_LOSS_MILLIS = 1_500L
        const val DEFAULT_MULTIPLE_FACES_FRAMES = 3
        const val DEFAULT_CHALLENGE_COUNT = 3

        /** Sorteia [count] gestos diferentes, em ordem aleatória. */
        fun random(
            startMillis: Long,
            count: Int = DEFAULT_CHALLENGE_COUNT,
            random: Random = Random.Default,
        ) = LivenessSession(
            challenges = LivenessChallenge.values().toList().shuffled(random).take(count),
            startMillis = startMillis,
        )
    }
}
