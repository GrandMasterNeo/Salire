# Salīre menu reconciliation

**Current scope** `659131e`, with layouts and labels from the owner-interface APK source `1786dc0`. Compared with the preserved Gauguin tree, inherited standalone `e9a4dbd`, Phase 1.1, Phase 3, the branding follow-ups, and `c59ed31`. The inventory follows programmatic actions, Android menus, option panels, settings, and dialog affordances. The original two APKs also show Salīre About and Show mistakes but their complete set of reachable actions cannot be inferred from resource strings alone.

## Navigation and gameplay

| Action | Earlier record and change | Current availability and rationale |
|---|---|---|
| Open navigation | Inherited drawer toggle; header originally pinned at short heights. | Labeled opener and scrollable header/list after `42b41c2`; reduces obscured entries. |
| New Game | Inherited. Later first launch stopped creating a placeholder board. | Opens options. Starting and resuming remain distinct. |
| Restart Game | Inherited. Phase 1.1 invalidated stale prefetch and restarts the same puzzle after confirmation. | Drawer action and confirmation. No unrelated snapshot deletion. |
| Load | Inherited saved-game list. Phase 1.1 added safe filename/read ownership. | Existing snapshots are listed, with Load and Delete per row and Delete All in the toolbar. Destructive actions still require confirmation. |
| Save | Inherited. Active autosave remains a separate slot. | Ordinary named save in drawer. |
| Save with comment | Present upstream and restricted to debug in the immediate pre-owner checkpoint. | Promoted to all builds in `42b41c2` as part of recovering discoverability. |
| Statistics | Inherited, with end-screen shortcut and local persistence. | Drawer and solved card. Mode choices are inventoried below. |
| Settings | Inherited. | Native preferences; details below. |
| Help | Inherited. | Drawer Help and local dismiss action. No restoration of obsolete web entry. |
| About Salīre | Branding restored logo/art entry. `c59ed31` made it discoverable in the header. | Named drawer row since `42b41c2`; logo and promotional art remain clickable. A scrollable header makes the row reachable on compact windows. |
| Choose theme | Inherited header theme control. | Accessible label added; retains color-mode and palette choices. |
| Upstream issue link | Inherited drawer action, removed in `e62174e` during standalone branding. | Intentionally absent from the offline drawer. Upstream attribution stays in license material. |
| Challenges | Editable upstream contained `ChooseChallengeActivity` and `Challenges`. The two original APK manifests omit the activity. | Intentionally removed from reconstructed active runtime in `eea77c9` following the owner request. |
| Undo and Erase Cell | Inherited. | Toolbar. Undo is enabled when available; erasing targets the selected cell. |
| Redo | Added to the menu by `4e48a5b`; later only appeared when actionable. | Listed during play and disabled until meaningful, since `42b41c2`. |
| Check Progress | Previously a lower, unnamed control. | Named overflow action after `42b41c2`. The balloon counts current public-rule conflicts; Show mistakes highlights their cells. |
| Show mistakes | Present in the recovered APK and inherited gameplay. | Overflow. Highlights mistakes using game checks without applying a solution or a deduction. |
| Reveal Cell | Historically labeled with cheat-related terminology in the inherited code. Owner’s neutral migration `b71d79f` added explicit confirmation; provenance/answer isolation follows in `51895db`. | Overflow, with Cancel/Reveal Cell. Acts on the chosen cell under independent exact verification. Existing wire aliases are confined to compatibility. |
| Cancel generation | Introduced in bounded-request UI. | Appears only during an active request. Failure dialog has Try again and Cancel; dismissing leaves a previous board intact. |
| Reveal Cage and Show Solution | Inherited app exposed both. | Intentionally removed in `b71d79f`. |
| Solve from Here and automatic whole-board completion | Upstream had ordinary or developer solve/check controls. `b71d79f` removed solver-menu and simulation actions; `51895db` removed residual automatic-completion paths. | Deliberately absent. Ordinary Fast Finishing still requires one tap per entry. |
| Simulate Game Solved, Simulate 100 Games, Simulate 1,000 Games | Historical debug actions. | Removed from active toolbar in `b71d79f`. |
| Debug solve from start/here, with/without Nishio | Four inherited debug siblings. | Removed in `b71d79f`; legacy diagnostic strategies remain distinct from the game UI. |
| Debug recalculate difficulty, create unsolved grid, create Nishio grid | Survived Phase 3 and early branding. | Removed in `c59ed31` to avoid debug paths that could replace an active board outside the verified route. Experimental backend research remains branch-scoped. |

