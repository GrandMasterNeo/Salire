# Salīre component inventory

The runnable reference for this inventory is the `standalone/` source at `659131e`. Class names refer to the source at that commit. Experimental geometry and the archival mockups are labeled separately. See [requirements](REQUIREMENTS-RECONCILIATION.md) for the state of each owner decision.

## Mathematical architecture

| Subsystem | Current implementation and lineage | Verification and gaps |
|---|---|---|
| Classic generator | `RandomCageGridCalculator`, `DifficultyAwareGridCreator`, `GridCageCreator`, cage-type lookup. Inherited Latin/cage generation with bounded requests and independent final gates. Board size, operation and singleton policy shape the search. The audited branch retains a historical 9×9 Mastery shape preference. | Phase 1 and later probes validate sampled accepted boards. Large tier mismatch and budgets remain material. Geometry B removes the tier bias only on the experiment branch. |
| Merge generator | `MergingCageGridCalculator` in a separate module, available from the debug New Game toggle. The inherited route uses cage-size and count heuristics influenced by tier. Final production-path gates validate tier, 11×11 singletons, uniqueness and replay. | Raw returns can mismatch tier or singleton policy. B builds connected catalog footprints independently of tier. C extends the repertoire but delivered poorly within the diagnostic budget. |
| Numerical incorporation | The construction witness supplies digits for cage targets and placement. It is separate from public puzzle, gameplay entries and Reveal Cell answer derivation. B separates the Latin-square random stream with purpose-specific streams and preserves fixed-clue distinctness conditions. | Phase 1.1 and selected tests verify answer isolation. B seed equality checks sampled sizes and both builders. It does not imply equal accepted distributions or uniform board generation. |
| Arithmetic incorporation | Checked widened cage calculations and exact narrowing, capped new clues, current operation policy and generation-only repeat guard. `CageArithmetic`, cage operators and calculators. | Six 4×5×10 permutations, selected overflow/exact-division and larger-cage parity. Historical calibration targets, full operator weighting and the reported 220 cause are unresolved. |
| Geometry and recognition | `GridCageType`, `GridCageTypeLookup`, `GridCageCreator`, Merge and renderer. Classic and Merge have different inherited catalogs. B/C separation lives at `e48d715`. | C tests 91 fixed connected orientations of size 1–5, including 19 tetrominoes and 63 pentominoes, and checks synthetic arithmetic/outline/save/proof fixtures. Older apps may not recognize new orientation IDs. Android render and production performance remain open. |
| Candidate enumeration | `PublicPuzzle.assignments`, `PositionalCageAssignments`, cage arithmetic and allowed digit domain. Positional tuple feasibility respects row/column conflicts. Exact uniqueness and proof share tuple primitives. | Independent Cartesian, arbitrary-precision oracle covers selected fixtures. Candidate completeness cannot be inferred from total permutation count. No approved candidate truncation. |
| Difficulty and permutation analysis | `GameDifficultyRater`, `GameDifficultyRatingService`, threshold tables, `DifficultySetting`. Inherited score aggregates initial feasible assignment ambiguity. Five canonical tiers preserve threshold policy. Proof metrics are descriptive. | Existing rating and threshold tests plus matched-seed diagnostics. Difficulty mismatch is a real rejection reason. Depth, yield, breadth and relational cost require controlled calibration. |
| Exact uniqueness | `PuzzleVerifier` with adapted `DLX` accepts only public rules, builds rows from ordered cage assignments, counts up to two and validates the sole solution. Rectangular boards use at-most-once for shorter lines. Reveal Cell has an isolated accessor. | Exhaustive small fixtures, parity, time/work bounds and corrupt saves covered in earlier phases. Unknown never certifies. `MathDokuDLX` and related legacy analysis remain traceable, distinct from the active public verification contract. |
| Human deduction | Legacy `HumanSolver`, registry and caches include two diagnostic trial methods. `PositiveDeductionSolver` derives from `PublicPuzzle`, separate from trial-only diagnostics and exact solving. | 42 archived vs 38 legacy registrations documented. Positive proposal/replay has bounded matching, subsets, projections, fish, joins, sum, parity, bounds and selected implication families. Full proof coverage remains open. |
| Deductive proof and replay | `DeductionProof`, `PositiveProofVerifier`, `ExpandedProofRules`, `ProofBudget`, `ReferenceDeductionOracle` (test only). Replays prior domains, scope, premises and effects; rejects stale/invalid evidence. | Current scope supports completed positive chains; cancellation, limits, contradiction and stalls stay typed. Shared production primitives and independent reference checks are documented in the [proof spec](docs/recovery/DEDUCTION-PROOF-SPEC.md). |
| Puzzle certification | `VerifiedGenerationAcceptance` checks rated tier, singleton count and complete positive replay after public uniqueness. `GridCalculationService` delivers only the active request result. Completion uses public validation on actual player entries. | JVM, app lifecycle and compact emulator evidence. No general positive-proof badge is active for restored games. Sampled board success does not certify every configuration. |

## Modular cycler research

