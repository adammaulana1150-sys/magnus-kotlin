package com.magnuskotlin.chess.domain.computer

import com.magnuskotlin.chess.domain.model.ComputerStrength
import java.io.Closeable

data class UciPosition(val moves: List<String>) {
    init {
        require(moves.all(UCI_MOVE_PATTERN::matches)) {
            "UCI move history contains an invalid move."
        }
    }

    fun positionCommand(): String =
        if (moves.isEmpty()) "position startpos" else "position startpos moves ${moves.joinToString(" ")}"

    companion object {
        private val UCI_MOVE_PATTERN = Regex("^[a-h][1-8][a-h][1-8][qrbn]?$")
    }
}

@JvmInline
value class UciMove private constructor(val notation: String) {
    companion object {
        private val PATTERN = Regex("^[a-h][1-8][a-h][1-8][qrbn]?$")

        fun parse(notation: String): UciMove {
            require(PATTERN.matches(notation)) { "Engine returned an invalid UCI move." }
            return UciMove(notation)
        }
    }
}

interface ComputerOpponent : Closeable {
    /** Blocking search; call from a worker thread, never the UI thread. */
    fun bestMove(position: UciPosition, strength: ComputerStrength): UciMove

    /** May be called from another thread to interrupt the current search. */
    fun stopSearch()
}

/**
 * Line-oriented UCI channel implemented by the platform engine process adapter.
 */
interface UciProtocolChannel : Closeable {
    fun send(command: String)
    fun readLine(): String?
}

/**
 * UCI protocol client kept independent from Android and the chess UI.
 * Its channel must be backed by a real UCI engine, such as a licensed Stockfish build.
 */
class UciComputerOpponent(
    private val channel: UciProtocolChannel
) : ComputerOpponent {
    @Volatile
    private var initialized = false
    @Volatile
    private var closed = false
    @Volatile
    private var searchActive = false

    override fun bestMove(position: UciPosition, strength: ComputerStrength): UciMove {
        check(!closed) { "Computer opponent is closed." }
        initializeIfNeeded()
        channel.send("setoption name Skill Level value ${strength.uciSkillLevel}")
        channel.send("isready")
        awaitToken("readyok")
        channel.send(position.positionCommand())
        searchActive = true
        try {
            channel.send("go movetime ${strength.searchTimeMillis}")
            while (true) {
                val line = channel.readLine()
                    ?: error("UCI engine closed before returning a move.")
                if (line.startsWith("bestmove ")) {
                    val token = line.split(Regex("\\s+")).getOrNull(1)
                        ?: error("UCI engine returned an empty bestmove.")
                    require(token != "(none)" && token != "0000") {
                        "UCI engine has no legal move for the current position."
                    }
                    return UciMove.parse(token)
                }
            }
        } finally {
            searchActive = false
        }
    }

    override fun stopSearch() {
        if (!closed && searchActive) channel.send("stop")
    }

    override fun close() {
        if (closed) return
        closed = true
        try {
            if (initialized) channel.send("quit")
        } finally {
            channel.close()
        }
    }

    private fun initializeIfNeeded() {
        if (initialized) return
        channel.send("uci")
        awaitToken("uciok")
        initialized = true
    }

    private fun awaitToken(token: String) {
        while (true) {
            val line = channel.readLine()
                ?: error("UCI engine closed before responding with $token.")
            if (line == token) return
        }
    }
}
