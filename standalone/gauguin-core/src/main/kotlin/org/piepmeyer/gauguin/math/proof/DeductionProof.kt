package org.piepmeyer.gauguin.math.proof

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class LineAxis { Row, Column }

@Serializable
data class ProofLine(val axis: LineAxis, val index: Int)

@Serializable
sealed interface DeductionPremise {
    val rule: String

    @Serializable
    @SerialName("singleton")
    data class Singleton(val cell: Int) : DeductionPremise {
        override val rule get() = "SinglePossibleInCell"
    }

    @Serializable
    @SerialName("fixed-peer")
    data class FixedPeer(val line: ProofLine, val cell: Int) : DeductionPremise {
        override val rule get() = "FixedDigitExclusion"
    }

    @Serializable
    @SerialName("cage-support")
    data class CageSupport(val cage: Int) : DeductionPremise {
        override val rule get() = "RemovePossibleWithoutCombination"
    }

    @Serializable
    @SerialName("line-single")
    data class LineSingle(val line: ProofLine, val digit: Int) : DeductionPremise {
        override val rule get() = "SinglePossibleInLine"
    }

    @Serializable
    @SerialName("naked-subset")
    data class NakedSubset(val line: ProofLine, val cells: List<Int>) : DeductionPremise {
        override val rule get() = "NakedSubset${cells.size}"
    }

    @Serializable
    @SerialName("hidden-subset")
    data class HiddenSubset(val line: ProofLine, val digits: Set<Int>) : DeductionPremise {
        override val rule get() = "HiddenSubset${digits.size}"
    }

    @Serializable
    @SerialName("cage-forces-line-digit")
    data class CageForcesLineDigit(val cage: Int, val line: ProofLine, val digit: Int) : DeductionPremise {
        override val rule get() = "CageForcesLineDigit"
    }

    @Serializable
    @SerialName("line-forces-cage-digit")
    data class LineForcesCageDigit(val line: ProofLine, val cage: Int, val digit: Int) : DeductionPremise {
        override val rule get() = "LineForcesCageDigit"
    }

    @Serializable
    @SerialName("cross-cage-support")
    data class CrossCageSupport(val target: Int, val supporting: Int) : DeductionPremise {
        override val rule get() = "CrossCageCombinationSupport"
    }

    @Serializable
    @SerialName("positional-fish")
    data class Fish(val axis: LineAxis, val baseLines: List<Int>, val digit: Int) : DeductionPremise {
        override val rule get() = "PositionalFish${baseLines.size}"
    }

    @Serializable
    @SerialName("all-different")
    data class AllDifferent(val line: ProofLine) : DeductionPremise {
        override val rule get() = "AllDifferentMatching"
    }

    @Serializable
    @SerialName("cage-join")
    data class CageJoin(val cages: List<Int>) : DeductionPremise {
        override val rule get() = "MultiCageConstraintPropagation"
    }

    @Serializable
    @SerialName("line-total")
    data class LineTotal(
        val lines: List<ProofLine>,
        val cage: Int,
        val relation: TotalRelation,
        val countedDigits: Set<Int> = emptySet(),
    ) : DeductionPremise {
        override val rule get() = "LineTotalSupport"
    }

    @Serializable
    @SerialName("wing")
    data class Wing(val pivot: Int, val wings: List<Int>) : DeductionPremise {
        override val rule get() = "YWing"
    }

    @Serializable
    @SerialName("cage-complement")
    data class CageComplement(val cage: Int, val cells: List<Int>) : DeductionPremise {
        override val rule get() = "CageComplementaryPair"
    }

    @Serializable
    @SerialName("cell-cage-pair")
    data class CellCagePair(val line: ProofLine, val cell: Int, val cage: Int) : DeductionPremise {
        override val rule get() = "CageAssistedHiddenPair"
    }

}

@Serializable
enum class TotalRelation { Exact, Parity, Interval }

/** Complete feasible local tuple relation reconstructed from public rules and the premise domains. */
@Serializable
data class CageAssignmentEvidence(val count: Int, val sha256: String)

@Serializable
data class Placement(val cell: Int, val digit: Int)

@Serializable
data class DeductionWitness(
    val strategyId: String,
    val premise: DeductionPremise,
    val rows: Set<Int>,
    val columns: Set<Int>,
    val domainsBefore: Map<Int, Set<Int>>,
    val cageAssignments: Map<Int, CageAssignmentEvidence>,
    val domainsAfter: Map<Int, Set<Int>>,
    val placement: Placement?,
    val dependencies: Set<Int>,
)

@Serializable
data class DeductionProof(val version: Int, val puzzleSha256: String, val witnesses: List<DeductionWitness>)

enum class DeductionStatus {
    Deduced, Stalled, Contradictory, Canceled, Inconclusive, InvalidProof, VerifiedPrefix,
}

data class ProofReplayResult(
    val status: DeductionStatus,
    val verifiedSteps: Int,
    val detail: String? = null,
    val limitReached: Boolean = false,
)

data class DeductionMetrics(
    val initialCandidates: Int,
    val finalCandidates: Int,
    val initialPositionalAssignments: Int,
    val initialUnorderedAssignments: Int,
    val inferenceDepth: Int,
    val placementsExcludingGivens: Int,
    val longestPlacementDrought: Int,
    val stepsByRule: Map<String, Int>,
    val eliminationsByRule: Map<String, Int>,
    val workCheckpoints: Long,
    val elapsedMillis: Long,
    val initialProjectedCandidates: Int,
    val maximumDownstreamPlacements: Int,
    val crossRuleDependencies: Int,
) {
    val eliminatedCandidates get() = initialCandidates - finalCandidates
    val candidateReductionsPerStep get() = eliminatedCandidates.toDouble() / stepsByRule.values.sum().coerceAtLeast(1)
    val placementsPerStep get() = placementsExcludingGivens.toDouble() / stepsByRule.values.sum().coerceAtLeast(1)
}

data class DeductionResult(
    val status: DeductionStatus,
    val proof: DeductionProof?,
    val metrics: DeductionMetrics?,
    val detail: String? = null,
)
