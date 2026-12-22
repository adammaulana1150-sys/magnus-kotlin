package com.magnuskotlin.chess.testutil

import com.magnuskotlin.chess.domain.time.MonotonicTimeSource

class FakeMonotonicTimeSource(var currentTimeMillis: Long = 0L) : MonotonicTimeSource {
    override fun nowMillis(): Long = currentTimeMillis

    fun advanceBy(milliseconds: Long) {
        require(milliseconds >= 0)
        currentTimeMillis += milliseconds
    }
}
