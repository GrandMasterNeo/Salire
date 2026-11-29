# Salīre development status and evidence register

**Recorded baseline November 29, 2026.** The reviewed owner test build derives from `1786dc0`. The source audit basis is `659131e`. Geometry remains isolated at `e48d715`. See the [master change history](MASTER-CHANGELOG.md) for rationale and evidence; the [requirements matrix](REQUIREMENTS-RECONCILIATION.md) carries unresolved and superseded decisions.

## Current status

- **Working at tested scope.** The editable project builds and independently counts uniqueness and checks complete positive replay for accepted new puzzles. Completion checks public constraints. Compatible save fixtures retain player state. Responsive UI, approved branding and the first Guidance stage have native emulator evidence.
- **Owner-observed.** The owner reported failures on **6×6 through 11×11**, unavailable previews in the reviewed footage, and approval of the progressive assistance experience. Exact successful deliveries in that recording and the hardware cause were not established.
- **Locally reproduced.** On the owner interface evidence path 8×8 and 11×11 previews returned unavailable. The earlier clean 11×11 Mastery request reached its budget and correctly retained an old 7×7. A new 3×3 Discovery was separately delivered by the final tested APK. Generation or rendering cannot be called fixed across sizes.
- **Experimental.** Geometry B has a difficulty-independent initial partition; C has a full five-cell repertoire. B/C have bounded JVM tests and material acceptance limitations. No production activation. No new difficulty calibration or cycler implementation.
- **Release blockers.** Device availability, physical sign/upgrade evidence, unresolved release rights and notices, platform security/privacy evidence and owner release approval remain open.

## Quantitative checkpoints

