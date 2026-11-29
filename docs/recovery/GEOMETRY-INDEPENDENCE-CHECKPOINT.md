# Geometry independence checkpoint

Baseline A is the reviewed public commit `c59ed31c456571df3a87b810644c9fa21592ea8a`. B is the corrected request chain with each generator’s existing shape repertoire. C uses the same chain with the expanded repertoire selected explicitly by the JVM diagnostic. Source implementation `5e58092` uses B as the application default on the public review branch. C is available to the controlled tests. The reviewed main branch remains the baseline while Atlas evaluates delivery and workload.

## Confirmed causes and source corrections

| Stage | Finding and correction |
| --- | --- |
| Configuration | The bundled positive-decimal calibration table has 13 absent 9×9–11×11 combinations of operator visibility, operator set, and singleton policy. An unsupported variant previously could enter Classic’s internal generation and be rejected only at delivery. The shared preflight now identifies missing calibration, invalid size or domain, missing or multiple tiers, and the contradiction between no singletons and the mandatory 11×11 range. New Game, preview, same-configuration replay and the generation service use the same check. Calibrated threshold data is unchanged. |
| Geometry | Classic passed the requested tier into `GridCageCreator` and preferred specific four-cell shapes for 9×9 Mastery. Merge derived a minimum cage count from tier-specific average sizes and re-evaluated uniqueness for intermediate coalescences. Classic now partitions from size, singleton policy and seeded choices. Merge starts with singleton components and coalesces orthogonal neighbors when the resulting footprint is in the catalog. Both finish the partition before applying cage arithmetic. Merge’s resulting cage-size distribution is a consequence of this structural rule and needs owner review before a release. |
| Numerical witness and arithmetic | The request has separate deterministic streams for the Latin construction, geometry and operator choices. The witness can be created first to preserve the fixed clue policy of distinct rows, columns and witness digits. Arithmetic runs after complete placement and keeps the existing operator policy, checked computation, 9,999 clue cap and maximum two witness occurrences of a digit in a cage. The latter remains a generation rule. It does not participate in player deductions. The constructed grid contains only public puzzle rules. |
| Classification | The legacy classifier evaluates the sum of the logarithms of feasible cage-assignment counts after clues exist. It reads geometry through intra-cage positional feasibility. It does not use cage size directly, inter-cage deduction depth, human traversal order or the construction solution. The request tier is used as an acceptance filter after this mathematical score. Accepted distributions can therefore differ by tier even when initial geometry for the same seed is identical. No geometry multiplier, new weights, tier substitution or recalibration was added. |
| Independent verification and delivery | A matching public candidate goes through independent exact solution counting. The exact verifier validates its sole solution against the public rules before returning `Unique`. Full positive deduction and proof replay are separate and required before the foreground callback. Uniqueness, cancellation, work exhaustion and proof failure are distinct verification results. Each candidate and diagnostic observation belongs to its active request. |
| Request limits | The app still uses 30 s foreground, 3 s preview and 8 s prefetch windows. Geometry, tier misses and arithmetic failures are cheaper preliminary rejections. The service bounds those attempts separately from the 128 candidates rejected in exact/proof verification, and still checks cancellation before delivery. Late results remain guarded by request identity. The diagnostic uses a separate 1,250 ms limit. |

The checked-out Android toolchain did not include a device or emulator. This evidence shows supported configurations reaching the JVM foreground callback, and isolates mathematical availability failures before Android rendering. The cause of the owner’s Android loading symptom remains open.

## Geometry and mathematical coverage

| Stage | B, existing repertoire | C, expanded diagnostic |
| --- | --- | --- |
| Construction | Classic uses 14 orientations including the singleton and five of the 19 fixed tetromino orientations. Its omitted shapes include both four-cell strips. Merge continues to recognize all 19 fixed tetromino orientations. | Both builders can construct from the 91 fixed orientations of connected cages of one to five cells. This includes five free tetromino families / 19 fixed orientations and 12 free pentomino families / 63 fixed orientations. |
| Recognition and outlines | Historical cage identifiers, coordinate order and outlines remain unchanged. | New orientations use canonical cell coordinates and a traced, inset-compatible perimeter. JVM checks cover connectivity, normalization, perimeter length and closure. Android visual rendering remains unverified. |
| Mathematical verification | Existing positional and independent verification suites cover the active decimal rules. | Synthetic 5×5 fixtures enumerate every five-digit tuple independently for addition and multiplication at every pentomino orientation, check exact uniqueness and recognize the geometry after saving/loading. Separate addition fixtures certify and replay the complete proof for all 63 orientations. They are deliberately clue-heavy mathematical fixtures. |
| Persistence | Historical saved-game compatibility is tested through the existing save readers. | New identifiers are appended without renaming or reordering old identifiers. A build predating the new identifiers cannot be assumed to read these experimental saves. |

