package org.piepmeyer.gauguin.math.proof

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive

enum class DeductionProfile { PositiveDecimal, LegacyZeroOrigin }

data class DeductionLimits(
    val timeoutMillis: Long = 8_000,
    val maxWork: Long = 6_000_000,
    val maxAssignments: Int = 40_000,
    val maxSteps: Int = 4_000,
    val profile: DeductionProfile = DeductionProfile.PositiveDecimal,
) {
    init {
        require(timeoutMillis in 0..300_000 && maxWork >= 0 && maxAssignments > 0 && maxSteps >= 0)
    }
}

class DeductionInterrupted internal constructor(
    val status: DeductionStatus,
    message: String,
    val limitReached: Boolean = false,
) :
    RuntimeException(message, null, false, false)

class ProofBudget private constructor(
    internal val limits: DeductionLimits,
    private val canceled: () -> Boolean,
) {
    private val started = System.nanoTime()
    val elapsedMillis get() = (System.nanoTime() - started) / 1_000_000L
    var checkpoints = 0L
        private set

    fun check() {
        if (canceled()) throw DeductionInterrupted(DeductionStatus.Canceled, "Deduction canceled")
        if (elapsedMillis >= limits.timeoutMillis || checkpoints >= limits.maxWork) {
            throw DeductionInterrupted(DeductionStatus.Inconclusive, "Deduction time or work budget exhausted", limitReached = true)
        }
        checkpoints++
    }

    companion object {
        suspend fun start(limits: DeductionLimits, canceled: () -> Boolean = { false }): ProofBudget {
            val context = currentCoroutineContext()
            return ProofBudget(limits) { !context.isActive || canceled() }
        }
    }
}