- The archived matched-seed report records 180 attempts across Classic and its historical expanded arm, with 90/90 and 89/90 generator returns respectively. The latter lost an 11×11 Discovery seed-0 request at its limit. Return counts and unknown independent outcomes stay distinct. These runs predate the current replay and generation delivery contracts.
- The geometry experiment’s A/B/C foreground probe was capped at 1,250 ms. At sizes 6×6–11×11 in seed 1, Classic delivered 21/30, 20/30 and 11/30 respectively, and Merge delivered 19/30, 18/30 and 11/30 respectively. The separate longer app budgets and physical-device timing cannot be inferred from the probe.
- The 360×720 dp owner emulator evidence reports a square 357 dp 7×7 board, keypad height 198→108 dp, board-to-keypad spacing 22.5→6 dp, and fully visible tier choices 3→5. See the [owner layout table](docs/recovery/OWNER-INTERFACE-CHECKPOINT.md#recorded-layouts).

## Verification ledger

The table uses historical final counts for the recorded selection. Failed exploratory runs remain in the source evidence. The recorded final selections below had zero failures/errors unless otherwise stated. A build or JVM suite does not exercise Android UI. A signature is an artifact identity check. Native emulator behavior, owner physical observations and experiential approval are separate evidence.

| Checkpoint | Verification evidence | Scope limit |
|---|---|---|
| Original recovery `a1942b7`, `703b71c`, `884315b` | Original/expanded hashes and two v2 signatures, preserved tree, 264 core and 48 human JVM tests, three archived policy checks. Inherited Android reference assembled. | The reference used a local composite and is a different app identity. |
| Standalone arithmetic `57b49fa` | 342 JVM passes. Clean debug/private release tests, signature/alignment checks, and graph/DEX scan recorded. | APK evidence is build-specific. Named save/read and proof coverage followed. |
| Terminology/gameplay `8814355`, `554ceaa` | 346 JVM passes for terminology; gameplay checkpoint 346 JVM + six save integration passes. No skip recorded for those selections. | Older intermediate signed APKs are identified by recorded hashes. |
| Phase 1 `318bbc8` | 384 passes, one historical skip, Atlas independently verified 65 checksums. Public completion, exact count and cache regression. | No runtime UI, upgrade or APK work in this phase. |
| Phase 1.1 `9a7c818` then `087cb66` | 390 then 391 passes, one historical skip each. Atlas verified 75 checksums for the final package. New deletion/read cancellation fixture. | Device migration remained unverified. |
| Phase 2 `5cadf99` and 2.1 `ca68f96` | 413 and 431 passes respectively with one historical skip each. Independent bounded oracle and replay tests, then ten completed 11×11 traversal traces. | Five seed-1 boards; bounds/rule coverage matter. |
| Phase 3 `e93b1ff` | 443 passes, one skip. 64 selected focused passes; signed APK `d9529f3` verified. | No device session. Mastery diagnostic reached its budget. |
| Branding and layouts `c0d8649`, `8b11d4c`, `b4c088f` | 25 app JVM cases at both branding steps. Later 407 UI checkpoint unit passes with no skips. | Earlier 443 = same-sized 407 unit selection + 36 extra passes in Merge/integration categories. The sample counts have different scopes and are not a proxy for runtime UI. |
| Permanent source replay `c150e4a` | Private bundle mirror restore, copied hashes, restored Android debug Kotlin and manifest tasks. | Build evidence without a new full suite. |
| Generation correction `ecc9c9d` | 447 passes, one skip, bounded JVM request matrix and stale-state regression; Atlas provisionally reviewed. | Physical root cause remains open. |
| UI and assistance `c59ed31` | 456 passes, one skip. Signed build and static resources/manifest, matched-seed comparisons. Owner later approved help experience. | Owner observations do not verify every layout or successful large-board generation. |
| Geometry `e48d715` | 464 passes, one skip, Android source/resource compile, restored bundle, seed-1 A/B/C and limited holdouts. | JVM foreground results and APK package evidence only. C had zero 11×11 deliveries across the recorded 50. [Experiment report](https://github.com/GrandMasterNeo/Salire/blob/e48d715608a1f3f1c47ccc3e58fa6354408d2beb/docs/recovery/GEOMETRY-INDEPENDENCE-CHECKPOINT.md) |
| Owner interface `1786dc0` and documentation `659131e` | 463 passes, one skip, app suite on exact final source, signed APK alignment/manifest, emulator upgrade retained 7×7. Compact layout and native fresh 3×3 observed. | The earlier incremental APK failed because deleted layouts survived. The clean build corrected packaging. Physical execution and all progressive stages remain unverified for the delivered build. |
| ADB and IP audit `659131e` | SDK 37.0.3, one visible running host server and accepted local loopback emulator. APK/signing/log evidence and 830 source hashes reviewed. | Passive ADB audit ran no ADB commands. Available logs provide a partial history. No evidence of physical ADB or wireless pairing, and live authorization list remained unqueried. |
| Owner identity follow-up `a0fe95f` | 427 JVM unit passes with one historical skip, plus 24 selected integration passes (six v1–v3 save fixtures and 18 exact-cover cases). The packaged debug manifest has application ID and default process `com.salire.debug`, the launcher class resolves to `com.salire`, and 24 DEX files have no old package descriptor. APK signature and alignment passed. | Separate private implementation from `659131e`. No device installation, physical testing or data transfer. |
| This reconciliation | Docs and source references, archive/manifest hashes, branch and artifact mapping. | Documentation-only work. No runtime claim follows from publishing it. |

The recurring skip is an already-disabled Merge 9×9 add/subtract case. [Proof spec](docs/recovery/DEDUCTION-PROOF-SPEC.md) · [Generation evidence](docs/recovery/GENERATION-CHECKPOINT.md) · [UI evidence](docs/recovery/UI-AND-ASSISTANCE-CHECKPOINT.md) · [Owner-interface evidence](docs/recovery/OWNER-INTERFACE-CHECKPOINT.md)

## APK register

Digest values identify APK bytes where present or recorded. No APK is linked as a public download. Package identity and signature continuity constrain updates. The original APKs use `io.github.grandmasterneo.calcudoku.personal.debug` and the original signer digest `06cb48c0fd96411d75123599f7849372917109b4ef867fb1f67a516766677c6b`. Recovered signed standalone builds commonly use `org.piepmeyer.gauguin.debug` or its release counterpart, with debug signer digest `e34d4e5dbe08cb37e48bd41ffd8f98dc23e1268955ac1e96fe26651595a83081`. Same-signer tests of reconstructed builds do not demonstrate original-app update compatibility.

| Artifact | Source or relationship | SHA-256 | Evidence |
|---|---|---|---|
| Historical About-and-Moon | Exact source/commit missing | `1bbf0870ad61ed74fe5368249fff6dc31990871a152770a70e6d199613970d68` | Present; v2 verified in recovery. |
| Historical Foundational Player Test | Exact source/commit missing | `6e1335ab0fb58bc727223b5ebd92397bee5143ce990ff55b2db1189135c0716e` | Present; v2 verified. Same app version cannot establish order. |
| Inherited Gauguin reference debug | `07c27c1` subtree plus temporary local build workaround `884315b` | `3c2f96f0516ff2be16a0e9b5760f2ba7bf6bcb07e167419afdeb97a314fa45c9` | Present; reference build and alignment. |
| Early standalone debug | Standalone/arithmetic checkpoint `57b49fa`; exact package snapshot not separately pinned in the report | `3c89ae1f346555e986a696118e50c8bd60c4175f04437620b09ad1111ecea49e` | Recorded; ordinary build-directory debug file has since been replaced. |
| Early standalone private release | Standalone/arithmetic checkpoint `57b49fa`; source snapshot mapping is report-level | `3e2e732ce0e51eefc905c2d3f89ff45e341da5bb148331d5a85574c0657723da` | Present; locally signed and inspected. |
| Early unsigned release staging | Build output adjacent to private release; exact source pin unresolved | `cc68b4d67cf57a32649d37faf953b7fc0e0cef1bb702a67e5d96db310fa103b2` | Present; unsigned staging. |
| Terminology debug | `8814355` | `9295df3c6124a485cea809e331cb5a796ece98e4bf00bda88cee4c45c10f17e2` | Historical matrix reports signature, alignment, terms and permission result. |
| Gameplay/save terminology debug | `554ceaa` | `13ce7d0e7c471e11b783f8ce6a7fbba70714a7743f5c8983834921257385d207` | Historical matrix records signature, alignment and resource checks. |
| Phase 3 debug | `d9529f3` → `4e48a5b` | `939b88cf8bd8fbf8f53030d957bf26e501a7c4fab5293233b10b0b8e9e0f8c88` | Present, private signed test artifact. |
| Branding debug | `c0d8649` → `e62174e` | `17b3ba7bb8d8cce6e9783fe5d0e71c6869d569f653599b4352211c9252505878` | Present and checkpoint inspected. |
| First supplied icon debug | `8b11d4c` → `8195829` | `145772e95c132842dad26aa57cf27055c405cf1c47267debb44434b2bfec55ac` | Present and checkpoint inspected. |
| Screenshot/About update debug | `b4c088f` → `eea77c9` | `cabbda0fcbf8793876c04022f2ff915741b5e7efb8c47d1a0aaaf1ac676ec58b` | Present; replicated in the current private build directory. |
| Corrective UI/assistance debug | `c59ed31` | `74cebf633c48401fe2201327e6b6eac7bd6a087a5fe863e387ec6a5b3a1bf241` | Present; signed for owner testing. |
| Geometry review debug | `e48d715`, implementation `5e58092` | `69b92df08bfc83a262369470fc21fac85676a5e8a151a2149e02a9acf5dfe80a` | Present; separately supplied private experimental test. |
| Intermediate UI build-directory APK | Earlier owner-interface incremental attempt; exact source-to-file mapping unconfirmed | `d5770cdb901bfeef0727df8800fd96031771d482e4564edfa54c211a209ef3f3` | Present. Do not use as owner artifact. |
| Owner interface final debug | `1786dc0`, evidence `659131e` | `20fe63ff987518cfa9c62643f2fa4a3ed441e605c6fe808167e094b0659534fd` | Present, signed/aligned, installed on API 28 local emulator. |
| Salīre identity debug | Private `a0fe95f21ca86771ffcb97d0abcef397579d1b07` | `2ee696e9033aa932e1bc2d43a0c9b9dcc760df69b6eed306f0693182b886dcbd` | Private signed/aligned owner artifact. ID and default process `com.salire.debug`. Android treats this as a separate app. |

## Recovery and branch custody

- **Salire public.** `main` at `c59ed31` includes the generation/assistance baseline. `owner-interface-checkpoint` at `659131e` adds the interface follow-up from the same main. `geometry-independence-checkpoint` at `e48d715` instead applies `5e58092` to that main. The public review branch for this document is based on `659131e`.
- **Salire local.** The pre-existing local `main` points to `5e58092`, unlike public main. Local `salire-source-consolidation` points to `c150e4a`. The detached prior owner build checkout is at `1786dc0`. The private `local/salire-identity-checkpoint` branch is at `a0fe95f`, based on `659131e`. Its separate source bundle restored to the same source tree. No experimental geometry change is a parent of the owner branch.
- **Private recovery.** Current local `work` `b4c088f` descends through all private recovery stages. The all-refs verified bundle records private remote `main` `c5f67ba` as its preserved base. That remote tip is a historical bundle record; no live private remote read was needed. The private working tree, original archive and backups are preserved.
- **Backups.** Prior restoration packages include private `b4c088f` all-refs and source snapshot, corrective public `ecc9c9d`, `c59ed31`, and geometry `e48d715`. Matching hash manifests, restore instructions and output logs were reviewed. [Source replay map](docs/recovery/SOURCE-COMMITS.txt)
- **Original Gauguin-Logic-Tests.** All 26 advertised refs matched the previous audit inventory. A separate filtered Git fetch covered 386 commit objects and 2,988 trees with zero file blobs. It verified ancestry and the selected source subtree without transferring executable artifacts. A branch tip identifies lineage and a tip subject records work at that point. Branch names and tip subjects do not establish which features originally shipped.

### Original branch inventory

Fork point is the merge base with original `main` (ahead/behind counts are from that main). Tip subjects are quoted as history.

| Branch | Tip | Fork point (ahead/behind) | Recorded tip work |
|---|---|---|---|
| `backup-before-very-hard-rename-20261114` | `faef84e458fec4f660943436b55fab8f5357827a` | `25c5a1a1f7` (139/32) | Display VERY_HARD instead of EXTREME in advanced strategy CI labels |
| `backup-logic-matrix-audit-20261115-pre-fixes` | `d21590fa6539e8a3fa737cb6f67d6b26c76b972f` | `25c5a1a1f7` (155/32) | Prevent silent empty seed audits and emit compact verified uniqueness result |
| `backup/main-original-2026-11-17` | `045d8bae0da36098aa86fd777d8d0a3f15e484ae` | `045d8bae0d` (0/0) | Remove duplicate relay file from repository root |
| `backup/modernized-experimental-difficulty-2026-11-18` | `265830c406a5880191466bd1c6ee487d1d616004` | `25c5a1a1f7` (201/32) | ci: handle failing Gradle cells without aborting 45-cell diagnostic sweep |
| `experiment-very-hard-hard-gate-20261115` | `d89559b679bb7971b7374c91b8f5a90d90ace91d` | `25c5a1a1f7` (164/32) | Experiment: compare failing 9x9 Very Hard seed with one-level-lower Hard generation gate |
| `experiment/9x9-zero-origin-seed1` | `077a37f1d5aded7aa538cc5082b2d6cca33974fa` | `25c5a1a1f7` (241/32) | diagnostics: include candidate rejection distributions in generation budget failure |
| `experiment/architecture-audit` | `91618b25d2632fea531a275f975d9b34d00b030a` | `25c5a1a1f7` (257/32) | ci(audit): run isolated read-only source survey and baseline unit tests |
| `experiment/architecture-audit-proofs` | `07c27c1dee8b4d8313277c419277982c93484400` | `25c5a1a1f7` (260/32) | ci(audit-proof): independently rerun all core and human-solver unit tests |
| `experiment/autonomous-generation-lab` | `42e6fad8e4bb7002b89b9343fc9f5e4b0c147049` | `25c5a1a1f7` (253/32) | ci: distinguish generation budget exhaustion in seed reports |
| `experiment/build-modernization` | `42ccf5fbc58436b7686a0a16b9bc1bc20e6cd80c` | `25c5a1a1f7` (187/32) | fix(ci): validate stalled strategy frontier against live registry |
| `experiment/calibrated-thresholds` | `034b30ad64cb9c61dae209998f29dcf3616119be` | `25c5a1a1f7` (163/32) | Fix strategy frontier probe to copy prepared initial-state candidates |
| `experiment/codex-integration-setup` | `c2e6c4001f35258d107d8a7f38259deaf166df18` | `25c5a1a1f7` (254/32) | docs: define Codex guardrails and TAFT workflow for Gauguin |
| `experiment/codex-sweep-recovery` | `58325b1f89728ad32fe1a6a79d406fa594ecce28` | `25c5a1a1f7` (288/32) | Add isolated bounded generation probes for Codex sweep recovery |
| `experiment/difficulty-progression-baseline` | `b3524ed145ede6a583293691529b96b95871688e` | `25c5a1a1f7` (165/32) | Update isolated baseline workflow to Node 24 compatible checkout and Java setup actions |
| `experiment/generator-constraint-hardening` | `52f12dfbfdf1d33a22b58d5b2805c5bc6f50cc1c` | `25c5a1a1f7` (293/32) | revert: remove investigation-added regression tests; evidence collection only |
| `experiment/generator-parameter-calibration` | `ad5cbc10988af4c8409ec2bbc455bbd5825a0d97` | `25c5a1a1f7` (259/32) | docs(parameters): record reproducible four-case sweep and no-merge decision |
| `experiment/main-gradle-upgrade` | `045d8bae0da36098aa86fd777d8d0a3f15e484ae` | `045d8bae0d` (0/0) | Remove duplicate relay file from repository root |
| `experiment/medium-hard-candidate-mix` | `cd6c052f48c574f630e148096f22882542284a4e` | `0aa1cc3580` (4/3) | Build and publish experimental APK before bounded category-generation diagnostics |
| `experiment/original-difficulty-calibration` | `34a70b34304ceefc92c804dc95547fca056e9829` | `25c5a1a1f7` (189/32) | test(ci): run bounded threshold sensitivity on isolated calibration branch |
| `experiment/personal-logic-integration` | `5a40379f1ef789d31b1a9e226fdb6150c6e8399c` | `25c5a1a1f7` (249/32) | ci: independently sweep 11x11 zero-start Hard and Very Hard seeds 0-10 |
| `experiment/seed-one-9x9-two-variants` | `e81cf4062342d05c608baf4f7bf07b4f1432204d` | `25c5a1a1f7` (243/32) | test: run both digit variants at 11x11 Medium with seed 1 |
| `experiment/very-hard-threshold-isolation` | `e515356f1fee05072ae49bc2afb3f9935a58b5ce` | `25c5a1a1f7` (166/32) | Allow 60-second bounded per-size threshold diagnostics |
| `experiment/zero-origin-two-scenarios` | `d9d719fbb0eae0b26b148e99e9a87e180492dd15` | `25c5a1a1f7` (243/32) | ci: run parallel seed-1 and minus-one-origin 11x11 debug comparisons |
| `logic-matrix-audit` | `6c5d124884043fd1821d095be70d77fc10664a2c` | `25c5a1a1f7` (191/32) | build: carry forward CI-verified Foojay 1.0.0 resolver |
| `logic-safety-review` | `132e726fa36ffa78ca81ff701e247223f626d0a7` | `25c5a1a1f7` (10/32) | Make Nishio single-cage checks depend on cage rules, not hidden solution |
| `main` | `045d8bae0da36098aa86fd777d8d0a3f15e484ae` | `045d8bae0d` (0/0) | Remove duplicate relay file from repository root |

The original branch graph starts at `500fbec`. Four refs share or preserve earlier audit states; three names in the table share the current original main tip. The six prioritized recovery branches were evaluated against the two APKs and the preserved editable source; `architecture-audit-proofs` supplied the selected worktree. The broader original audit/CI, threshold, operator and zero-origin branches remain historical research.
