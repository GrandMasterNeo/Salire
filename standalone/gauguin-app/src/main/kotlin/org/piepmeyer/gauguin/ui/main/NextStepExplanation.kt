package org.piepmeyer.gauguin.ui.main

import android.content.Context
import androidx.annotation.StringRes
import org.piepmeyer.gauguin.R
import org.piepmeyer.gauguin.difficulty.human.proof.DeductionFocus
import org.piepmeyer.gauguin.difficulty.human.proof.NextStepOutcome
import org.piepmeyer.gauguin.difficulty.human.proof.NextStepEffect
import org.piepmeyer.gauguin.difficulty.human.proof.NextStepPreview
import org.piepmeyer.gauguin.grid.GridCageAction
import org.piepmeyer.gauguin.math.proof.DeductionPremise
import org.piepmeyer.gauguin.math.proof.LineAxis
import org.piepmeyer.gauguin.math.proof.ProofLine
import org.piepmeyer.gauguin.math.proof.TotalRelation

internal fun formatNextStep(context: Context, preview: NextStepOutcome): String {
    val deduction = preview.deduction
    val puzzle = preview.puzzle
    fun cell(index: Int) = context.getString(R.string.next_step_cell, index / puzzle.width + 1, index % puzzle.width + 1)
    fun cells(indices: Collection<Int>) = indices.sorted().joinToString(", ", transform = ::cell)
    fun line(value: ProofLine) = context.getString(
        if (value.axis == LineAxis.Row) R.string.next_step_row else R.string.next_step_column,
        value.index + 1,
    )
    fun cage(index: Int): String {
        val cage = puzzle.cages[index]
        val operator = cage.operators.singleOrNull()
        val clue = if (operator == GridCageAction.ACTION_SINGLE_ALL_POSSIBLES) {
            operator.operationDisplayName
        } else {
            "${cage.target}${operator?.operationDisplayName.orEmpty()}"
        }
        return context.getString(R.string.next_step_cage, clue, cells(cage.cells))
    }

    val (principle, scope) = when (val premise = deduction.premise) {
        is DeductionPremise.Singleton -> R.string.next_step_rule_singleton to cell(premise.cell)
        is DeductionPremise.FixedPeer -> R.string.next_step_rule_peer to "${cell(premise.cell)}, ${line(premise.line)}"
        is DeductionPremise.CageSupport -> R.string.next_step_rule_cage to cage(premise.cage)
        is DeductionPremise.LineSingle -> R.string.next_step_rule_line to "${line(premise.line)}, ${premise.digit}"
        is DeductionPremise.NakedSubset -> R.string.next_step_rule_naked to "${line(premise.line)}, ${cells(premise.cells)}"
        is DeductionPremise.HiddenSubset -> R.string.next_step_rule_hidden to
            "${line(premise.line)}, ${premise.digits.sorted().joinToString(", ")}"
        is DeductionPremise.CageForcesLineDigit -> R.string.next_step_rule_cage_line to
            "${cage(premise.cage)}, ${line(premise.line)}, ${premise.digit}"
        is DeductionPremise.LineForcesCageDigit -> R.string.next_step_rule_line_cage to
            "${line(premise.line)}, ${cage(premise.cage)}, ${premise.digit}"
        is DeductionPremise.CrossCageSupport -> R.string.next_step_rule_join to "${cage(premise.target)}, ${cage(premise.supporting)}"
        is DeductionPremise.Fish -> {
            val byRow = premise.axis == LineAxis.Row
            val covers = deduction.premiseDomains
                .filter { (cell, digits) ->
                    val base = if (byRow) cell / puzzle.width else cell % puzzle.width
                    base in premise.baseLines && premise.digit in digits
                }.keys
                .map { if (byRow) it % puzzle.width else it / puzzle.width }
                .toSortedSet()
            val baseLines = premise.baseLines.joinToString(", ") { line(ProofLine(premise.axis, it)) }
            val coverLines = covers.joinToString(", ") { line(ProofLine(if (byRow) LineAxis.Column else LineAxis.Row, it)) }
            R.string.next_step_rule_fish to context.getString(R.string.next_step_fish_scope, premise.digit, baseLines, coverLines)
        }
        is DeductionPremise.AllDifferent -> R.string.next_step_rule_matching to line(premise.line)
        is DeductionPremise.CageJoin -> R.string.next_step_rule_join to premise.cages.joinToString(", ", transform = ::cage)
        is DeductionPremise.LineTotal -> {
            val label = when (premise.relation) {
                TotalRelation.Exact -> R.string.next_step_rule_total
                TotalRelation.Parity -> R.string.next_step_rule_parity
                TotalRelation.Interval -> R.string.next_step_rule_interval
            }
            label to (premise.lines.map(::line) + cage(premise.cage)).joinToString(", ")
        }
        is DeductionPremise.Wing -> R.string.next_step_rule_wing to
            context.getString(R.string.next_step_wing_scope, cell(premise.pivot), cells(premise.wings))
        is DeductionPremise.CageComplement -> R.string.next_step_rule_complement to
            "${cage(premise.cage)}, ${cells(premise.cells)}"
        is DeductionPremise.CellCagePair -> R.string.next_step_rule_cell_cage to
            "${line(premise.line)}, ${cell(premise.cell)}, ${cage(premise.cage)}"
    }
    val effect = when (val edit = deduction.effect) {
        is NextStepEffect.Place -> context.getString(R.string.next_step_placement, edit.digit, cell(edit.cell))
        is NextStepEffect.Exclude -> context.getString(R.string.next_step_exclusion, edit.digits.single(), cell(edit.cell))
    }
    val conditions = if (deduction.assumedEntries.isEmpty()) {
        context.getString(R.string.next_step_public_only)
    } else {
        context.getString(R.string.next_step_conditional)
    }
    val requiredDomains = deduction.premiseDomains.filterValues { it.size < puzzle.digits.size }
        .toSortedMap().entries.joinToString("; ") { (index, digits) ->
            context.getString(R.string.next_step_cell_domain, cell(index), digits.sorted().joinToString(", "))
        }
    return listOfNotNull(
        context.getString(R.string.next_step_principle, context.getString(principle), scope),
        deduction.justification,
        requiredDomains.takeIf { it.isNotEmpty() }?.let { context.getString(R.string.next_step_domains, it) },
        effect,
        conditions,
        if (deduction.effect is NextStepEffect.Place) context.getString(R.string.next_step_reveal_policy) else null,
    ).joinToString("\n\n")
}

