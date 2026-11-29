# Salīre UI, branding and assistance checkpoint

The generation checkpoint `ecc9c9d2deb7f4d4a5813a5b1aa88f5393fb4ec7` is the reviewed baseline. The device report still covers 6×6 through 11×11. This checkpoint prepares a private signed debug build for testing on the owner’s Android device.

## Gameplay and first launch

- The New Game screen presents one radio selection and one to five stars beneath the canonical tier names. Empty preferences and ambiguous legacy selections leave Start disabled until the player chooses a tier. An existing single selection is preserved. Historical saves retain their serialized configuration. Starting over from a saved multi-tier or alternate-number configuration opens New Game for an explicit selection. New puzzles use positive decimal digits.
- Fresh launch opens the puzzle selection screen without creating a board or replacing the autosave with a placeholder. Explicitly generated previews, foreground puzzles and prefetch still follow the independent generation gate. The previous game stays available on cancellation and failure.
- A verified preview uses a quiet label outside the board. The centered board uses square cells even on a rectangular grid. The preview area grows in the compact layout and panels retain native scrolling and inset handling. The board caps at 540 dp and the preview caps at 480 dp, with the cell-size preference still limiting the result. The gameplay header shows the canonical rating and stars. Debug-only solver actions that could replace the active board outside certification were removed. The debug merge selector remains available for the device comparison.
- The canvas scales its text from the existing 0.85 default while respecting cell dimensions. Dynamic pencil marks wrap within the cell using measured glyph widths. The previous raw-pixel ellipsis rule has been removed.

## Branding and local information

The launcher, round launcher, system splash fallback and active in-app icon surfaces use density-specific artwork derived from the approved 1254 × 1254 transparent master. The crop removes its empty perimeter while retaining the luminous frame. The packaged adaptive foreground occupies 51.84 dp of the standard 108 dp layer. Visible alpha at or above 16/255 stayed within a 31.6 dp radius across mdpi through xxxhdpi, inside the 33 dp circle used for the static safe-area check. Android launcher mask and splash appearance still require rendered verification.

The drawer keeps the approved promotional artwork, bounded heights and an explicit About Salīre entry. Its icon and artwork also open About. The scrollable native About screen includes the approved six-paragraph description and tagline, version, attribution and bundled GPL license. The Ethical Principles entry opens a local Material dialog, and its displayed wording matches the separate project document. The original Ethical Charter remains in the repository.

The lunar animation retains all 16 frames in order and restarts after a full rotation. The configured cycle is 2,696 ms, or approximately 80.01% of the prior playback speed. Visibility and detachment cancel the animation and release frame references. Timing is independent of puzzle delivery. Actual frame pacing on Android is pending.

## Voluntary assistance

1. Solve Next Step starts a player-requested, proof-replayed deduction and offers a relevant relationship as guidance. The initial display object carries only a reasoning family and an assumption flag.
2. Show reasoning is a separate action. It explains how to examine that relationship without exposing the effect digit, cell, cage target or candidate list.
3. Show outcome is a separate action that discloses the replay-verified proof explanation and effect.
4. Apply Deduction is the only action that edits the board. The atomic authorization rechecks puzzle identity and state and applies one placement or one pencil-mark exclusion. The player can cancel at any stage. Reveal Cell keeps its separate action and accounting.

## Owner device verification

- Open New Game on the first launch and confirm that a tier must be explicitly selected. On an existing install, check that the compatible autosave opens before generating another puzzle.
- Run Classic and Merge Cages independently at 6×6 and 11×11. Include Discovery and Mastery, and check the elapsed time, preview availability, final status and displayed tier. On failure, exercise both Try again and Cancel. Confirm that the previous puzzle, notes and undo history are still available.
- Check portrait and landscape, an Android split window, normal and increased font/display sizes, and light and dark themes. Check square cells, both 10 and 11, clue readability, tile frame and splash, and About and Ethical Principles while offline.
- Open Solve Next Step on a playable puzzle. Stop after each disclosure stage first, then apply and undo a single verified action. Check that Reveal Cell is separate. Watch for outcome details before the Show outcome action.
- Record the device model, Android version and whether launch was a fresh install or an upgrade. The debug build can only replace an installed app with a matching package ID and signing certificate. Preserve player saves if Android rejects an upgrade.

## Difficulty matching and regression evidence

The checkpoint uses the existing classifier thresholds, classic and merge builders, independent exact uniqueness check and positive proof acceptance. Source comparison against `ecc9c9d` verified that the thresholds, builders and acceptance evaluator are unchanged.

The 90-case seed-1 JVM probe returned 37 of 45 classic boards, all at their requested tier. Merge returned 45 boards, 10 at the requested tier. The additional 28-case JVM probe used seeds 0 and 2 at 6×6 and 11×11. With a three-second diagnostic budget, classic returned all four sampled 6×6 Unification/Mastery boards and timed out on all four 11×11 cases. The 11×11 Mastery probes spent no measured time in exact verification. Difficulty rejection dominated the sampled classic search.

With a two-second diagnostic budget, merge returned all 20 boards and matched the tier in nine. At 11×11, five of ten raw candidates matched the tier and only two of those five met the required 3–7 singleton range. The sampled 11×11 Mastery tier match had zero singletons and its separate bounded proof search stalled. Merge uses an estimated cage-size target during construction. That heuristic does not by itself guarantee the requested rating or singleton count. Neither the raw diagnostic returns nor a JVM deadline establish real Android behavior.

| Suite | Passed | Failed | Errors | Skipped |
| --- | ---: | ---: | ---: | ---: |
| core/test | 316 | 0 | 0 | 0 |
| human-solver/test | 70 | 0 | 0 | 0 |
| grid-creation-via-merge/test | 2 | 0 | 0 | 1 |
| app/testDebugUnitTest | 31 | 0 | 0 | 0 |
| core/integrationTest | 30 | 0 | 0 | 0 |
| human-solver/integrationTest | 7 | 0 | 0 | 0 |
| **Total** | **456** | **0** | **0** | **1** |

The one skip is the historical 9×9 addition/subtraction merge fixture. The checkpoint adds two progressive-consent tests, six Android JVM tests covering fit and initial selection, and one diagnostic test covering the new seeds. Device screenshots, launch timing, full Android 6×6–11×11 rendering and a signed upgrade against the owner’s installed app remain pending.
