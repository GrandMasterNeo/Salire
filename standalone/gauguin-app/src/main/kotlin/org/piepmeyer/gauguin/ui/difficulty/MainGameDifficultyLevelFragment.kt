package org.piepmeyer.gauguin.ui.difficulty

import android.content.res.ColorStateList
import android.os.Bundle
import android.transition.TransitionManager
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.annotation.ColorInt
import androidx.constraintlayout.widget.ConstraintSet
import androidx.core.view.allViews
import androidx.fragment.app.Fragment
import com.google.android.material.textview.MaterialTextView
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import org.piepmeyer.gauguin.R
import org.piepmeyer.gauguin.databinding.FragmentGameDifficultyLevelBinding
import org.piepmeyer.gauguin.difficulty.DisplayableGameDifficultyThreshold
import org.piepmeyer.gauguin.difficulty.GameDifficultyRating
import org.piepmeyer.gauguin.difficulty.GameDifficultyRatingService
import org.piepmeyer.gauguin.options.DifficultySetting
import org.piepmeyer.gauguin.options.GameVariant
import java.math.BigDecimal
import java.text.DecimalFormat

class MainGameDifficultyLevelFragment(
    private val difficulty: DifficultySetting?,
    private val variant: GameVariant,
) : Fragment(R.layout.fragment_game_difficulty_level),
    KoinComponent {
    private lateinit var binding: FragmentGameDifficultyLevelBinding
    private val difficultyService: GameDifficultyRatingService by inject()

    override fun onCreateView(
        inflater: LayoutInflater,
        parent: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        binding = FragmentGameDifficultyLevelBinding.inflate(inflater, parent, false)

        val rating = difficultyService.difficultyRating(variant)

        if (rating != null) {
            layoutWithRating(rating)

            if (difficulty != null) {
                layoutWithDifficulty(difficulty, parent)
            } else {
                layoutWithoutDifficulty()
            }
        } else {
            layoutWithoutRating(parent)
        }

        return binding.root
    }

    private fun layoutWithoutRating(parent: ViewGroup?) {
        binding.root.allViews
            .minus(
                setOf(
                    binding.difficultyLevelHighlighter,
                    binding.noDifficultyCalculated,
                    binding.mainGameDifficultyLevelConstaintLayout,
                ),
            ).forEach { it.visibility = View.GONE }

        binding.noDifficultyCalculated.visibility = View.VISIBLE

        setHighlighterConstraintsToMatch(difficulty, R.id.noDifficultyCalculated, parent)
    }

    private fun layoutWithRating(rating: GameDifficultyRating) {
        val uiRating = DisplayableGameDifficultyThreshold(rating)

        binding.discoveryMaximumValue.text =
            formatDifficulty(
                uiRating.thresholdText(
                    DifficultySetting.REFINEMENT,
                ),
            )
        binding.refinementMinimumValue.text = formatDifficulty(uiRating.thresholdText(DifficultySetting.REFINEMENT))
        binding.refinementMaximumValue.text = formatDifficulty(uiRating.thresholdText(DifficultySetting.IMPLEMENTATION))
        binding.implementationMinimumValue.text = formatDifficulty(uiRating.thresholdText(DifficultySetting.IMPLEMENTATION))
        binding.implementationMaximumValue.text = formatDifficulty(uiRating.thresholdText(DifficultySetting.UNIFICATION))
        binding.unificationMinimumValue.text = formatDifficulty(uiRating.thresholdText(DifficultySetting.UNIFICATION))
        binding.unificationMaximumValue.text = formatDifficulty(uiRating.thresholdText(DifficultySetting.MASTERY))
        binding.masteryMinimumValue.text = formatDifficulty(uiRating.thresholdText(DifficultySetting.MASTERY))
    }

    private fun layoutWithDifficulty(
        difficulty: DifficultySetting,
        parent: ViewGroup?,
    ) {
        val referenceId =
            when (difficulty) {
                DifficultySetting.DISCOVERY -> R.id.discovery
                DifficultySetting.REFINEMENT -> R.id.refinement
                DifficultySetting.IMPLEMENTATION -> R.id.implementation
                DifficultySetting.UNIFICATION -> R.id.unification
                DifficultySetting.MASTERY -> R.id.mastery
            }

        setHighlighterConstraintsToMatch(difficulty, referenceId, parent)
    }

    private fun setHighlighterConstraintsToMatch(
        difficulty: DifficultySetting?,
        referenceId: Int,
        parent: ViewGroup?,
    ) {
        val constraintSet = ConstraintSet()

        val margin = (4 * parent!!.resources.displayMetrics.density).toInt()

        constraintSet.clone(binding.mainGameDifficultyLevelConstaintLayout)
        constraintSet.connect(
            R.id.difficultyLevelHighlighter,
            ConstraintSet.TOP,
            referenceId,
            ConstraintSet.TOP,
            -margin,
        )
        constraintSet.connect(
            R.id.difficultyLevelHighlighter,
            ConstraintSet.BOTTOM,
            referenceId,
            ConstraintSet.BOTTOM,
            -margin,
        )

        if (difficulty != null) {
            val typedValue = TypedValue()
            val theme = binding.unification.context.theme
            theme.resolveAttribute(com.google.android.material.R.attr.colorOnSecondaryContainer, typedValue, true)
            @ColorInt val color = typedValue.data

            hightlightedTextViews(difficulty).forEach {
                it.setTextColor(color)
            }

            hightlightedImageViews(difficulty).forEach {
                it.imageTintList = ColorStateList.valueOf(color)
            }
        }

        TransitionManager.beginDelayedTransition(binding.mainGameDifficultyLevelConstaintLayout)
        constraintSet.applyTo(binding.mainGameDifficultyLevelConstaintLayout)
    }

    private fun hightlightedTextViews(difficulty: DifficultySetting): List<MaterialTextView> =
        when (difficulty) {
            DifficultySetting.DISCOVERY -> listOf(binding.discovery, binding.discoveryMinimumValue, binding.discoveryMaximumValue)
            DifficultySetting.REFINEMENT -> listOf(binding.refinement, binding.refinementMinimumValue, binding.refinementMaximumValue)
            DifficultySetting.IMPLEMENTATION -> listOf(binding.implementation, binding.implementationMinimumValue, binding.implementationMaximumValue)
            DifficultySetting.UNIFICATION -> listOf(binding.unification, binding.unificationMinimumValue, binding.unificationMaximumValue)
            DifficultySetting.MASTERY -> listOf(binding.mastery, binding.masteryMinimumValue, binding.masteryMaximumValue)
        }

    private fun hightlightedImageViews(difficulty: DifficultySetting): List<ImageView> =
        when (difficulty) {
            DifficultySetting.DISCOVERY -> {
                listOf(
                    binding.ratingStarDiscoveryOne,
                    binding.ratingStarDiscoveryTwo,
                    binding.ratingStarDiscoveryThree,
                    binding.ratingStarDiscoveryFour,
                )
            }

            DifficultySetting.REFINEMENT -> {
                listOf(
                    binding.ratingStarRefinementOne,
                    binding.ratingStarRefinementTwo,
                    binding.ratingStarRefinementThree,
                    binding.ratingStarRefinementFour,
                )
            }

            DifficultySetting.IMPLEMENTATION -> {
                listOf(
                    binding.ratingStarImplementationOne,
                    binding.ratingStarImplementationTwo,
                    binding.ratingStarImplementationThree,
                    binding.ratingStarImplementationFour,
                )
            }

            DifficultySetting.UNIFICATION -> {
                listOf(
                    binding.ratingStarUnificationOne,
                    binding.ratingStarUnificationTwo,
                    binding.ratingStarUnificationThree,
                    binding.ratingStarUnificationFour,
                )
            }

            DifficultySetting.MASTERY -> {
                listOf(
                    binding.ratingStarMasteryOne,
                    binding.ratingStarMasteryTwo,
                    binding.ratingStarMasteryThree,
                    binding.ratingStarMasteryFour,
                )
            }
        }

    private fun layoutWithoutDifficulty() {
        binding.difficultyLevelHighlighter.visibility = View.INVISIBLE
    }

    companion object {
        private val formatScaleZero = DecimalFormat("###0.#")
        private val formatScaleOne = DecimalFormat("###0.0")

        fun formatDifficulty(threshold: BigDecimal): String =
            if (threshold.scale() == 1) {
                formatScaleOne.format(threshold)
            } else {
                formatScaleZero.format(threshold)
            }
    }
}
