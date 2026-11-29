# Salīre master changelog

**Baseline:** owner-interface source `659131e`, public main `c59ed31`, separate geometry branch `e48d715`. This reconstruction covers observed history through November 29, 2026. A public source replay may have a different commit ID from the matching private implementation.

Read the [requirements matrix](REQUIREMENTS-RECONCILIATION.md), [component inventory](COMPONENT-INVENTORY.md), [menu history](MENU-RECONCILIATION.md), [provenance record](SOURCE-PROVENANCE.md), [evidence and branch register](DEVELOPMENT-STATUS.md), and [review sequence](DEVELOPMENT-ROADMAP.md) alongside this index. The existing [recovery documents](docs/recovery/) remain the dated checkpoint records. Their test and device claims are scoped to their original revision.

## Significant changes

Categories can overlap. “Independently verified” below identifies the object or method that was checked. A reference oracle, a signature check, Atlas review, and an emulator observation answer different questions. The technical and experiential effects are implications of the implementation unless an observation is explicitly recorded.

| Category and stage | Earlier state → observed result; reason and player impact | Components and source checkpoints | Authority, evidence, and residual question |
|---|---|---|---|
| **Reported; lost or unrecoverable — original Salīre** | Historical classic positive-decimal play, custom branding, loading animation and a separate mathematical engine are evidenced in specs and APKs. The editable original Salīre worktree and its exact build mapping remain missing. | Gauguin-Logic-Tests; About-and-Moon and Foundational Player Test APKs; archived deductive design, calibration and cycler policy; missing `06ca7c7`, `salire-deduction-baseline-dbd14aa`, `salire-foundational-baseline-4bf9e1e`. | Owner requested preservation and branch-first recovery. APK resource/DEX inspection and signatures were verified. Class presence does not establish active runtime behavior or the order of the two same-version builds. |
| **Restored; independently verified — inherited tree and artifacts** | Recovered the editable 1,024-file Gauguin baseline before reconstructing features. Preserved both historical APKs, disassembly, artwork, specs, attribution and the recovery archive. The editable baseline supports incremental verification. | Private `c5f67ba`, `a1942b7`, `703b71c`, `884315b`; source `07c27c1:upstream/gauguin` tree `187efc64`. | Archive SHA-256 matched. Original Git tree identity verified. The temporary inherited reference build used Ferris Wheel through a local composite. Reference and historical app IDs/signers differ. |
| **Removed and replaced — standalone packaging** | Removed JitPack, Ferris Wheel and its temporary composite integration, obsolete screenshots and associated CI tooling. Switched the loader to local reconstructed lunar playback using 16 frames from both APKs. Offline dependency posture reduces reliance on external services. | Recovery `3c01d07`, public `e9a4dbd`; Gradle build/script/catalog, Android manifest, `LunarLoadingView`, lunar assets. | Owner approved dependency removal. Restore builds and dependency and DEX inspection found no flagged paths in the checked variants. Screenshot regression coverage and current runtime network observation remain incomplete. |
| **Modified and independently tested — checked arithmetic** | Widened cage computation before exact narrowing and checked arithmetic contracts. All six positional orders of 4×5×10 evaluate to 200. The acceptance cap is a generation rule, separate from exact arithmetic and old saves. | `57b49fa` → `974c57f`; `CageArithmetic`, cage-result paths and enumeration; generation cap enforcement in `a33a7b9` and later acceptance chain. | Owner required 9,999 maximum generated clue. JVM regression and later differential oracle checks exist. The original reported 220 root cause remains unknown. |
| **Replaced and deprecated — tiers and reveal vocabulary** | Mapped historical tier aliases to Discovery, Refinement, Implementation, Unification and Mastery, with stable save IDs. Moved cheat-oriented runtime names to Reveal Cell and Cells Revealed. Kept obsolete wire aliases isolated. Tier names describe puzzles and reveal records describe use of the explicit action. | `8814355/edd0d69`, `554ceaa/b71d79f`; `DifficultySetting`, saved difficulty adapters, v1–v3 save readers and reveal UI. | Owner amendments approved. JVM/fixture evidence exists. Full locale and stale-string review remains open. Random and multiple tiers were later superseded, see below. |
| **Removed — bulk solving and simulation** | Removed whole-board solution exposure, Reveal Cage, Solve from Here and paired debug simulation/solver actions. The later correction removed remaining automated completion surfaces in gameplay. Retained Show Mistakes and explicitly confirmed Reveal Cell. | `554ceaa/b71d79f`, `539dce5/51895db`, `c59ed31`; `Game`, deleted solution logic, bottom toolbar listener/menu. | Owner autonomy requirement. Source, regression and APK resource evidence. Diagnostic trial code remains separate. Optional Fast Finishing is a user tap per entry. |
| **Added and independently verified — Phase 1** | Replaced stored-answer completion with public completeness, digit domain, row/column and cage arithmetic. Exact uniqueness counts from public tuples using bounded DLX and validates the unique assignment. Tagged unknown/canceled states separately. | Private `a33a7b9`, evidence `318bbc8`; public `8365f02`; `PublicPuzzle`, `PuzzleVerifier`, DLX, `Grid`, generation acceptance. | Atlas conditionally approved. 384 passes and one historical skip, with independent review of 65 evidence checksums. Legacy answer-field retention was corrected in Phase 1.1. Closure of all legacy mathematical profiles remains open. |
| **Replaced; modified — Phase 1.1 ownership** | Removed ordinary stored-answer access, isolated Reveal Cell behind independent verification, removed residual solving, and fenced stale generation/load/cache results. Saved-game reads and previews are canceled by selected filename on deletion or overwrite. A separate snapshot survives. | Private `539dce5`, `d74eb91`, `778f82d`, `3af33e1`, evidence `9a7c818` then `087cb66`; public `51895db`, `cedb6f7`, `a05fea6`, `687f451`. | Atlas approved 391 passes, one skip and 75 checksums. Unlimited named slots subject to storage plus one rolling autosave stay in place. Real signed upgrade, fault injection and extreme legacy profiles remain open. |
| **Added — Phase 2 proof architecture** | Introduced public-puzzle deduction, typed witnesses, replay, budget/status and an independent mathematical test oracle on tractable fixtures. Legacy 38 registrations and 42 archived entries were reconciled. The verifier recomputes premises and effects without a solution array. | Private `cee465e`, evidence `5cadf99` → public `d06241d`; `PositionalCageAssignments`, proof classes and legacy registry. See [deduction specification](docs/recovery/DEDUCTION-PROOF-SPEC.md). | Atlas provisional approval. 413 passes and one skip. Proposer/replay share tuple and rule primitives, so reference-oracle separation matters. Trial Nishio is outside production certification. |
| **Added and experimentally measured — Phase 2.1** | Added four-cage bounded support, full line matching, totals/parity/intervals and wing/complement rules. Paired traversal and a test-only oracle measure validity and cost. A non-mutating conditional one-step API anticipates player use. | Private `ee580e2`, evidence `ca68f96` → public `40245a8`; `ExpandedProofRules`, `ReferenceDeductionOracle`, `SolveNextStep`. | Atlas provisional approval. 431 passes and one skip, ten completed traversals on five seed-1 11×11 boards. New rules had positive/negative fixtures and did not fire on those ten traces. Broader proof coverage and calibration remain open. |
| **Added — Phase 3 Solve Next Step** | Connected a replayed witness and explicit consent to one placement or one note exclusion, with cancellation, stale-state protection and undo/redo. Explicit entries become assumptions and notes stay player-owned in assistance. | Private `d9529f3`, evidence `e93b1ff` → public `4e48a5b`; `SolveNextStepDialog`, `NextStepSession`, `Game`, `GameLifecycle`. | 443 passes and one skip, signed private debug package. Later progressive UI changed disclosure stages with owner authorization. See [menu history](MENU-RECONCILIATION.md). |
| **Restored, replaced, removed — branding and early UI** | Recovered drawer artwork and branding, applied the provided icon, adjusted board palette/text and About copy. Removed Challenges code/entry and public upstream issue navigation. Retained legal attribution. | Private `c0d8649`, `8b11d4c`, `b4c088f` → public `e62174e`, `8195829`, `eea77c9`; resources, activities, `GridCellUI` and note rendering, theme and drawer. | Owner branding and removal requests. Final UI package had 407 unit passes. Phase 3’s 443 included 36 additional selected Merge and integration passes plus a historical skip. Testing scopes differ. |
| **Restored — permanent continuity** | Verified a private all-refs backup and source snapshot in a separate restored checkout. Consolidated a source replay into public Salire while retaining original commit identifiers and public docs ancestry. | `bd27375`, `c150e4a`, [commit mapping](docs/recovery/SOURCE-COMMITS.txt); private archive and bundles. | Owner authorized public development and private recovery custody. Restored Kotlin compilation and manifest processing passed. Safe public source and private packages remain distinct. |
| **Modified; unresolved — 6×6–11×11 loading** | Added bounded foreground, preview and prefetch ownership, verified acceptance, neutral retry/cancel and previous-board preservation. Raw JVM returns exposed tier and singleton mismatch. Applied gates prevent uncertified or mismatched boards from reaching players. | `ecc9c9d`; `GridCalculationService`, calculators, `VerifiedGenerationAcceptance`, `GameLifecycle`, `NewGameViewModel`. [Generation checkpoint](docs/recovery/GENERATION-CHECKPOINT.md) | Atlas provisionally approved source and reconciliation. 447 passes and one skip. Android root cause and large-tier delivery remain unresolved. |
| **Added, replaced, superseded — responsive UI and progressive disclosure** | Added canonical stars, single explicit selection and decimals for new games, owner-approved master icon, native About/Ethical Principles, restrained 16-frame moon and Guidance → Reasoning → Verified deduction → optional Apply. Older Random/multi-select choices and alternate numeral UI retired, with save compatibility retained. | `c59ed31`; `NewGameActivity`, `DifficultyRadioGroup`, `AboutActivity`, `SolveNextStepDialog`, `LunarLoadingView` and resources. [UI checkpoint](docs/recovery/UI-AND-ASSISTANCE-CHECKPOINT.md) | 456 passes and one skip. Owner reported approval of the assistance experience, not whole-device validation. Some 8×8/11×11 previews unavailable and large request success ambiguous in the reported recording. |
| **Experimentally implemented — difficulty-independent geometry** | Control A retains inherited tier-dependent geometry. B separates request validation, geometry and random streams from requested tier. C enumerates and tests a full one-to-five-cell catalog. Larger repertoire changes budgets and acceptance distributions. | Experiment `5e58092`, evidence `e48d715`; Classic/Merge calculators, cage catalog and acceptance diagnostics. [Geometry experiment](https://github.com/GrandMasterNeo/Salire/blob/e48d715608a1f3f1c47ccc3e58fa6354408d2beb/docs/recovery/GEOMETRY-INDEPENDENCE-CHECKPOINT.md) | Owner authorized independence and a controlled comparison. 464 passes and one skip, 350 foreground observations. C had zero 11×11 deliveries in 50 bounded requests. B/C absent from owner-interface build. Further workload/distribution policy and production integration remain gated. |
| **Restored and modified — owner interface** | Restored discoverability of legitimate actions and added named About/Check Progress. Resized options, drawer, About, keypad and loader, and distinguished requested puzzles from retained games. Assistance presentation changed while the approved disclosure wording and actions stayed. | `42b41c2`, `1786dc0`, report `8143584`/ `659131e`; toolbar, drawer, New Game layouts and window sizing. [Owner evidence](docs/recovery/OWNER-INTERFACE-CHECKPOINT.md) | 463 passes and one skip. Compact emulator dimensions and same-signer fixture upgrade verified. New 3×3 delivered, 11×11 Mastery timed out with correct retained-game label. Wider device and later assistance-stage rendering remain open. |
| **Independently checked; unresolved — ADB and provenance** | Passive audit recorded the emulator, local ADB server and prior test installs. Raw Git hashes partition inherited, changed and unresolved material, including Inter license/notice mismatch. | APK source `1786dc0`; provenance source `659131e`; owner-private logs and SHA manifests. [Provenance](SOURCE-PROVENANCE.md) | One identified loopback emulator. Physical access and wireless debugging were absent from available ADB evidence. Logs are partial. No legal independence finding. |
| **Replaced — owner test app identity** | Moved runtime names, application classes and Gradle modules to Salīre, kept license credits in a dedicated bundled resource, and introduced a separately installable debug identity. Existing app data stays under the old package; save file schemas are unchanged. | Separate private source checkpoint `a0fe95f` based on `659131e`. App ID/runtime process `com.salire.debug`, code namespace `com.salire`. | Owner explicitly requested the rename and latest signed APK after the audit. The debug package passed signature/alignment and packaged identity checks. No device install or data transfer was performed. [APK register](DEVELOPMENT-STATUS.md#apk-register) |

## Open change categories

| Category | Items still open |
|---|---|
| **Approved but not implemented** | Full production four-/five-cell rollout, complete device and privacy evidence, positive badge restoration if chosen, static Puzzle Perspectives, reviewed screenshot-test replacement, and complete cross-tier verification. Some are bounded experiments or design-only today. |
| **Pending owner approval** | Tier thresholds, new weighting/cage distributions, retained-partition retries, any changed assistance or other meaningful human-experience behavior, release, and adoption of experimental geometry or a cycler. |
| **Unresolved or contradicted** | 6×6–11×11 Android root cause and 13 missing experimental profile cells, default-on legacy peer-pencil deletion, reveal accounting vs early language, neutral American English/locale coverage, release provenance and historical signing. See [requirements](REQUIREMENTS-RECONCILIATION.md). |
| **Reported, not independently verified** | Original 56/28/13/3 target rollout, 220 discrepancy origin, real owner-device delivery counts from recording, complete A–K spec, missing commits/tags and actual original Salīre feature wiring. |
| **Lost or unrecoverable** | Original full editable Salīre worktree, missing anchors and historical signing key. Recovered original files, binaries and reconstructed source remain distinct. |

## Commit index

These compact indexes cover every commit in the public/local Salire ancestry and private recovery ancestry visible at the baseline. The separately authorized identity build is listed above. The historical Gauguin experiment graph is indexed separately by all 26 branch tips in [development status](DEVELOPMENT-STATUS.md).

### Salire public and pre-existing local branches

```text
5306a34 Initial commit
1144ccb Add TRADEMARK.md legal and release safeguards
8eddec4 Add NOTICE.md legal and release safeguards
e756182 Add COPYRIGHT.md legal and release safeguards
aac9eb3 Add DISCLAIMER.md legal and release safeguards
1e874db Add PRIVACY.md legal and release safeguards
c911975 Add THIRD_PARTY_NOTICES.md legal and release safeguards
a6573e9 Add SECURITY.md legal and release safeguards
db639e2 Add RELEASE-COMPLIANCE.md legal and release safeguards
d4d6498 Document Gauguin ancestry, development changes and pre-alpha status
44b9a45 Update README with approved Salīre game description
06a091a Add Salīre Ethical Charter draft 1
06175a0 Link Ethical Charter from README
11e3b9d Add Salīre artwork and app icon to README [skip ci]
dc69fb8 Update README.md
1b1a540 Update Salīre icon and self mastery title [skip ci]
5eb3635 Update approved Salīre icon, description and ethical principles [skip ci]
bd27375 Consolidate current requirements and correct 6x6–11x11 loading regression [skip ci]
e9a4dbd Build standalone recovery without Ferris Wheel or JitPack
974c57f Check cage clue arithmetic before narrowing
edd0d69 Reconcile recovery requirements and unify difficulty tiers
b71d79f Remove automated solve actions and migrate revealed cells
8365f02 Validate and certify puzzles from public constraints
51895db Isolate verified solutions and remove automatic puzzle completion
cedb6f7 Keep human solver test oracles outside gameplay cells
a05fea6 Derive integration fixture answers from public clues
687f451 Cancel invalidated snapshot reads and release stale puzzle previews
d06241d Add answer-free deductions and independent premise replay
40245a8 Extend verified deduction rules and add a conditional next-step contract
4e48a5b Integrate one replay-verified deduction into Salīre gameplay
e62174e Restore Salīre artwork, launcher and board colors
8195829 Use the supplied four-operation Salīre icon
eea77c9 Refine Salīre layouts and replace the About copy
c150e4a Record Salīre consolidation, recovery provenance and development status
ecc9c9d Bound generation requests and require verified playable puzzles
c59ed31 Complete Salīre interface and progressive offline assistance
5e58092 Separate cage geometry from requested Salīre difficulty
e48d715 Record geometry generation experiments for Atlas review
42b41c2 Reconcile Salīre menus and adapt screens to the window
1786dc0 Keep the board and keypad together in tall windows
8143584 Record owner interface comparisons and native verification
659131e Record emulator verification of progressive guidance
```

### Private recovery

```text
7f768a7 Initial commit
620b288 Document private Salīre recovery workflow and preservation requirements
30405ba Document compact recovery archive alternative
c5f67ba Restore Salire recovery archive
a1942b7 Recover original Gauguin source from architecture audit proofs branch
703b71c Document Salīre recovery evidence and verified tests
884315b Record verified Android reference build and local dependency setup
3c01d07 Build standalone recovery without Ferris Wheel or JitPack
57b49fa Check cage clue arithmetic before narrowing
8814355 Reconcile recovery requirements and unify difficulty tiers
554ceaa Remove automated solve actions and migrate revealed cells
a33a7b9 Validate and certify puzzles from public constraints
318bbc8 Record Phase 1 verification and saved-game findings
539dce5 Isolate verified solutions and remove automatic puzzle completion
d74eb91 Keep human solver test oracles outside gameplay cells
778f82d Derive integration fixture answers from public clues
9a7c818 Record the Phase 1.1 Atlas verification checkpoint
3af33e1 Cancel invalidated snapshot reads and release stale puzzle previews
087cb66 Record the Phase 1.1 cancellation regression for Atlas
cee465e Add answer-free deductions and independent premise replay
5cadf99 Record the Phase 2 strategy and proof verification evidence
ee580e2 Extend verified deduction rules and add a conditional next-step contract
ca68f96 Record Phase 2.1 soundness tests and paired traversal evidence
d9529f3 Integrate one replay-verified deduction into Salīre gameplay
e93b1ff Record Phase 3 regression and private APK evidence
c0d8649 Restore Salīre artwork, launcher and board colors
8b11d4c Use the supplied four-operation Salīre icon
b4c088f Refine Salīre layouts and replace the About copy
```
