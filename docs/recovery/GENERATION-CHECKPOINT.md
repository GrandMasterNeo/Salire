# Generation checkpoint

The owner reported failure to load 6×6 through 11×11 on Android. Desktop generation measurements identify causes of delays and incorrect tier selection. Android rendering and the cause of the complete device symptom remain unverified.

## Baseline findings

The seed-1 JVM probe used a 2,000 ms generation limit and separately checked exact uniqueness and positive proof replay. It ran 45 requests per generator across sizes 3–11 and all five tiers. Classic returned 36 candidates and timed out on nine. All 36 returned at the requested tier. Merge returned 45 candidates with only 10 matching the requested tier. For sizes 6–11, the counts were 21 of 30 returned at the requested tier for classic and 7 of 30 tier matches for merge. Every returned candidate independently counted as unique and completed positive proof replay in this sample.

Classic’s rejection diagnostics explain most of the tested delays. At 6×6 Mastery, 6,128 of 6,137 candidates failed the existing difficulty gate and nine failed uniqueness within the 2,000 ms probe. At 11×11, the Unification and Mastery attempts each exhausted the probe before invoking exact verification because every candidate failed the difficulty gate. For returned candidates the baseline maxima were 1,459 ms generation, 26 ms exact checking, 438 ms for deduction and 98 ms for a separate replay. These figures describe the desktop JVM sample.

The source also had an uncapped retry loop inside cage placement, prefetch that ran legacy human-difficulty analysis in debug builds, and old-game statistics recorded before replacement succeeded. Preview and gameplay acquisition handled failure differently and the loader was not explicitly hidden when returning to a solved board.

## Corrections

- Uniqueness remains independent in both calculators. The app gate rejects difficulty mismatches, invalid public constraints, out-of-profile 11×11 singleton counts and any incomplete positive proof replay. Existing mathematical thresholds and accepted operators remain in use.
- Foreground generation, prefetch and preview have request budgets of 30 seconds, 8 seconds and 3 seconds respectively. Each may evaluate at most 128 returned candidates. Cage layout construction caps its own retries at 4,096 and cooperates with cancellation. The deadline remains the foreground bound and lower candidate limits do not alter mathematical acceptance. Calibration data is loaded once from the bundled immutable table.
- Preview status explains pending or unavailable results. Requests are debounced and guarded against stale results. Preview can consume an already verified prefetch, otherwise it stops background prefetch to reduce contention with explicit player selection.
- Foreground failure permits retry or leaving the current puzzle. Cancellation invalidates the request. The old game and its statistics remain active until a verified replacement is ready. The loading indicator is cleared when returning to a solved or active board.
- The source-only consolidation and later request changes are separate Git checkpoints. Historical recovery archives are available in the owner’s package.

## Evidence boundaries

The matrix probe budget is a diagnostic limit. A deadline does not imply mathematical impossibility. The first board on a fresh install still uses the inherited startup path. The live device, rendering and app upgrade paths require separate verification. The experimental generator and difficulty calibration are deferred.

## Checkpoint regression

The final JVM probe returned 37 of 45 classic candidates, all at the requested tier, and 45 of 45 merge candidates, 10 at the requested tier. For 6×6–11×11 it returned 22 of 30 classic candidates and 30 of 30 merge candidates, seven of the merge candidates at the requested tier. The eight classic timeouts stayed in the denominator. All 82 returned candidates independently counted as unique and completed proof replay. The app acceptance policy accepted a seed-1 11×11 classic Discovery candidate and rejected a seed-1 6×6 merge candidate whose rating disagreed with the requested Refinement tier. The final probe maxima for returned candidates were 1,480 ms generation, 24 ms uniqueness, 708 ms proof and 71 ms separate replay. The probe calls the raw calculators so that rejections remain visible.

| Suite | Passed | Failed | Errors | Skipped |
| --- | ---: | ---: | ---: | ---: |
| core JVM | 316 | 0 | 0 | 0 |
| human solver JVM | 68 | 0 | 0 | 0 |
| merge generator JVM | 2 | 0 | 0 | 1 |
| Android JVM | 25 | 0 | 0 | 0 |
| selected core integration | 30 | 0 | 0 | 0 |
| selected human solver integration | 6 | 0 | 0 | 0 |
| **Total** | **447** | **0** | **0** | **1** |

The earlier 407-pass UI package ran core, human solver and Android unit suites. The earlier 443-pass Phase 3 package additionally ran two merge tests, 30 selected core integrations and four selected human solver integrations. Its historical merge skip remains. The only removed test file between those reports was the disabled challenge authoring fixture, outside both reported selections. This checkpoint adds two lifecycle tests and two generation diagnostic tests.

The first focused run hit the existing save-resume test’s five-second timeout during concurrent compilation. The focused rerun passed with that timeout unchanged. The first full run exposed an inherited rare-strategy fixture that needs more than 128 layouts. The finite cap was raised and the test’s assertions were kept. The final regression passed the fixture. Failed-attempt logs and XML are included in the owner checkpoint evidence.

The merged debug manifest requests a signature-level AndroidX receiver permission and no Internet permission. Backup and cleartext traffic are disabled. The exported launcher and AndroidX profile installer remain, with the latter gated by the system DUMP permission. The resolved debug graph contains no Ferris Wheel, Firebase, Google Play Services or AndroidX WebKit. JitPack is absent from the active repository declarations. This checkpoint verifies compilation and build metadata. APK packaging and Android execution remain separate checks.
