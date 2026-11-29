package org.piepmeyer.gauguin.ui.main

import androidx.lifecycle.lifecycleScope
import android.content.Intent
import android.view.View
import android.widget.Button
import androidx.appcompat.view.ContextThemeWrapper
import androidx.core.view.updateLayoutParams
import androidx.drawerlayout.widget.DrawerLayout
import com.mikepenz.materialdrawer.holder.StringHolder
import com.mikepenz.materialdrawer.model.DividerDrawerItem
import com.mikepenz.materialdrawer.model.PrimaryDrawerItem
import com.mikepenz.materialdrawer.model.SecondaryDrawerItem
import com.mikepenz.materialdrawer.model.interfaces.IDrawerItem
import com.mikepenz.materialdrawer.model.interfaces.iconRes
import com.mikepenz.materialdrawer.model.interfaces.nameRes
import com.mikepenz.materialdrawer.util.updateItem
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import org.piepmeyer.gauguin.R
import org.piepmeyer.gauguin.databinding.ActivityMainBinding
import org.piepmeyer.gauguin.game.Game
import org.piepmeyer.gauguin.game.save.CurrentGameSaver
import org.piepmeyer.gauguin.game.save.SavedGamesListener
import org.piepmeyer.gauguin.game.save.SavedGamesService
import org.piepmeyer.gauguin.ui.LoadGameListActivity
import org.piepmeyer.gauguin.ui.MainDialogs
import org.piepmeyer.gauguin.ui.SettingsActivity
import org.piepmeyer.gauguin.ui.artworkHeight
import org.piepmeyer.gauguin.ui.statistics.legacy.LegacyStatisticsActivity