internal fun formatGuidance(context: Context, preview: NextStepPreview.Ready, reasoning: Boolean): String {
    val (direction, explanation) = when (preview.focus) {
        DeductionFocus.CellCandidates -> R.string.next_direction_cell to R.string.next_reason_cell
        DeductionFocus.LineUniqueness -> R.string.next_direction_line to R.string.next_reason_line
        DeductionFocus.CageArithmetic -> R.string.next_direction_cage to R.string.next_reason_cage
        DeductionFocus.LinePosition -> R.string.next_direction_position to R.string.next_reason_position
        DeductionFocus.Subset -> R.string.next_direction_subset to R.string.next_reason_subset
        DeductionFocus.CageAndLine -> R.string.next_direction_cage_line to R.string.next_reason_cage_line
        DeductionFocus.CrossCage -> R.string.next_direction_cross_cage to R.string.next_reason_cross_cage
        DeductionFocus.PositionalMatching -> R.string.next_direction_matching to R.string.next_reason_matching
        DeductionFocus.LineTotal -> R.string.next_direction_total to R.string.next_reason_total
        DeductionFocus.PivotAndWings -> R.string.next_direction_wing to R.string.next_reason_wing
        DeductionFocus.PairSupport -> R.string.next_direction_pair to R.string.next_reason_pair
    }
    @StringRes val conditions = if (preview.assumesEntries) R.string.next_step_conditional else R.string.next_step_public_only
    return context.getString(if (reasoning) explanation else direction) + "\n\n" + context.getString(conditions)
}
