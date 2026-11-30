# Owner decision record — pencil-mark control

**Pending owner approval.** This record is separate from the cycler. The approved progressive assistance experience stays as implemented.

## Observed behavior

The inherited **Auto-remove pencil marks** setting defaults to enabled in [preferences XML](../../../standalone/gauguin-app/src/main/res/xml/root_preferences.xml). The [preference reader](../../../standalone/gauguin-app/src/main/kotlin/org/piepmeyer/gauguin/preferences/ApplicationPreferencesImpl.kt) also falls back to enabled. In [Game](../../../standalone/gauguin-core/src/main/kotlin/org/piepmeyer/gauguin/game/Game.kt), an ordinary placement can delete that digit from peer notes in the same row and column. The helper records the affected peers for ordinary grouped undo. Placing a number by the ordinary path also clears marks in the edited cell. The optional start-with-notes and fill-singleton behaviors are separate actions/preferences. Inspect the full lifecycle of those choices before changing defaults.

The approved Solve Next Step placement takes the distinct path with peer cleanup disabled and keeps the selected cell’s stored notes. Applying an exclusion changes the specifically authorized one note. Reveal Cell disables peer cleanup and uses the ordinary setter for the revealed cell. Neither behavior gives the cycler access to marks as mathematical premises. [Cell value and note setters](../../../standalone/gauguin-core/src/main/kotlin/org/piepmeyer/gauguin/grid/GridCell.kt)

## Discrepancy and proposed review

The owner requires player-owned pencil marks and forbids hidden or unexpected candidate mutation. A visible but default-on preference allows changes without a new player’s affirmative choice. This is a product-policy issue separate from whether the groups are reversible or whether eliminating the peer digit is mathematically justified.

The owner can consider an opt-in default for new users, preserving an explicit existing preference, or deliberate changes to the available setting. Confirm handling of older installations where a default may already be stored, selected-cell marks, per-game startup population, ordinary entry, reveal, undo/redo, save/resume and accessibility before approving a change. Keep conditional deductions answer-free and leave unrelated notes intact. No gameplay or preference changes were made for this checkpoint. [Requirements reconciliation](../../../REQUIREMENTS-RECONCILIATION.md)