class MainNavigationViewService(
    private val mainActivity: MainActivity,
    private val binding: ActivityMainBinding,
) : KoinComponent {
    private val savedGamesService: SavedGamesService by inject()
    private val game: Game by inject()
    private val currentGameSaver: CurrentGameSaver by inject()
    private val viewModel: MainViewModel by inject()
    private lateinit var aboutArtwork: View
    private lateinit var themeButton: Button

    private val newGameItem =
        PrimaryDrawerItem().apply {
            nameRes = R.string.main_menu_item_new
            identifier = 1
            iconRes = R.drawable.outline_add_24
        }
    private val restartGameItem =
        PrimaryDrawerItem().apply {
            nameRes = R.string.main_menu_item_restart_game
            identifier = 2
            iconRes = R.drawable.outline_replay_24
        }
    private val loadGameItem =
        PrimaryDrawerItem().apply {
            nameRes = R.string.main_menu_item_load_game
            identifier = 3
            iconRes = R.drawable.outline_open_in_new_24
        }
    private val saveGameItem =
        PrimaryDrawerItem().apply {
            nameRes = R.string.main_menu_item_save_game
            identifier = 4
            iconRes = R.drawable.outline_save_24
        }
    private val saveGameWithCommentItem =
        PrimaryDrawerItem().apply {
            nameRes = R.string.main_menu_item_save_game_with_comment
            identifier = 5
            iconRes = R.drawable.outline_save_24
        }
    private val statisticsItem =
        SecondaryDrawerItem().apply {
            nameRes = R.string.main_menu_item_show_statistics
            identifier = 6
            iconRes = R.drawable.outline_leaderboard_24
        }
    private val settingsItem =
        SecondaryDrawerItem().apply {
            nameRes = R.string.main_menu_item_open_settings
            identifier = 7
            iconRes = R.drawable.outline_settings_24
        }
    private val helpItem =
        SecondaryDrawerItem().apply {
            nameRes = R.string.main_menu_item_show_help
            identifier = 8
            iconRes = R.drawable.outline_help_24
        }
    private val aboutItem =
        SecondaryDrawerItem().apply {
            nameRes = R.string.about_salire_label
            identifier = 10
            iconRes = R.drawable.info_20px
        }

    fun initialize() {
        val savedGamesListener =
            SavedGamesListener {
                val countOfSavedGames = savedGamesService.countOfSavedGames()

                if (countOfSavedGames > 0) {
                    loadGameItem.badge = StringHolder(countOfSavedGames.toString())
                } else {
                    loadGameItem.badge = null
                }

                binding.mainNavigationView.updateItem(loadGameItem)
            }

        savedGamesService.addSavedGamesListener(savedGamesListener)
        savedGamesListener.savedGamesChanged()

        binding.mainNavigationView.itemAdapter.add(
            newGameItem,
            restartGameItem,
            DividerDrawerItem(),
            loadGameItem,
            saveGameItem,
            saveGameWithCommentItem,
        )

        binding.mainNavigationView.itemAdapter.add(
            DividerDrawerItem(),
            statisticsItem,
            settingsItem,
            helpItem,
            aboutItem,
        )

        val header =
            View.inflate(
                ContextThemeWrapper(
                    binding.mainNavigationView.context,
                    R.style.AppTheme,
                ),
                R.layout.view_main_navigation_drawer_header,
                null,
            )

        binding.mainNavigationView.headerView = header
        header.setBackgroundResource(0)
        aboutArtwork = header.findViewById(R.id.navigation_drawer_picture)
        themeButton = header.findViewById(R.id.navigation_drawer_choose_theme)
        header.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            val density = header.resources.displayMetrics.density
            val scaledHeight = artworkHeight(
                (header.width / density).toInt(),
                (binding.mainNavigationView.height / density).toInt(),
                112,
            )
            val height = (scaledHeight * density).toInt()
            if (height > 0 && height != aboutArtwork.layoutParams.height) aboutArtwork.updateLayoutParams { this.height = height }
        }
        val openAbout = View.OnClickListener {
            binding.mainNavigationView.drawerLayout?.close()
            MainDialogs(mainActivity).openAboutDialog(aboutArtwork)
        }
        header.findViewById<View>(R.id.navigation_drawer_app_icon).setOnClickListener(openAbout)
        aboutArtwork.setOnClickListener(openAbout)

        /*
         * Avoid dragging the menu. This would potentially interfere with the user interacting with
         * the grid view.
         */
        binding.container.setDrawerLockMode(DrawerLayout.LOCK_MODE_LOCKED_CLOSED)

        binding.mainNavigationView.onDrawerItemClickListener = createDrawerClickListener()

        binding.mainBottomAppBar.setOnMenuItemClickListener(
            BottomAppBarItemClickListener(
                binding.mainBottomAppBar.context, mainActivity.lifecycleScope,
                mainActivity::requestNextStep, mainActivity::checkProgress,
            ),
        )
        binding.mainBottomAppBar.setNavigationOnClickListener { binding.container.open() }

        themeButton.setOnClickListener {
            binding.container.setDrawerLockMode(DrawerLayout.LOCK_MODE_UNLOCKED)
            showThemeShowerBalloon()
        }

        if (isShowingThemeChooser) {
            binding.container.open()
            showThemeShowerBalloon()
        }
    }

    private fun showThemeShowerBalloon() {
        ThemeChooserBalloon(mainActivity).showBalloon(
            inflater = mainActivity.layoutInflater,
            parent = binding.mainNavigationView,
            lifecycleOwner = mainActivity,
            anchorView = themeButton,
        )
    }

    private fun createDrawerClickListener(): (v: View?, item: IDrawerItem<*>, position: Int) -> Boolean =
        { _, menuItem, _ ->
            when (menuItem) {
                newGameItem -> {
                    mainActivity.showNewGameDialog()
                }

                loadGameItem -> {
                    mainActivity.startActivity(
                        Intent(mainActivity, LoadGameListActivity::class.java),
                    )
                }

                saveGameItem -> {
                    if (game.grid.cages.isNotEmpty()) {
                        currentGameSaver.save()
                        mainActivity.gameSaved()
                    }
                }

                saveGameWithCommentItem -> {
                    if (game.grid.cages.isNotEmpty()) MainDialogs(mainActivity).saveGameWithCommentDialog(currentGameSaver)
                }

                restartGameItem -> {
                    if (game.grid.cages.isNotEmpty()) MainDialogs(mainActivity).restartGameDialog()
                }

                statisticsItem -> {
                    mainActivity.startActivity(
                        Intent(
                            mainActivity,
                            LegacyStatisticsActivity::class.java,
                        ),
                    )
                }

                settingsItem -> {
                    mainActivity.startActivity(
                        Intent(
                            mainActivity,
                            SettingsActivity::class.java,
                        ),
                    )
                }

                helpItem -> {
                    MainDialogs(mainActivity).openHelpDialog()
                }

                aboutItem -> {
                    MainDialogs(mainActivity).openAboutDialog()
                }
            }
            binding.container.close()

            binding.mainNavigationView.selectExtension.deselect()

            true
        }

    companion object {
        var isShowingThemeChooser = false
    }
}
