package org.piepmeyer.gauguin.ui.newgame

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CompoundButton
import androidx.core.view.forEach
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.tabs.TabLayout
import com.google.android.material.tabs.TabLayout.OnTabSelectedListener
import kotlinx.coroutines.launch
import org.koin.androidx.viewmodel.ext.android.activityViewModel
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import org.piepmeyer.gauguin.R
import org.piepmeyer.gauguin.databinding.FragmentNewGameOptionsBinding
import org.piepmeyer.gauguin.options.DifficultySetting
import org.piepmeyer.gauguin.options.GridCageOperation
import org.piepmeyer.gauguin.options.SingleCageUsage
import org.piepmeyer.gauguin.preferences.ApplicationPreferences
import org.piepmeyer.gauguin.ui.difficulty.MainGameDifficultyLevelBalloon

class GridCellOptionsFragment :
    Fragment(R.layout.fragment_new_game_options),
    KoinComponent {
    private val applicationPreferences: ApplicationPreferences by inject()
    private val viewModel: NewGameViewModel by activityViewModel()

    private lateinit var binding: FragmentNewGameOptionsBinding

    override fun onCreateView(
        inflater: LayoutInflater,
        parent: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        binding = FragmentNewGameOptionsBinding.inflate(inflater, parent, false)

        return binding.root
    }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        createDifficultyChoices()
        createSingleCellUsageChips()
        createOperationsChips()

        binding.difficultyInfoIcon.setOnClickListener {
            val variant = viewModel.gameVariantState.value

            val difficulty =
                variant.variant.options.difficultiesSetting
                    .singleOrNull()

            MainGameDifficultyLevelBalloon(difficulty, variant.variant).showBalloon(
                baseView = binding.difficultyInfoIcon,
                inflater = this.layoutInflater,
                parent = binding.root,
                lifecycleOwner = viewLifecycleOwner,
                anchorView = binding.difficultyInfoIcon,
            )
        }

        val tabs = binding.newGameOptionsTablayout
        tabs.addOnTabSelectedListener(
            object : OnTabSelectedListener {
                override fun onTabSelected(tab: TabLayout.Tab) {
                    updateVisibility(tab)
                }

                override fun onTabUnselected(tab: TabLayout.Tab) {
                    // not needed
                }

                override fun onTabReselected(tab: TabLayout.Tab) {
                    // not needed
                }
            },
        )
        updateVisibility(tabs.getTabAt(0)!!)

        binding.showOperationsSwitch.setOnCheckedChangeListener { _: CompoundButton?, isChecked: Boolean ->
            showOperationsChanged(isChecked)
        }
        binding.showOperationsSwitch.isChecked = applicationPreferences.showOperators()
        if (resources.getBoolean(R.bool.debuggable)) {
            binding.newGameNewAlgorithmSwitch.visibility = View.VISIBLE
            binding.newGameNewAlgorithmSwitch.isChecked = applicationPreferences.mergingCageAlgorithm
            binding.newGameNewAlgorithmSwitch.setOnCheckedChangeListener { _, isChecked ->
                applicationPreferences.mergingCageAlgorithm = isChecked
                viewModel.clearGrids()
            }
        }

        lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.gameVariantState.collect {
                    gameVariantChanged()
                }
            }
        }
    }

    private fun updateVisibility(tab: TabLayout.Tab) {
        binding.newGameOptionsBasicScrollView.visibility = visibleIfTabPositionActive(tab, 0)
        binding.newGameOptionsAdvancedScrollView.visibility = visibleIfTabPositionActive(tab, 1)
    }

    private fun visibleIfTabPositionActive(
        tab: TabLayout.Tab,
        position: Int,
    ) = if (tab.position == position) {
        View.VISIBLE
    } else {
        View.GONE
    }

    private fun createSingleCellUsageChips() {
        val singleCellUsageIdMap =
            mapOf(
                binding.chipSingleCagesDynamic.id to SingleCageUsage.DYNAMIC,
                binding.chipSingleCagesFixedNumber.id to SingleCageUsage.FIXED_NUMBER,
                binding.chipSingleCagesNoSingleCages.id to SingleCageUsage.NO_SINGLE_CAGES,
            )

        binding.singleCellUsageChipGroup.setOnCheckedStateChangeListener { _, _ ->
            val singleCageOption = singleCellUsageIdMap[binding.singleCellUsageChipGroup.checkedChipId] ?: return@setOnCheckedStateChangeListener

            applicationPreferences.singleCageUsage = singleCageOption
            viewModel.calculateGrid()
        }

        binding.singleCellUsageChipGroup.check(
            singleCellUsageIdMap
                .filterValues {
                    it == applicationPreferences.singleCageUsage
                }.keys
                .first(),
        )
    }

    private fun createOperationsChips() {
        val operationsIdMap =
            mapOf(
                binding.chipOperationsAll.id to GridCageOperation.OPERATIONS_ALL,
                binding.chipOperationsAdditionSubtraction.id to GridCageOperation.OPERATIONS_ADD_SUB,
                binding.chipOperationsAdditionMultiplication.id to GridCageOperation.OPERATIONS_ADD_MULT,
                binding.chipOperationsMultiplication.id to GridCageOperation.OPERATIONS_MULT,
            )

        binding.operationsChipGroup.setOnCheckedStateChangeListener { _, _ ->
            val operations = operationsIdMap[binding.operationsChipGroup.checkedChipId] ?: return@setOnCheckedStateChangeListener

            applicationPreferences.operations = operations
            viewModel.calculateGrid()
        }

        binding.operationsChipGroup.check(
            operationsIdMap
                .filterValues {
                    it == applicationPreferences.operations
                }.keys
                .first(),
        )
    }

    private fun createDifficultyChoices() {
        val choices = listOf(
            binding.difficultyDiscovery to DifficultySetting.DISCOVERY,
            binding.difficultyRefinement to DifficultySetting.REFINEMENT,
            binding.difficultyImplementation to DifficultySetting.IMPLEMENTATION,
            binding.difficultyUnification to DifficultySetting.UNIFICATION,
            binding.difficultyMastery to DifficultySetting.MASTERY,
        )
        choices.forEachIndexed { index, (button, tier) ->
            val count = index + 1
            val label = button.text.toString()
            button.text = getString(R.string.game_setting_difficulty_with_stars, label, "★".repeat(count))
            button.contentDescription = resources.getQuantityString(R.plurals.game_setting_difficulty_stars, count, label, count)
            if (viewModel.gameVariantState.value.selectedDifficulty == tier) binding.difficultyGroup.check(button.id)
        }
        binding.difficultyGroup.setOnCheckedChangeListener { _, checkedId ->
            choices.firstOrNull { (button, _) -> button.id == checkedId }?.let { (_, tier) -> viewModel.chooseDifficulty(tier) }
        }
    }

    private fun showOperationsChanged(isChecked: Boolean) {
        applicationPreferences.setShowOperators(isChecked)
        viewModel.calculateGrid()
    }

    private fun gameVariantChanged() {
        binding.singleCellUsageChipGroup.forEach { it.isEnabled = viewModel.singleCellOptionsAvailable() }
        setBadgeVisibility(
            binding.singleCellUsageChipGroup.checkedChipId != binding.chipSingleCagesFixedNumber.id || !binding.showOperationsSwitch.isChecked,
            binding.newGameOptionsTablayout.getTabAt(1)!!,
        )
    }

    private fun setBadgeVisibility(
        shouldBeVisible: Boolean,
        tab: TabLayout.Tab,
    ) {
        if (shouldBeVisible) {
            if (tab.badge == null) {
                tab.orCreateBadge.isVisible = true
            }
        } else {
            tab.removeBadge()
        }
    }
}
