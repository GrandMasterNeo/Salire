# Salīre development status

This is the source consolidation checkpoint. It carries forward the reviewed recovery snapshot `b4c088f614bdab8d2790c1554422a47f44609d5f` and the public documentation checkpoint `bd27375b36350cfc3d94a34146b4287eeabdd35b`.

| Status | Evidence |
| --- | --- |
| Implemented | Editable Android and JVM modules, public-constraint completion, independently counted uniqueness, isolated Reveal Cell, proof replay, and player-authorized one-step assistance. The imported Android UI uses the reviewed launcher, About text and drawer artwork. |
| Verified | A separate checkout restored from the complete Git bundle compiled the Android debug Kotlin sources and generated the merged debug application manifest with JDK 21, Gradle 9.7.0 and Android SDK 37.0. The imported application tree matches the reviewed recovery tree, apart from three inherited store-publishing files kept in the private recovery history. |
| Partially verified | The earlier UI package found 407 unit tests passing. The earlier Phase 3 run included 407 unit passes plus 36 additional passes from the merge-generator and selected integration tasks, and one historical skip. These are historical runs under different task selections. The build of the separate restored checkout did not rerun those suites. |
| Unresolved | Owner-reported Android generation/loading failure for 6×6 through 11×11. The underlying fault on the owner’s device remains unverified. No signing-compatible upgrade test has been performed. |
| Planned | Device-level preview and generation verification, responsive layout and accessibility evidence, launcher asset integration from the new master, native offline Ethical Principles, progressive assistance disclosure and lunar timing changes. Generator experiments and calibration remain deferred. |

The baseline JVM diagnostic exercised each square size 3–11 and each canonical tier with seed 1 for both generators, using a two-second generation limit per case. Classic returned 36 of 45 candidates, including 21 of 30 at sizes 6–11. All 36 matched the requested tier. Merge returned all 45, but 35 differed from the requested tier, including 23 of 30 at sizes 6–11. Every returned candidate independently counted as unique and completed positive proof replay in this sample. These measurements bypass the Android request, preview and rendering paths. They establish a merge-generator tier mismatch and desktop generation delays under the probe limit. The probe limit is a diagnostic and leaves production thresholds unchanged.

The [1254 × 1254 RGBA icon master](../../assets/source/salire-icon-master.png) was preserved from the owner’s supplied archive. Android still uses the imported assets pending multi-density and launcher-mask validation.

See the [generation checkpoint](GENERATION-CHECKPOINT.md) and [requirements reconciliation](REQUIREMENTS-RECONCILIATION.md) for the post-consolidation corrective work.

## Build from source

Use JDK 21 and install Android SDK platform `android-37.0` and Build Tools `37.0.0`. Set `ANDROID_HOME` to the Android SDK. The checked-in wrapper verifies the Gradle distribution checksum.

```sh
cd standalone
./gradlew :gauguin-app:compileDebugKotlin :gauguin-app:processDebugMainManifest
```

## Source lineage and modification notice

Salīre modifies Gauguin. The recovered editable ancestor is [architecture-audit-proofs at 07c27c1](https://github.com/GrandMasterNeo/Gauguin-Logic-Tests/commit/07c27c1dee8b4d8313277c419277982c93484400). The Salīre modifications dated November 28–29, 2026 cover the standalone build and dependency removal, arithmetic and proof verification, save and gameplay changes, and Android branding. The [commit map](SOURCE-COMMITS.txt) identifies the corresponding file changes and dates. The full original history is preserved in the owner's recovery package with its original commit identifiers. The public commits replay the reviewed standalone source onto the existing public documentation history and retain the recorded authorship.

The original [GNU GPL v3 text](../../standalone/LICENSE), [Gauguin acknowledgments and artwork notices](../../standalone/README.md), [Inter font license](../../standalone/legal/OFL.txt) and [Salīre attribution](../../NOTICE.md) apply as documented. Dependency and asset inventory for release remains open.

The [UI and assistance checkpoint](UI-AND-ASSISTANCE-CHECKPOINT.md) records the interface implementation and pending physical-device checks. The [geometry independence checkpoint](GEOMETRY-INDEPENDENCE-CHECKPOINT.md) records later generator changes and controlled verification. The table above describes the earlier source consolidation.
