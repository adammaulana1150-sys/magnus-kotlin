package com.magnuskotlin.chess.domain.model

data class TimeControl(
    val startingTimeMillis: Long,
    val incrementMillis: Long
) {
    init {
        require(startingTimeMillis in MIN_STARTING_TIME_MILLIS..MAX_STARTING_TIME_MILLIS)
        require(incrementMillis in 0..MAX_INCREMENT_MILLIS)
    }

    val label: String
        get() = "${startingTimeMillis / MILLIS_PER_MINUTE}+${incrementMillis / MILLIS_PER_SECOND}"

    companion object {
        const val MILLIS_PER_SECOND = 1_000L
        const val MILLIS_PER_MINUTE = 60 * MILLIS_PER_SECOND
        const val MIN_STARTING_TIME_MILLIS = MILLIS_PER_MINUTE
        const val MAX_STARTING_TIME_MILLIS = 180 * MILLIS_PER_MINUTE
        const val MAX_INCREMENT_MILLIS = 60 * MILLIS_PER_SECOND

        val ONE_PLUS_ZERO = TimeControl(MILLIS_PER_MINUTE, 0)
        val THREE_PLUS_TWO = TimeControl(3 * MILLIS_PER_MINUTE, 2 * MILLIS_PER_SECOND)
        val TEN_PLUS_ZERO = TimeControl(10 * MILLIS_PER_MINUTE, 0)
        val FIFTEEN_PLUS_TEN = TimeControl(15 * MILLIS_PER_MINUTE, 10 * MILLIS_PER_SECOND)
        val DEFAULT = TEN_PLUS_ZERO
        val PRESETS = listOf(ONE_PLUS_ZERO, THREE_PLUS_TWO, TEN_PLUS_ZERO, FIFTEEN_PLUS_TEN)

        fun validateCustom(
            startingMinutes: String,
            incrementSeconds: String
        ): TimeControlValidation {
            val starting = parseWholeNumber(
                startingMinutes,
                MIN_STARTING_TIME_MILLIS / MILLIS_PER_MINUTE,
                MAX_STARTING_TIME_MILLIS / MILLIS_PER_MINUTE
            )
            val increment = parseWholeNumber(
                incrementSeconds,
                0,
                MAX_INCREMENT_MILLIS / MILLIS_PER_SECOND
            )

            val control = if (starting.value != null && increment.value != null) {
                TimeControl(
                    starting.value * MILLIS_PER_MINUTE,
                    increment.value * MILLIS_PER_SECOND
                )
            } else {
                null
            }
            return TimeControlValidation(control, starting.error, increment.error)
        }

        private fun parseWholeNumber(value: String, min: Long, max: Long): ParsedNumber {
            if (value.isBlank()) return ParsedNumber(null, TimeControlInputError.REQUIRED)
            val number = value.trim().toLongOrNull()
                ?: return ParsedNumber(null, TimeControlInputError.NOT_NUMERIC)
            if (number !in min..max) {
                return ParsedNumber(null, TimeControlInputError.OUT_OF_RANGE)
            }
            return ParsedNumber(number, null)
        }
    }
}

data class TimeControlValidation(
    val control: TimeControl?,
    val startingTimeError: TimeControlInputError?,
    val incrementError: TimeControlInputError?
)

enum class TimeControlInputError {
    REQUIRED,
    NOT_NUMERIC,
    OUT_OF_RANGE
}

private data class ParsedNumber(
    val value: Long?,
    val error: TimeControlInputError?
)
