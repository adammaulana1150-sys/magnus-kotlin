package com.magnuskotlin.chess.data.computer

import android.content.Context
import com.magnuskotlin.chess.domain.computer.ComputerOpponent
import com.magnuskotlin.chess.domain.computer.UciComputerOpponent
import com.magnuskotlin.chess.domain.computer.UciProtocolChannel
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.File
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.nio.charset.StandardCharsets
import java.util.concurrent.TimeUnit

class StockfishEngineProcess private constructor(
    private val process: Process
) : UciProtocolChannel {
    private val writer = BufferedWriter(
        OutputStreamWriter(process.outputStream, StandardCharsets.UTF_8)
    )
    private val reader = BufferedReader(
        InputStreamReader(process.inputStream, StandardCharsets.UTF_8)
    )
    private val writerLock = Any()
    @Volatile
    private var closed = false

    override fun send(command: String) {
        check(!closed) { "Stockfish process is closed." }
        synchronized(writerLock) {
            writer.write(command)
            writer.newLine()
            writer.flush()
        }
    }

    override fun readLine(): String? {
        if (closed && !process.isAlive) return null
        return reader.readLine()
    }

    override fun close() {
        if (closed) return
        closed = true
        try {
            synchronized(writerLock) { writer.close() }
        } finally {
            try {
                if (!process.waitFor(PROCESS_EXIT_TIMEOUT_MILLIS, TimeUnit.MILLISECONDS)) {
                    process.destroy()
                    if (!process.waitFor(PROCESS_EXIT_TIMEOUT_MILLIS, TimeUnit.MILLISECONDS)) {
                        process.destroyForcibly()
                        process.waitFor(PROCESS_EXIT_TIMEOUT_MILLIS, TimeUnit.MILLISECONDS)
                    }
                }
            } finally {
                reader.close()
            }
        }
    }

    companion object {
        const val LIBRARY_NAME = "libstockfish.so"
        private const val PROCESS_EXIT_TIMEOUT_MILLIS = 500L

        fun libraryFile(context: Context): File =
            File(context.applicationInfo.nativeLibraryDir, LIBRARY_NAME)

        fun isAvailable(context: Context): Boolean {
            val binary = libraryFile(context)
            return binary.isFile && binary.canRead() && binary.canExecute()
        }

        fun open(context: Context): ComputerOpponent {
            val binary = libraryFile(context)
            check(isAvailable(context)) {
                "Stockfish is unavailable: $LIBRARY_NAME was not found or is not executable in " +
                    context.applicationInfo.nativeLibraryDir
            }
            val process = ProcessBuilder(binary.absolutePath)
                .redirectErrorStream(true)
                .start()
            return UciComputerOpponent(StockfishEngineProcess(process))
        }
    }
}
