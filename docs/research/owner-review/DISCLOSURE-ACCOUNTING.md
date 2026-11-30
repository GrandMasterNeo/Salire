# Owner decision record — disclosure accounting

**Pending owner approval.** This record is separate from the cycler. Keep the current voluntary Guidance → Reasoning → Verified deduction → explicit Apply experience.

## Observed behavior

The current UI states that **Cells Revealed tracks the Reveal Cell action**. When the player chooses the outcome, a deduction placement can display a concrete cell and digit before any application. Applying it passes the non-reveal flag. An exclusion only names the candidate removed. The separately confirmed Reveal Cell path uses exact verification and marks the cell when it enters a value. The count used by current local statistics depends on that reveal flag. Completed games still increment solved totals. [Next Step dialog](../../../standalone/gauguin-app/src/main/kotlin/org/piepmeyer/gauguin/ui/main/SolveNextStepDialog.kt) · [Outcome explanation](../../../standalone/gauguin-app/src/main/kotlin/org/piepmeyer/gauguin/ui/main/NextStepExplanation.kt) · [Game](../../../standalone/gauguin-core/src/main/kotlin/org/piepmeyer/gauguin/game/Game.kt) · [Statistics](../../../standalone/gauguin-app/src/main/kotlin/org/piepmeyer/gauguin/preferences/StatisticsManagerImpl.kt)

## Discrepancy and proposed review

The earlier requirement says an explicitly disclosed cell value should be accounted for transparently. The current feature counts explicit Reveal Cell actions, while a verified placement outcome may also disclose a value. A conditional proof outcome can depend on player-entered assumptions and is different from independent exact verification. A player may read an outcome, decline Apply, and continue unchanged. Tying the historical flag to merely viewing a conditional placement would alter both what the statistic means and when it appears.

Obtain explicit approval for either retaining the documented Reveal Cell-only meaning or introducing separately labeled accounting for a voluntarily viewed placement outcome. Define what happens on duplicate views, view without apply, conditional proofs, apply/undo and resumed games before changing anything. Guidance, reasoning and exclusion are not cell-value disclosures. Keeping a disclosure history would also require an explicit local storage and privacy decision. Exclude penalties, progression effects and new automatic disclosures under either choice. No changes to wording, behavior, statistics or save format were made for this checkpoint. [Requirements reconciliation](../../../REQUIREMENTS-RECONCILIATION.md)