## New Game and related screens

| Surface | Historical change and current choices |
|---|---|
| Basic and Advanced | Inherited panel tabs. Adaptive options in `42b41c2` keep Start outside the scrolling pane. The debug-only Merge cages selector moved to Advanced. |
| Size and shape | Board width/height, Square board and Rectangular board, bounded by configured support. Positive decimal new games. Preview is a view of verified public constraints with a quieter label; unavailable is explicit. |
| Difficulty | Five single-select tiers: Discovery, Refinement, Implementation, Unification, Mastery. A tier carries one through five stars. Historical Very Easy through Extreme aliases retained for migration only. Incorporation was superseded by Unification. Any/Random and multi-selection were explicitly retired for new games by `c59ed31`. Ambiguous old selections require a fresh choice. |
| Cage options | Operations choices for all arithmetic, plus/minus, plus/multiply and multiply only; operator visibility; singleton policy options including fixed, dynamic and none. Current configuration availability and promotion are separate from the presence of an option. Experimental preflight identifies contradictory 11×11 selections. |
| Start New Game | Formerly easier to scroll out of reach; fixed action after `42b41c2`. Unselected or invalid requests are gated. Loader and failure panel identify the request independently of any displayed retained board. |
| Result card | Statistics, play again with same configuration, play with different options. Retains end-screen status, first/best-time messaging and celebration. Generation from a saved invalid/multi-choice setup routes through explicit New Game selection. |
| Load Game | Per-row Load/Delete, toolbar Delete All, ordinary navigation back, and confirmations with OK/Cancel. No save-capacity or eviction changes. |
| About | Approved artwork, native description, Ethical Principles, version, License and attribution, Close. Ethical Principles and licenses each have a native Close action. The original Ethical Charter remains a separate document. |

## Assistance, settings and statistics

- **Solve Next Step** arrived as the verified single-step action in `4e48a5b`. In the owner-approved progressive flow from `c59ed31`, the request can be canceled. Guidance offers Decline or Show reasoning. Reasoning offers Decline or Show outcome. Verified deduction offers Decline or Apply Deduction. Apply independently rechecks the current revision and edits at most one cell once. Back/cancel leaves play unchanged. `42b41c2` updates dialog proportions and wraps actions without changing the wording or sequence.
- **Assistance results** include applied, declined, canceled, no supported deduction, detected contradiction, limit reached, unavailable proof and changed state. These statuses have no automatic reveal or player penalty.
- **Display settings** include Maximum cell size, Pencil marks at game start, Layout of pencil marks, Show game timer, Show full screen, Keep screen on and Stop confetti directly at game start.
- **Accessibility and Game Assistance settings** include Draw broad cage frames, Use Fast Finishing Mode, Highlight incorrect maths, Highlight duplicates, Auto-remove pencil marks and Fill single cages at start. The inherited English “maths” string and default-on note cleanup are outstanding reconciliation items. License and attribution is an offline action.
- **Color and theme chooser** includes Light, Dark, System Default, Salīre Theme, Dynamic Colors where supported, Monochrome and relevant plain-black background option.
- **Statistics controls** include board-size filters and All, Reset with OK/Cancel, Close, chart views for difficulty/duration/streaks, and scatter versus duration presentation. The retained legacy views and entry points need physical accessibility review. Statistics remain local.

The compact API 28 emulator confirmed that Save with comment, Help, About, Redo, Check Progress, Solve Next Step, Show mistakes, Reveal Cell and initial Guidance controls are discoverable. New Game showed all five choices and Start. Later progressive actions, all settings variants and locale/layout combinations were not fully exercised on that build. This audit found no additional omission in the compared active drawer and toolbar. Static Puzzle Perspectives remains a documented future surface. See [owner-interface screenshots and measurements](docs/recovery/OWNER-INTERFACE-CHECKPOINT.md).
