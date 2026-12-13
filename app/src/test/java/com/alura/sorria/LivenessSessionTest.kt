package com.alura.sorria

import com.alura.sorria.liveness.FaceFrame
import com.alura.sorria.liveness.LivenessChallenge
import com.alura.sorria.liveness.LivenessChallenge.BLINK
import com.alura.sorria.liveness.LivenessChallenge.OPEN_MOUTH
import com.alura.sorria.liveness.LivenessChallenge.SMILE
import com.alura.sorria.liveness.LivenessChallenge.TURN_HEAD
import com.alura.sorria.liveness.LivenessSession
import com.alura.sorria.liveness.LivenessSession.FailureReason
import com.alura.sorria.liveness.LivenessSession.State
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class LivenessSessionTest {

    /** Simula a câmera: um frame a cada 50 ms, com um rosto neutro como base. */
    private class Camera(var now: Long = 0L) {
        val neutral = FaceFrame(
            timestampMillis = 0L,
            faceCount = 1,
            smilingProbability = 0.05f,
            leftEyeOpenProbability = 0.95f,
            rightEyeOpenProbability = 0.95f,
            headEulerAngleY = 0f,
            mouthOpenRatio = 0.05f,
        )

        fun frames(
            session: LivenessSession,
            count: Int,
            change: (FaceFrame) -> FaceFrame = { it },
        ): State {
            var state = session.state
            repeat(count) {
                now += 50
                state = session.onFrame(change(neutral.copy(timestampMillis = now)))
            }
            return state
        }

        fun blink(s: LivenessSession) {
            frames(s, 3)
            frames(s, 2) { it.copy(leftEyeOpenProbability = 0.1f, rightEyeOpenProbability = 0.1f) }
            frames(s, 3)
        }

        fun smile(s: LivenessSession) {
            frames(s, 3)
            frames(s, 4) { it.copy(smilingProbability = 0.95f) }
        }

        fun openMouth(s: LivenessSession) {
            frames(s, 3)
            frames(s, 4) { it.copy(mouthOpenRatio = 0.5f) }
        }

        fun turnHead(s: LivenessSession, angle: Float = 35f) {
            frames(s, 3)
            frames(s, 3) { it.copy(headEulerAngleY = angle) }
            frames(s, 3)
        }

        fun perform(s: LivenessSession, challenge: LivenessChallenge) = when (challenge) {
            BLINK -> blink(s)
            SMILE -> smile(s)
            OPEN_MOUTH -> openMouth(s)
            TURN_HEAD -> turnHead(s)
        }
    }

    private fun session(vararg challenges: LivenessChallenge) =
        LivenessSession(challenges.toList(), startMillis = 0L)

    private fun State.step() = (this as State.InProgress).step

    @Test
    fun fazendoOsGestosNaOrdemPassa() {
        val camera = Camera()
        val s = session(BLINK, SMILE, TURN_HEAD)

        camera.blink(s)
        assertEquals(2, s.state.step())
        camera.smile(s)
        assertEquals(3, s.state.step())
        camera.turnHead(s, angle = -35f) // vale virar para qualquer lado
        assertEquals(State.Passed, s.state)
    }

    @Test
    fun todosOsGestosFuncionamSozinhos() {
        LivenessChallenge.values().forEach { challenge ->
            val camera = Camera()
            val s = session(challenge)
            camera.perform(s, challenge)
            assertEquals("gesto $challenge", State.Passed, s.state)
        }
    }

    @Test
    fun fotoParadaNaoPassa() {
        val camera = Camera()
        val s = session(BLINK)
        // olhos sempre abertos, até o tempo acabar
        val state = camera.frames(s, 200)
        assertEquals(State.Failed(FailureReason.TIMEOUT), state)
    }

    @Test
    fun fotoSorrindoNaoPassaNoSorriso() {
        val camera = Camera()
        val s = session(SMILE)
        // sorrindo o tempo todo: falta o rosto neutro antes do sorriso
        val state = camera.frames(s, 200) { it.copy(smilingProbability = 0.95f) }
        assertEquals(State.Failed(FailureReason.TIMEOUT), state)
    }

    @Test
    fun gestoErradoNaoAvanca() {
        val camera = Camera()
        val s = session(BLINK, SMILE)
        camera.smile(s)
        camera.openMouth(s)
        assertEquals(1, s.state.step())
    }

    @Test
    fun cadaGestoTemSeuProprioTempo() {
        val camera = Camera()
        val s = session(BLINK, SMILE)
        camera.frames(s, 100) // 5 s parado
        camera.blink(s)
        assertEquals(2, s.state.step())
        // o tempo do passo 2 começa agora: mais 5 s ainda está dentro dos 7 s
        camera.frames(s, 100)
        assertTrue(s.state is State.InProgress)
        camera.smile(s)
        assertEquals(State.Passed, s.state)
    }

    @Test
    fun rostoSumindoFalha() {
        val camera = Camera()
        val s = session(BLINK)
        camera.frames(s, 5)
        val state = camera.frames(s, 40) { it.copy(faceCount = 0) } // 2 s sem rosto
        assertEquals(State.Failed(FailureReason.FACE_LOST), state)
    }

    @Test
    fun rostoSumindoPorPoucoTempoNaoFalha() {
        val camera = Camera()
        val s = session(BLINK)
        camera.frames(s, 5)
        camera.frames(s, 10) { it.copy(faceCount = 0) } // 0,5 s sem rosto
        camera.blink(s)
        assertEquals(State.Passed, s.state)
    }

    @Test
    fun maisDeUmRostoFalha() {
        val camera = Camera()
        val s = session(BLINK)
        val state = camera.frames(s, 3) { it.copy(faceCount = 2) }
        assertEquals(State.Failed(FailureReason.MULTIPLE_FACES), state)
    }

    @Test
    fun umFrameComDoisRostosNaoFalha() {
        val camera = Camera()
        val s = session(BLINK)
        camera.frames(s, 1) { it.copy(faceCount = 2) }
        camera.blink(s)
        assertEquals(State.Passed, s.state)
    }

    @Test
    fun semCameraOTempoAcabaPeloTick() {
        val s = session(BLINK)
        assertTrue(s.onTick(6_000) is State.InProgress)
        assertEquals(State.Failed(FailureReason.TIMEOUT), s.onTick(7_001))
    }

    @Test
    fun depoisDeTerminarNaoMudaMais() {
        val camera = Camera()
        val s = session(BLINK)
        camera.blink(s)
        assertEquals(State.Passed, s.onTick(100_000))
        assertEquals(State.Passed, camera.frames(s, 5) { it.copy(faceCount = 0) })
    }

    @Test
    fun sorteiaGestosDiferentes() {
        repeat(50) { seed ->
            val s = LivenessSession.random(startMillis = 0L, random = Random(seed))
            assertEquals(3, s.challenges.size)
            assertEquals(3, s.challenges.toSet().size)
        }
    }

    @Test
    fun valoresIndisponiveisSaoIgnorados() {
        val camera = Camera()
        val s = session(BLINK)
        camera.frames(s, 3)
        camera.frames(s, 1) { it.copy(leftEyeOpenProbability = 0.1f, rightEyeOpenProbability = 0.1f) }
        // frame sem dados dos olhos no meio não estraga a piscada
        camera.frames(s, 1) { it.copy(leftEyeOpenProbability = null, rightEyeOpenProbability = null) }
        camera.frames(s, 3)
        assertEquals(State.Passed, s.state)
    }
}
