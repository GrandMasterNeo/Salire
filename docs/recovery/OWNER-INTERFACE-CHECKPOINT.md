# Owner interface checkpoint

The device-testing branch starts at the reviewed `c59ed31` UI and assistance checkpoint. The geometry-independence work remains on its own review branch. The rating thresholds, Classic and Merge builders, uniqueness verification, and positive deduction and replay code use the reviewed baseline.

## Menu inventory

| Surface | Before | After |
| --- | --- | --- |
| Navigation drawer | New Game, Restart Game, Load, Save, debug-only Save with comment, Statistics, Settings and Help | The same actions, plus Save with comment in all builds and About Salīre as a named drawer row. The header scrolls with the menu. |
| Drawer header | Salīre logo and artwork linking to About, About button, theme chooser | Clickable logo and artwork, theme chooser with an accessible label, and the named About action in the drawer list. |
| Gameplay bar and overflow | Undo, Erase, conditionally visible Redo, an unlabelled Check Progress button, Solve Next Step, Show Mistakes, Reveal Cell, and Cancel during generation | Undo and Erase keep their gameplay actions. Redo stays discoverable in play and is disabled until available. Check Progress has a named action in overflow. Solve Next Step, Show Mistakes, Reveal Cell and generation Cancel remain available in their existing states. |
| Saved-game list | Load a snapshot, delete one, and Delete All with confirmation | Same menu inventory and confirmations. |
| Assistance | Guidance, Reasoning, Verified Deduction, Apply and Decline. Show Mistakes and Reveal Cell were separate. | The same disclosure stages, wording and authorization. The dialog caps wide-window width and allows action labels to wrap. |
| New Game | Size, shape, Basic and Advanced tabs, five single-select tiers, operations, singleton options, operator visibility, debug Merge cages and Start New Game | All controls remain. The debug Merge switch moves to Advanced, tiers use two columns when text fits, and Start remains outside the scrollable options. |
| About | Approved artwork, disclosure text, Ethical Principles, version, licenses and Close | The same content and offline actions with an artwork frame based on the available window, a smaller title and a fixed Close action. |

The comparison covered the reviewed `4e48a5b`, `eea77c9` and `c59ed31` menu sources. Known prior removals include the upstream issue link, challenge authoring, reveal-cage/whole-solution actions and debug board replacement or solver commands. No active Puzzle Perspectives menu entry was found in those implementations.

## Layout and generation verification

The gameplay layout uses one safe-area inset pass, the same 48 dp bar in portrait and landscape, and a square-cell board that shares space with a bounded keypad. The keypad layers keep the existing tap and hold behavior, while the legacy fixed 3×3 padding and orientation-specific bar reservations have been retired. Board and pencil-mark drawing continue to use the existing cell-relative renderer.

New Game uses a single size-based layout in place of independent fixed-height side and bottom sheets. Preview and options share the window horizontally on wide screens and vertically on narrower screens. The options scroll only their contents and the Start button remains in view. The loading animation keeps the existing artwork and playback timing in a smaller region centered over the board slot.

The active game header reports the delivered board size and rated tier. A transient confirmation appears only after a newly accepted puzzle replaces the active board. Preview, cached and foreground boards must match the request. Failed requests name the selection and state whether the earlier puzzle was retained. The original calculation budgets, cancellation and mathematical acceptance rules remain in force.

## Recorded layouts

Android API 28 emulator, 720 × 1,440 px at density 2, 360 × 720 dp. Measurements come from Android view bounds and square-cell drawing limits. Before and after gameplay used the same restored 7×7 save fixture with pencil marks. The owner's recording was summarized in the directive. The captures here are emulator evidence. The API 28 SwiftShader pass showed stray lines in cage paths. The final gameplay screenshot uses the emulator’s OpenGL renderer, where those lines disappeared without a renderer change in the APK.

| Measurement | Before | After |
| --- | ---: | ---: |
| Drawn 7×7 board width and height | 357 × 357 dp | 357 × 357 dp |
| Keypad height on that board | 198 dp, three rows | 108 dp, two rows of 4 and 3 keys |
| Gap from the drawn board to the keypad | 22.5 dp | 6 dp |
| Fully visible difficulty choices, before any scrolling | 3 of 5 | 5 of 5 |
| New Game preview and shape pane height | 385 dp | 406 dp |
| New Game options pane height | 279 dp | 246 dp |
| Drawer header height above the list | 230 dp | 171 dp |
| About artwork height | 265.5 dp | 129 dp |
| Loading image view | Fitted to the board region | 128 × 128 dp in the recorded 11×11 request |

The 8×8 Discovery and 11×11 Mastery previews returned unavailable in the emulator. The New Game and large-request captures were taken at the first clean implementation checkpoint `42b41c2`. The final layout refinement affects the keypad, game arrangement and About artwork. Its code uses the same New Game and generation handling. The 11×11 Mastery foreground request ended unavailable after about 30.5 seconds of emulator wall time. Its status named the request and the underlying board still identified itself as the earlier 7×7 Mastery game. This is a failed generation attempt and a verified retained-board transition. It establishes neither a generator fix nor physical-device performance.

The final signed APK installed over the previous debug package in the emulator and reopened the same saved 7×7 board. Its gameplay, drawer and About proportions are recorded in the final APK captures. The overflow shows Redo, Solve Next Step, Check Progress, Show Mistakes and Reveal Cell. The final APK also opened Guidance on the newly delivered 3×3 board, with both Decline and Show reasoning visible and with the deduction outcome still undisclosed. The original save and proof test suites passed. Rendering and application through the remaining assistance stages still need a device check.

The final APK also completed a foreground Classic 3×3 Discovery request after its preview had been unavailable. The captured sequence shows the 3×3 selection, the 3×3 loading label, and a new 3×3 Discovery board replacing the saved 7×7 game. This is a successful native delivery in the emulator.

## Regression and packaging

| Selection | Passed | Failed | Errors | Skipped |
| --- | ---: | ---: | ---: | ---: |
| Core JVM | 317 | 0 | 0 | 0 |
| Human solver JVM | 70 | 0 | 0 | 0 |
| Merge JVM | 2 | 0 | 0 | 1 |
| Android JVM | 37 | 0 | 0 | 0 |
| Selected core integrations | 30 | 0 | 0 | 0 |
| Selected human solver integrations | 7 | 0 | 0 | 0 |
| **Total** | **463** | **0** | **0** | **1** |

The historical skip is the Merge 9×9 addition/subtraction fixture. The first focused pass timed out on a saved-game resume regression while the emulator and compilation were competing for CPU. It passed in the full run under its existing timeout. The first incremental APK carried deleted resource qualifiers and failed to launch. The clean APK contains exactly the intended portrait and landscape gameplay layouts and the single New Game layout. The app JVM suite was repeated on the final build source.

The signed owner APK is built from `1786dc0c1dcf14580a8df7c66251b0f480633531`. APK signature and alignment verify. Its package ID and certificate match the previous debug APK. The manifest has no Internet permission. The owner APK and screenshots are delivered separately from the public source checkpoint.
