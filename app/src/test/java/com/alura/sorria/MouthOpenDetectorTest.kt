package com.alura.sorria

import com.alura.sorria.ui.camera.MouthOpenDetector
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MouthOpenDetectorTest {

    private val open = 0.5f
    private val closed = 0.05f
    private val inBetween = 0.27f

    private fun detector() = MouthOpenDetector(
        openThreshold = 0.35f,
        closeThreshold = 0.20f,
        framesToConfirm = 3,
        cooldownMillis = 3_000L
    )

    /** Passa os valores em frames de 33 ms e devolve os horários em que disparou. */
    private fun MouthOpenDetector.feed(vararg ratios: Float?, startAt: Long = 0L): List<Long> =
        ratios.mapIndexedNotNull { i, ratio ->
            val now = startAt + i * 33L
            if (update(ratio, now)) now else null
        }

    @Test
    fun disparaDepoisDeTresFramesComABocaAberta() {
        val d = detector()
        assertFalse(d.update(open, 0))
        assertFalse(d.update(open, 33))
        assertTrue(d.update(open, 66))
    }

    @Test
    fun naoDisparaComBocaFechadaOuMeioAberta() {
        val fired = detector().feed(closed, inBetween, closed, inBetween, inBetween, closed)
        assertTrue(fired.isEmpty())
    }

    @Test
    fun umFrameRuimNoMeioZeraAContagem() {
        val fired = detector().feed(open, open, closed, open, open)
        assertTrue(fired.isEmpty())
    }

    @Test
    fun mantendoABocaAbertaDisparaSoUmaVez() {
        val fired = detector().feed(*Array<Float?>(300) { open }) // ~10 s aberta
        assertEquals(1, fired.size)
    }

    @Test
    fun valorEntreOsLimitesNaoContaComoFechar() {
        val d = detector()
        d.feed(open, open, open)
        // 10 s depois, ainda sem fechar de verdade (0,27 > 0,20): não dispara de novo
        val fired = d.feed(inBetween, open, open, open, open, startAt = 10_000L)
        assertTrue(fired.isEmpty())
    }

    @Test
    fun fecharEAbrirDepoisDaEsperaDisparaDeNovo() {
        val d = detector()
        assertEquals(1, d.feed(open, open, open).size)
        val fired = d.feed(closed, open, open, open, startAt = 4_000L)
        assertEquals(listOf(4_000L + 3 * 33L), fired)
    }

    @Test
    fun fecharEAbrirDentroDaEsperaNaoDispara() {
        val d = detector()
        assertEquals(1, d.feed(open, open, open).size)
        val fired = d.feed(closed, open, open, open, startAt = 1_000L)
        assertTrue(fired.isEmpty())
    }

    @Test
    fun aberturaBloqueadaPelaEsperaPrecisaFecharAntesDeContar() {
        val d = detector()
        d.feed(open, open, open) // dispara em 66 ms
        d.feed(closed, open, open, open, startAt = 1_000L) // bloqueada pela espera, fica "aberta"
        // passou a espera, mas a boca não fechou: não dispara
        assertTrue(d.feed(open, open, open, startAt = 5_000L).isEmpty())
        // fechou e abriu de novo: dispara
        assertEquals(1, d.feed(closed, open, open, open, startAt = 6_000L).size)
    }

    @Test
    fun perderORostoZeraOEstado() {
        val d = detector()
        d.feed(open, open, open)
        // rosto some (null) e volta com a boca aberta depois da espera: dispara
        val fired = d.feed(null, open, open, open, startAt = 5_000L)
        assertEquals(1, fired.size)
    }
}
