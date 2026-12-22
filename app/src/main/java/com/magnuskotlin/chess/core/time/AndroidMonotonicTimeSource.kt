package com.magnuskotlin.chess.core.time

import android.os.SystemClock
import com.magnuskotlin.chess.domain.time.MonotonicTimeSource

class AndroidMonotonicTimeSource : MonotonicTimeSource {
    override fun nowMillis(): Long = SystemClock.elapsedRealtime()
}
