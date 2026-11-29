# Salīre source provenance

## Verified source relationships

- Original editable Salīre source, the two original APKs, and the subsequently reconstructed standalone project have separate provenance. The preserved Gauguin ancestor is `07c27c1dee8b4d8313277c419277982c93484400:upstream/gauguin`, verified as tree `187efc643af5d4216d921288c8ed38dc6f6fdbb3`. Private recovery commit `a1942b7` preserves those 1,024 files and modes.
- The original recovery archive matched SHA-256 `630fbd32e979445ac9a77da61607866d447ee48aa53eb13edd3592539d209f04`. It contains the two APKs, disassembly, decoded resources, and archived specifications and calibration. The APKs show branding, launcher and moon assets, and mathematical class records. Their exact editable source and active wiring are unresolved.
- The owner-interface implementation descends through the public source replay. [Source commit map](docs/recovery/SOURCE-COMMITS.txt) documents the relation to the private commits. Source reconstruction continued in both legs; archived classes or requirements alone are insufficient to declare code restored.
- The original branch graph audit covered 26 advertised branches and 386 reachable commit objects. The preserved ancestor subtree is verifiable from that graph. `06ca7c7`, `salire-deduction-baseline-dbd14aa` and `salire-foundational-baseline-4bf9e1e` remain unrecovered. The term “missing” is limited to available refs and examined objects.
- Source/artifact continuity from the original archive, private backup and public replay is documented in [development status](DEVELOPMENT-STATUS.md). Tracked test and build records guide reproduction without altering the originals.

## File-level comparison

The local provenance checkpoint on active `659131e` compared exact Git blobs with the preserved ancestor. It verified all 830 tracked SHA-256 values and 804 active paths. There were 568 same-path exact matches, two same-byte matches at other paths, 145 changed files at upstream paths, and 89 active files with unresolved lineage from that comparison. First addition and last touch refer to the public replay timeline. Moved, rebuilt or rewritten code may still derive from an earlier source. The event record remains useful without inferring copyright ownership from a changed name or path.

| Material | Provenance and limits |
|---|---|
| Upstream code and tests | Gauguin-derived material at the recorded ancestor and its earlier credited projects remains subject to the applicable grants. Preserve notices, authorship and covered-source obligations. |
| Newly introduced mathematical expression | Phase 2 and 2.1 introduced witness/replay, richer rules and a separately implemented test oracle. They are documented AI-assisted checkpoints. The production path reuses source contracts and exact-cover infrastructure. Mathematical independence in a bounded verification test supplies no provenance or legal-independence finding. |
| Human contributions | Owner-supplied requirements, wording, supplied artworks, selection decisions and experiential approval are documented. Rights, contributors and individual expression need evidence specific to each artifact. |
| AI-assisted work | Record role, date and source evidence where available. Retain upstream notices and avoid a blanket assignment of authorship or exclusive ownership. |
| Recovered graphical material | Sixteen lunar frames matched the two historical APKs. Reconstructed rendering, original icon vectors and promotional material have different source evidence. The current owner-approved icon derives from a supplied 1,254 px master. Separate confirmation of final artwork grants is pending. |
| Build tools and libraries | Gradle wrapper scripts expressly identify Apache-2.0. Artifact-level notices and full resolved transitive licenses remain open. Google Maven, Maven Central and plugin sources remain service-specific build dependencies. |
| Font binaries | Three Inter TTFs are exact ancestor bytes. Their headers identify Inter and SIL OFL 1.1. The retained OFL notice names Lato. Verify the grant and matching Inter notice for the bundled versions and preserve current attribution in the meantime. |

## Release and zero-cost IP practice

Verify exact grants from the files, owners and artifacts. The root and standalone project include GPL version 3 text, and the app attribution names version 3. The prior audit did not certify whether all grants use a version-3-only or later-version option. Retain `LICENSE`, [notice](NOTICE.md), [copyright record](COPYRIGHT.md), [third-party notice](THIRD_PARTY_NOTICES.md), the [release compliance gate](RELEASE-COMPLIANCE.md), and historical app attribution. An eventual release still needs complete corresponding source, build/install information where applicable, grant/exception coverage, third-party license checks and preserved modification notices.

Keep dated author/assistance records and hashes with original evidence in private custody. Record who made and reviewed concrete contributions without submitting private notes, backup contents or signing files to GitHub. Preserve the open-source direction and lawful upstream rights while reviewing independent implementation on a component-by-component basis. This checkpoint makes no exclusive ownership, clean-room, patent or trademark claim and initiates no filings or paid work.

The separate owner-authorized APK namespace move to `com.salire` keeps the earlier copyright and license evidence. The in-app credits were retained as a dedicated bundled attribution resource. The rename is not a finding of independent implementation.
