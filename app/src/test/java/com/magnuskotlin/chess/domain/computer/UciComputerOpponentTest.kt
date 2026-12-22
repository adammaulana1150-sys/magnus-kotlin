package com.magnuskotlin.chess.domain.computer

import com.magnuskotlin.chess.domain.model.ComputerStrength
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class UciComputerOpponentTest {
    @Test
    fun sendsPositionAndStrengthAndParsesBestMove() {
        val channel = ScriptedChannel("uciok", "readyok", "info depth 12", "bestmove g1f3")
        val opponent = UciComputerOpponent(channel)

        val move = opponent.bestMove(
            UciPosition(listOf("e2e4", "e7e5")),
            ComputerStrength.HARD
        )

        assertEquals("g1f3", move.notation)
        assertEquals(
            listOf(
                "uci",
                "setoption name Skill Level value 20",
                "isready",
                "position startpos moves e2e4 e7e5",
                "go movetime 1500"
            ),
            channel.sent
        )
        opponent.close()
        assertEquals("quit", channel.sent.last())
        assertEquals(true, channel.closed)
    }

    @Test
    fun rejectsInvalidOrMissingEngineMove() {
        val malformed = UciComputerOpponent(ScriptedChannel("uciok", "readyok", "bestmove e2e9"))
        assertThrows(IllegalArgumentException::class.java) {
            malformed.bestMove(UciPosition(emptyList()), ComputerStrength.EASY)
        }
        malformed.close()

        val noMove = UciComputerOpponent(ScriptedChannel("uciok", "readyok", "bestmove (none)"))
        assertThrows(IllegalArgumentException::class.java) {
            noMove.bestMove(UciPosition(emptyList()), ComputerStrength.EASY)
        }
        noMove.close()
    }

    @Test
    fun rejectsMalformedPositionHistory() {
        assertThrows(IllegalArgumentException::class.java) {
            UciPosition(listOf("not-a-move"))
        }
    }

    private class ScriptedChannel(vararg responses: String) : UciProtocolChannel {
        private val responses = ArrayDeque(responses.toList())
        val sent = mutableListOf<String>()
        var closed = false

        override fun send(command: String) {
            sent += command
        }

        override fun readLine(): String? = responses.removeFirstOrNull()

        override fun close() {
            closed = true
        }
    }
}