> The owner supplied the governing A–K progression on November 30, 2026. See the [reconciled research specification](docs/research/modular-cycler/README.md). The draft below is retained as the historical mapping reviewed at 61de0f5.

**Preserved sources:** archived `Salire-Gemini-Specifications.zip` and checked-in [orchestration contract](standalone/docs/Salire-Cycler-Spec/ORCHESTRATOR.md), twelve [policy modules](standalone/docs/Salire-Cycler-Spec/constraints/), a Python policy compiler, compiled JSON and its tests. Both original APKs contain `PositiveIntegerCycler` and related class listings. No evidence ties those classes to the runtime path or to a current complete A–K spec. The tested compiler does not establish a running Kotlin cycler.

The latest owner instruction identifies an **A–K architecture**, **two hierarchical feedback loops**, **discrepancy-directed refinement**, and **counterexample-directed arithmetic correction** as the research objective. The letter-to-stage mapping below is a review draft derived from the preserved orchestrator. No recovered source assigned these letters or fully specified the new loops.

| Stage | Proposed boundary to review |
|---|---|
| A | Validate and compile policy; precedence, schema/version, conflicts, digest and immutable request configuration. |
| B | Initialize bounded request state, independent randomness streams, cancellation and a nonpersistent diagnostic ledger. |
| C | Construct geometry and a numerical witness independently of requested difficulty. Check connected coverage, singleton profile and coordinates. |
| D | Incorporate arithmetic targets and generate positional tuples with checked public-rule semantics. |
| E | Validate the public proposal and evaluate preliminary mathematical indicators after clues exist. |
| F | Independently count solutions with a bounded verifier. Preserve exact unique, zero, multiple and unknown as distinct outcomes. |
| G | Search for a complete positive deduction proof and independently replay it using public constraints. |
| H | Measure accepted trace structure, difficulty, yield and uncertainty without assigning player cognitive time. |
| I | Refine with local discrepancy/counterexample feedback, or revert to a valid upstream checkpoint under the outer loop. |
| J | Rerun final public, uniqueness, proof and selected-tier checks on the exact final proposal; publish/persist only an accepted puzzle. |
| K | Return a typed result and release per-request caches, witnesses and ledger. |

**Inner loop.** A bounded exact arithmetic/tuple counterexample can identify an unsupported assignment, wrong clue target, invalid assumption or distinct completion permitted by a proposal. Local corrective choices may re-enumerate support or refine a clue under existing constraints. Candidate invalidation and new certification apply only to the modified proposal. A search cutoff is unknown. It supplies no counterexample by itself.

**Outer loop.** A stage-level discrepancy directs retry, repair, reversion or regeneration from a prior valid checkpoint. The archived ledger records a predicate, canonical signature and prior event references. It ranks changes within the request and never revises hidden policy, certification criteria or thresholds. Partition reuse and arithmetic rerolls are diagnostic options pending evidence and owner review.

**Four independent claims.**

- Mathematical correctness requires sound arithmetic, exact uniqueness, and replay soundness for any returned certificate.
- Termination requires bounded work, cancellation and a decreasing global budget even when repairs revisit a state.
- Convergence concerns the existence and probability of finding a satisfactory proposal under a defined policy. Bounded termination does not supply that claim.
- Computational performance requires accepted and failed requests in the denominator, build/device conditions, stage timing and memory. A selected JVM sample does not establish Android throughput.

No production cycler wiring, acceptance change, calibration, or player-data feedback is authorized at this checkpoint.

## Interface and game state

| Component | Current source and limits |
|---|---|
| Gameplay board and input | `GridUI`, `GridCellUIPossibleNumbersDrawer`, input panel, `Game`, toolbar. Positive decimal input, square cells, scaled text, visible notes, manual eraser and undo/redo. Test 10/11 readability and touch targets on owner device. |
| New Game and preview | `NewGameActivity`, `NewGameViewModel`, `NewGamePaneSizing`, `DifficultyRadioGroup`. Square/rectangular controls, choose one tier, abort/retry and explicit preview unavailable state. Verified-only rendering and request identity prevent a retained game from masquerading as new output. |
| Menus and settings | Drawer, gameplay bar, options, About, saves, Help, statistics and theme chooser. See full [menu reconciliation](MENU-RECONCILIATION.md) for state and actions. |
| Assistance and notes | `SolveNextStepDialog`, `SolveNextStep`, `NextStepSession`, `Game`. Guidance, Reasoning, outcome and one separate authorized edit. No assistance fallback to Reveal Cell. Optional ordinary auto-removal of peer pencil marks remains a separate default-on setting. |
| Statistics and themes | Local current and legacy statistics, difficulty/duration/plot/streaks, reset confirmation, end card and confetti. Light, Dark, System Default, Salīre, Dynamic Colors and Monochrome are source-visible where supported. No inference of player strategy from metrics. |
| Rendering and accessibility | Compact emulator validates core proportions, drawer visibility, five visible tiers and working Start. Insets, pane sizing and text width measured in code. Tablets, landscape, density, split-screen, font scaling and full accessibility coverage remain open. |
| Branding and information | Approved density-specific launcher assets and About artwork, local ethical principles, separate Ethical Charter and attribution. Sixteen lunar frames, forward 2,696 ms resource timing, no forced wait. More rendered icon and timing evidence is needed. |