The current classifier measures initial positional assignment ambiguity. It does not establish the candidate-density or downstream workload of a proof. The source has no separate numeric production cutoff for density beyond the existing assignment rating, prior acceptance criteria and search budgets. The diagnostic reports initial cage-projected cell-domain density where proof analysis reached that measurement. A separately approved cutoff or a new composite rating would require documented thresholds and validation.

## Controlled verification

The seed-1 diagnostic covers all five tiers for each 3×3 through 11×11 size, per architecture and generator. The positive-decimal profile shows operators, uses the existing all-operations mix, keeps the fixed singleton policy and runs with a 1,250 ms foreground service limit. The old builder performed some retries and verification internally. A therefore reports the old service callback, elapsed time and externally visible attempts, while B/C can additionally report per-stage work and rejected layouts. The same input seed initializes different stage streams after the separation, so A/B samples are reproducible but do not represent paired identical boards. B and C begin with the same separated streams. Wall times include JVM warm-up and contention and are not device timings. The sum of peak usages of individual JVM heap pools bounds the instantaneous peak from above. It is not process RSS.

| Architecture and generator | 3×3–5×5 delivered | 6×6–11×11 delivered | Large median request | Large heap upper estimate |
| --- | ---: | ---: | ---: | ---: |
| A Classic | 15/15 | 21/30 | 412 ms | 83.9 MiB |
| A Merge | 12/15 | 19/30 | 681 ms | 83.9 MiB |
| B Classic | 13/15 | 20/30 | 576 ms | 99.3 MiB |
| B Merge | 14/15 | 18/30 | 635 ms | 99.8 MiB |
| C Classic | 14/15 | 11/30 | 1,253 ms | 280.8 MiB |
| C Merge | 14/15 | 11/30 | 1,252 ms | 289.3 MiB |

In seed 1, A delivered Discovery, Refinement and Implementation at 11×11 in both generators. B delivered those three in Classic and Implementation in Merge. C delivered no 11×11 board within the probe budget. The full source-backed results include every request and retain the unsuccessful cases in the denominator. They record scores and assigned tiers, positional density for delivered boards, cage-shape counts, singleton counts, rejected attempts, budget/cancellation outcomes and stage timings.

For the tier-independence test, 132 seed / size / generator / repertoire settings were each run across all five requested tiers. All five attempts agreed for every setting across seeds 0–10, sizes 6, 9 and 11, both builders and both repertoires. Of the settings, 78 completed the first geometry partition, 65 reached a completed arithmetic candidate and 37 partitions contained a pentomino. Geometry equality was checked before arithmetic, including partitions whose arithmetic was rejected.

The 13 missing calibrations all concern addition/subtraction-only profiles. At 9×9, both visible and hidden no-singleton profiles are missing. At 10×10, all three hidden-operator singleton policies and the visible no-singleton and dynamic policies are missing. At 11×11, all six visibility and singleton combinations lack calibration. A no-singleton request is independently invalid at 11×11 even if its other options have a threshold profile.

| Variant | Numerical | Geometry | Arithmetic | Rating | Unique | Deduction | Replay |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| B Classic | 0.509 s | 9.484 s | 0.317 s | 3.980 s | 1.066 s | 2.882 s | 1.090 s |
| B Merge | 3.220 s | 0.513 s | 0.210 s | 2.959 s | 4.305 s | 4.876 s | 1.003 s |
| C Classic | 0.301 s | 12.624 s | 0.058 s | 8.951 s | 3.899 s | 1.032 s | 0.236 s |
| C Merge | 2.826 s | 0.284 s | 0.046 s | 14.067 s | 6.625 s | 0.675 s | 0.124 s |

