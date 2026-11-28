package org.piepmeyer.gauguin.preferences

import io.kotest.core.spec.style.FunSpec
import io.kotest.datatest.withData
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import io.mockk.verify
import org.piepmeyer.gauguin.options.DifficultySetting

class ApplicationPreferencesMigrationsTest :
    FunSpec({
        test("night mode migration gets not triggered if night mode is already in use") {
            val preferences =
                mockk<ApplicationPreferences> {
                    every { getString("nightMode", null) } returns "DARK"
                    // no setter of 'nightMode' or 'theme' allowed here
                }

            val migrations = ApplicationPreferencesMigrations(preferences)

            migrations.migrateThemeToNightModeIfNecessary()
        }

        data class OldThemeMigrationTestData(
            val sharedPreferenceValue: String?,
            val expectedTheme: Theme,
            val expectedNightMode: NightMode,
        )

        withData(
            OldThemeMigrationTestData(null, Theme.GAUGUIN, NightMode.DARK),
            OldThemeMigrationTestData("unknown", Theme.GAUGUIN, NightMode.DARK),
            OldThemeMigrationTestData("DARK", Theme.GAUGUIN, NightMode.DARK),
            OldThemeMigrationTestData("LIGHT", Theme.GAUGUIN, NightMode.LIGHT),
            OldThemeMigrationTestData("DYNAMIC_COLORS", Theme.DYNAMIC_COLORS, NightMode.LIGHT),
            OldThemeMigrationTestData("SYSTEM_DEFAULT", Theme.GAUGUIN, NightMode.SYSTEM_DEFAULT),
        ) { testData ->
            val preferences =
                mockk<ApplicationPreferences> {
                    every { getString("nightMode", null) } returns null
                    every { getString("theme", null) } returns testData.sharedPreferenceValue
                    every { theme = testData.expectedTheme } just runs
                    every { nightMode = testData.expectedNightMode } just runs
                }

            val migrations = ApplicationPreferencesMigrations(preferences)

            migrations.migrateThemeToNightModeIfNecessary()

            verify {
                preferences.theme = testData.expectedTheme
                preferences.nightMode = testData.expectedNightMode
            }
        }

        test("difficulty migration gets not triggered if difficulties are already in use") {
            val preferences =
                mockk<ApplicationPreferences> {
                    every { getStringSet("difficulties", null) } returns setOf(DifficultySetting.REFINEMENT.id)
                    // no setter of 'difficulties' allowed here
                }

            val migrations = ApplicationPreferencesMigrations(preferences)

            migrations.migrateDifficultySettingIfNecessary()
        }

        test("difficulty migration gets not triggered if no difficulty preference is used yet") {
            val preferences =
                mockk<ApplicationPreferences> {
                    every { getStringSet("difficulties", null) } returns null
                    every { getString("difficulty", null) } returns null
                    // no setter of 'difficulties' allowed here
                }

            val migrations = ApplicationPreferencesMigrations(preferences)

            migrations.migrateDifficultySettingIfNecessary()
        }

        test("legacy tier sets are normalized to a single tier or Random Difficulty") {
            val cases =
                mapOf(
                    setOf("HARD") to setOf(DifficultySetting.UNIFICATION),
                    setOf("EASY", "MEDIUM") to DifficultySetting.all(),
                )
            for ((stored, expected) in cases) {
                val preferences =
                    mockk<ApplicationPreferences> {
                        every { getStringSet("difficulties", null) } returns stored
                        every { difficultiesSetting = expected } just runs
                    }
                ApplicationPreferencesMigrations(preferences).migrateDifficultySettingIfNecessary()
                verify { preferences.difficultiesSetting = expected }
            }
        }

        data class DifficultyMigrationTestData(
            val sharedPreferenceDifficultyValue: String?,
            val expectedDifficultiesValue: Set<DifficultySetting>,
        )

        withData(
            DifficultyMigrationTestData("EASY", setOf(DifficultySetting.REFINEMENT)),
            DifficultyMigrationTestData("EXTREME", setOf(DifficultySetting.MASTERY)),
            DifficultyMigrationTestData("VERY_HARD", setOf(DifficultySetting.MASTERY)),
            DifficultyMigrationTestData("ANY", DifficultySetting.all()),
        ) { testData ->
            val preferences =
                mockk<ApplicationPreferences> {
                    every { getStringSet("difficulties", null) } returns null
                    every { getString("difficulty", null) } returns testData.sharedPreferenceDifficultyValue
                    every { difficultiesSetting = testData.expectedDifficultiesValue } just runs
                }

            val migrations = ApplicationPreferencesMigrations(preferences)

            migrations.migrateDifficultySettingIfNecessary()

            verify {
                preferences.difficultiesSetting = testData.expectedDifficultiesValue
            }
        }
    })