## Infrastructure and legal

| Component | Current source and limits |
|---|---|
| Persistence | `CurrentGameSaver`, `SavedGamesService`, save/alias adapters and preferences. Named saves limited by storage, one autosave, migration of older IDs and reveal fields, scoped deletion. Successful writes stage then rename. Invalid or unsupported snapshots remain on disk, with no automatic repair. The separate 50-entry statistics history limit is not a named-save policy. Same-signer emulator fixture reopened. Historical owner-device migration remains unverified. |
| Background work and caches | `GameLifecycle`, generation service and app/view-model session state use per-request cancellation and result fencing. Restart, history, snapshot deletion and late results are covered by selected regressions. Process-death and I/O fault tests remain incomplete. |
| Build and dependency graph | Gradle Kotlin build, version catalog, Android app/core/merge/solver modules and microbenchmark. JitPack, Ferris Wheel and obsolete screenshot/CI integration removed. Transitive provenance and modern screenshot coverage need review. |
| Package, permissions and network | App manifest, merged debug evidence and APK contents. App Internet permission absent in inspected builds. AndroidX signature permission and protected receiver remain. Application-level offline design is distinct from measured runtime behavior. |
| Signing, ADB and distribution | Signed test builds, historical certificate mismatches, emulator-only shell/install/capture evidence available. See [artifact and verification register](DEVELOPMENT-STATUS.md). Keys and private APKs stay outside public documentation. |
| Recovery | Recovery Git bundle, original archive, source snapshots and hashes, restore/compile results. Keep original and independently verified copies in private custody. |
| Provenance, rights and human/AI authorship | Preserved upstream GPL and notices, role/file inventory, known third-party materials, AI-assisted phase evidence and contribution-record template. See [source provenance](SOURCE-PROVENANCE.md). No claim over protected upstream expression or exclusive legal ownership. |

## Source entry points at the audited commit

- **Application** [manifest](standalone/gauguin-app/src/main/AndroidManifest.xml), [drawers and navigation](standalone/gauguin-app/src/main/kotlin/org/piepmeyer/gauguin/ui/main/MainNavigationViewService.kt), [gameplay toolbar](standalone/gauguin-app/src/main/res/menu/bottom_app_bar.xml), [New Game](standalone/gauguin-app/src/main/kotlin/org/piepmeyer/gauguin/ui/newgame/NewGameActivity.kt), [assistance](standalone/gauguin-app/src/main/kotlin/org/piepmeyer/gauguin/ui/main/SolveNextStepDialog.kt), [preferences](standalone/gauguin-app/src/main/res/xml/root_preferences.xml).
- **Public mathematics** [puzzle rules](standalone/gauguin-core/src/main/kotlin/org/piepmeyer/gauguin/math/PublicPuzzle.kt), [exact verification](standalone/gauguin-core/src/main/kotlin/org/piepmeyer/gauguin/math/PuzzleVerifier.kt), [arithmetic](standalone/gauguin-core/src/main/kotlin/org/piepmeyer/gauguin/math/CageArithmetic.kt), [tuples](standalone/gauguin-core/src/main/kotlin/org/piepmeyer/gauguin/math/PositionalCageAssignments.kt), [proof replay](standalone/gauguin-core/src/main/kotlin/org/piepmeyer/gauguin/math/proof/PositiveProofVerifier.kt).
- **Request and generation** [request service](standalone/gauguin-core/src/main/kotlin/org/piepmeyer/gauguin/calculation/GridCalculationService.kt), [game lifecycle](standalone/gauguin-core/src/main/kotlin/org/piepmeyer/gauguin/game/GameLifecycle.kt), [Classic](standalone/gauguin-core/src/main/kotlin/org/piepmeyer/gauguin/creation/RandomCageGridCalculator.kt), [Merge](standalone/gauguin-grid-creation-via-merge/src/main/kotlin/org/piepmeyer/gauguin/creation/MergingCageGridCalculator.kt), [acceptance](standalone/gauguin-human-solver/src/main/kotlin/org/piepmeyer/gauguin/difficulty/human/proof/VerifiedGenerationAcceptance.kt), [rating](standalone/gauguin-core/src/main/kotlin/org/piepmeyer/gauguin/difficulty/GameDifficultyRater.kt).
- **Proof and data** [deduction proposal](standalone/gauguin-human-solver/src/main/kotlin/org/piepmeyer/gauguin/difficulty/human/proof/PositiveDeductionSolver.kt), [legacy registry](standalone/gauguin-human-solver/src/main/kotlin/org/piepmeyer/gauguin/difficulty/human/HumanSolverStrategies.kt), [test-only reference](standalone/gauguin-core/src/testFixtures/kotlin/org/piepmeyer/gauguin/math/proof/ReferenceDeductionOracle.kt), [saves](standalone/gauguin-core/src/main/kotlin/org/piepmeyer/gauguin/game/save/).