These are summed times of completed stages for the 30 seed-1 large-board requests per row. Failed or interrupted stages do not contribute to their stage totals. In particular, the short recorded Merge geometry times exclude 13,568 B and 15,979 C attempts that left the wrong singleton count. B Classic had 3,616 tier mismatches. C produced five-cell placements, while its large-board arithmetic stage rejected 406 Classic and 1,059 Merge candidates for arithmetic, including out-of-cap targets. All complete 11×11 layouts in this fixed-policy sample contained five singletons. Initial cage-projected candidate density for delivered boards ranged from 0.407–0.859 across B and 0.448–0.906 across C, including the control sizes. Neither rare tier matches nor timeouts prove a tier is impossible.

The bounded reuse probe on Classic 6×6 Discovery compared 16 arithmetic rerolls of one fixed partition and construction witness with 16 fresh builds. Retention took 4 ms and produced 14 nonunique candidates and two tier misses. Fresh builds took 31 ms and produced two accepted candidates, two nonunique candidates and 12 tier misses. This sample shows lower reroll cost and a risk of repeatedly sampling a low-yield layout. It does not establish a general speedup in accepted-puzzle delivery.

The 11×11 holdout used seeds 0, 2, 5 and 10, with 20 requests per generator and repertoire. B delivered 10 Classic and eight Merge boards. Merge reached Unification on three holdout seeds. Neither B generator delivered Mastery at 11×11 across the holdout and seed 1. C delivered zero of 40 holdout requests, and zero of 50 at 11×11 when seed 1 is included. This narrow foreground sample supports keeping the expansion diagnostic. It does not predict all operation or singleton profiles or Android performance. The private evidence contains 350 foreground observations and the diagnostic fixtures.

## Regression verification

| Suite | Passed | Failed | Errors | Skipped |
| --- | ---: | ---: | ---: | ---: |
| Core JVM | 318 | 0 | 0 | 0 |
| Human solver JVM | 70 | 0 | 0 | 0 |
| Merge JVM | 2 | 0 | 0 | 1 |
| Android JVM | 31 | 0 | 0 | 0 |
| Selected core integrations | 30 | 0 | 0 | 0 |
| Selected human solver integrations | 13 | 0 | 0 | 0 |
| **Total** | **464** | **0** | **0** | **1** |

The final results combine the full checkpoint selection, the corrected core suite and the selected integration reruns. The Android debug source and resource compilation passed. The historical skipped test is the Merge 9×9 plus/minus fixture. The initial round exposed a Merge API regression on the existing 3×6 test at the first 128-attempt cutoff. The direct-only calculator now retains exact verification under a separate 4,096-attempt, five-second limit, and its original assertions pass. Separately, an existing gate regression assumed that a Merge seed had to be rated outside Refinement. The updated fixture changes only the selected tier for the same independently unique puzzle and checks rejection. The first full core run was stopped when its new deep set matcher became prohibitively slow. Native set equality preserves the exhaustive comparison, and the complete core suite passed on rerun. Original and replacement XML and logs remain in the private evidence.

## Decisions for Atlas and the owner

- Keep the existing tier thresholds. For missing profiles, either retain explicit unavailability or commission calibration from matched, held-out samples. Support should be evaluated alongside acceptance rate, fit to the mathematical definition and proof workload.
- Review the Merge footprint distribution and C’s wider repertoire before enabling additional gameplay behavior. Matching existing threshold bands and positive proofs across larger boards has to be demonstrated before a release. No trial distribution was assigned a tier during construction.
- Treat arithmetic re-roll on retained layouts as an experimental possibility. It can avoid partition rebuilds, but may repeatedly sample an unrepresentative layout or get stuck where its witness cannot meet the cap and repetition policy. Any diversity policy or statistically bounded share of retained layouts needs a separate comparison and approval.
- If empirical calibration is authorized, collect cross-cage dependencies, depth, progress drought and alternative proof schedules as separate descriptors. Assess overlap with initial ambiguity before proposing weights. Keep computational cost separate from the player’s reasoning workload.
- Review a physical Android launch and actual 6×6–11×11 board delivery under the production budgets. APK delivery and the modular cycler remain deferred for this checkpoint.
