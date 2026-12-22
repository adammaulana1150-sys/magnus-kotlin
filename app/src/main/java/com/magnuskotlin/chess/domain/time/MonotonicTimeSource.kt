package com.magnuskotlin.chess.domain.time

fun interface MonotonicTimeSource {
    fun nowMillis(): Long
}
