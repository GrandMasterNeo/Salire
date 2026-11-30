# Salīre foundational modular cycler

**Theoretical specification submitted for independent Atlas review.** Source baseline [development reconciliation 61de0f5](../../../MASTER-CHANGELOG.md). The owner’s November 30, 2026 A–K progression and six feedback edges govern this specification. Classic, Merge, and the signed owner identity build remain separate controls and artifacts.

[Correctness, termination and complexity](THEORETICAL-ANALYSIS.md) · [Arithmetic ceilings](ARITHMETIC-CEILINGS.md) · [Atlas review gates](ATLAS-REVIEW.md)

## Governing progression

**A → B → C → D → E → F → G → H → I → J → K**

| Stage | Owner-approved responsibility | Proposed contract and retained state |
|---|---|---|
| **A — Initialization** | Establish seed, numerical domain, immutable constraints and budgets. | Validate the policy schema, version and precedence. Pin the domain, permitted operators, target cap, singleton policy, proof rules, budget and evaluator version. Carry the requested tier for H and later gates. First-pass stages B–G have no tier input. A may reject an unsupported mathematical profile without consulting the tier. H reports missing tier calibration. |
| **B — Geometry construction** | Construct connected cages independently of difficulty. | Return a connected, nonoverlapping, complete partition with stable cell and cage order. Use only allowed geometry inputs and a purpose-specific seeded stream. Validate geometry before it is handed to C. Preserve an immutable partition checkpoint. |
| **C — Numerical incorporation** | Incorporate a mathematically valid Latin-square witness. | Build or choose a witness matching the partition and domain. Check all rows and columns and generation-only restrictions, including the approved repetition cap. Preserve the partition if a numerical alternative exists. The witness stays construction-local. |
| **D — Arithmetic feasibility** | Determine feasible operations and target integers for each cage. | For each allowed operator derive its exact legal target from the witness tuple, confirm arity/eligibility and enforce the display cap. Report per-cage lists or an explicit incompatibility. A fixed tuple and operator determine their target. Alternative targets require a compatible operation change or a new witness. |
| **E — Adaptive arithmetic incorporation** | Distribute allowed operations and targets according to feasibility and remaining distribution constraints. | Choose from D’s exact pairs. Initial selection reads no tier. Preserve feasible decisions elsewhere under a local edit and account for remaining capacity. Under a verified downstream return, rank alternative allocations using its evidence. Every alternative is a proposal requiring F–J. |
| **F — Local validation** | Validate structural and arithmetic constraints. | Recheck coverage, connectivity, domain, local rule well-formedness, witness compatibility, target cap and applicable approved generation constraints. Arithmetic or target incompatibility triggers the local return to D. Diagnose broken internal invariants and inconsistent encodings. |
| **G — Permutation analysis** | Determine positional permutations, candidate densities and interconnected relationships. | Enumerate complete ordered public cage relations. Build support, row/column and cage links, and descriptive candidate projections. Preserve exact cage semantics including hidden-operator alternatives. A stopped enumeration is incomplete and cannot certify feasibility or feed a full score. |
| **H — Difficulty evaluation** | Evaluate difficulty after numerical and arithmetic incorporation. | Compare the completed public candidate against the requested tier using the frozen authorized evaluator/profile. Log descriptors separately. A proven tier mismatch returns to E. An unavailable calibration or incomplete measurement is a distinct outcome. J’s later proof descriptors do not silently revise this classification. |
| **I — Independent uniqueness verification** | Verify exactly one mathematical solution. | Exact counting uses only the current public puzzle, independently of witness and proposer state. Validate the unique board against disclosed rules. For a multiplicity counterexample validate two distinct completions, where supplied. A cutoff is unknown. Keep exact assignments outside positive deduction and gameplay. |
| **J — Independent deductive certification** | Certify complete positive deduction and replay the proof. | Generate and independently replay a complete proof on the public puzzle, with no guessed branches, Nishio, exact-solution fallback, witness or player state. An observed supported-rule stall is a refinement signal with a limited meaning. A failed or invalid replay cannot certify. |
| **K — Final certification and delivery** | Deliver only the fully certified puzzle and release transient generation data. | Confirm that F/G/H/I/J evidence binds to the exact accepted version and profile. Atomically publish a matching puzzle only to the live request. Release witness, caches, proof working state and feedback ledger on every exit. |

Within a cage, row/column membership and canonical order matter. A generation-only filter can reject a witness at C or F. G, I and J still see every candidate allowed by the disclosed puzzle.

## Reconciliation with the previous inventory

The [alternative mapping at 61de0f5](../../../COMPONENT-INVENTORY.md#modular-cycler-research) recorded a historical review draft. The preserved [orchestration contract](../../../standalone/docs/Salire-Cycler-Spec/ORCHESTRATOR.md) and [policy modules](../../../standalone/docs/Salire-Cycler-Spec/constraints/) supply requirements and evidence. Their stage assignments and proposed defaults remain historical.

| Prior draft | Owner sequence | Resolution |
|---|---|---|
| A policy and B request-local initialization | **A** | One initial stage owns immutable policy, seed, streams and budgets. B now means geometry. |
| C combined geometry and numerical witness | **B then C** | Separate stages with independent inputs and checkpoints. Geometry comes first in this research specification. |
| D clues and positional enumeration | **D, E and G** | Separate per-cage feasibility, adaptive allocation, and analysis of the resulting public relations. F validates before G. |
| E validation and preliminary assessment | **F then H**, with **G** between them | Difficulty evaluation reads the analyzed public puzzle. The inspection used at F/G has no requested-tier input. |
| F exact verification | **I** | F is local validation. H screens a fully formed proposal before I. |
| G proof and H post-proof profile | **J** for proof, **H** for difficulty | Keep measured post-proof descriptors at J or in research reports. A future definition that needs J output for the H decision is a separate review question. |
| I as a dedicated refinement stage | **Six specified feedback edges** | Refinement is a transition with evidence, edits and rollback. The letter I belongs to uniqueness. |
| J final publish and K typed cleanup | **K** | Final validity, active-request commit and cleanup share the terminal stage. J independently certifies deduction before K. |

### Conflicts resolved or held for review

- [Archived geometry module](../../../standalone/docs/Salire-Cycler-Spec/constraints/03_geometry.json) has tier-indexed cage-size sampling weights. This conflicts with the initial tier barrier. Retain the archival file and exclude these tier-indexed inputs from B in any future cycler. Keep research on existing control repertoires or a separately approved neutral geometry profile.
- The archive allows a witness before its geometry proposal and evaluates the completed trace profile after proof. In the owner sequence geometry precedes the witness and H precedes I and J. H uses the frozen authorized evaluator. J emits post-proof observations without changing the H rule or reopening classification. A future proof-dependent classifier requires a separate review of its dependencies.
- The earlier 56/28/13/3 percentages are an aggregate experimental target. They do not constitute a hard per-board quota. E can enforce mathematically well-defined remaining distribution constraints only where authorized. Thresholds, weights, cage-size policies and quotas stay in place.
- The archive requires invalid proof to abort certification. Interpret J’s owner-approved return as applicable to supported-rule stalls and other non-certifying outcomes attributable to the proposal. An invalid verifier/replay record is a diagnostic fault. It supplies no mathematical action for E. Atlas should review this distinction.

## Loop 1 — local correction

| Edge | Trigger and preserved work |
|---|---|
| **F → D** | A confirmed arithmetic/target conflict returns to feasibility with the failing cage, tuple and predicate. B’s partition and C’s witness remain available. Follow D→E→F for any revised clue. Unexpected corruption of a B/C invariant fails closed. |
| **D → C** | Arithmetic alternatives are exhausted for the current witness under the approved profile. Preserve B. Infeasible remaining allocation at E returns an exhaustion result to its feasibility owner. D can return to C only with scoped evidence of exhaustion, or choose another already valid option within its remaining budget. |
| **C → B** | C proves its scoped numerical alternatives exhausted or identifies structural incompatibility. Rebuild or repair the partition under B’s tier-independent construction policy. State the scope of the exhausted alternatives. |

A local dead end may arise after genuinely exhausting the options for one frozen witness. A numerical or arithmetic timeout enters the request’s unknown or budget outcome. It does not establish exhaustion for the current checkpoint, let alone other witnesses or partitions.

## Loop 2 — global correction

| Edge | Signal and proposed refinement |
|---|---|
| **H → E** | A complete classification misses the requested tier. Use G’s positional support and interactions to rank feasible E alternatives. A cage is a contributor to a measured proxy unless a narrower causal claim is supported by an exact comparison. |
| **I → E** | Independent exact verification establishes multiple solutions. Rank cages where public relations could separate a competing, validated completion from the construction witness. Keep B/C intact while E can propose a compatible edit. |
| **J → E** | A supported-rule stall or proposal-level certification failure leaves part of the proof unresolved. Use the replayed prefix and remaining support structure to propose E changes. Complete affirmative proof remains the basis for positive certification. |

On a global return, E considers arithmetic alternatives from D. When that scoped search is exhausted, B/C reconstruction uses the local mechanisms. A proposed edit travels through F → G → H → I → J again. Prefer a bounded local edit that preserves valid work. Permit a budgeted, admissible multi-cage edit or non-improving exploration step followed by re-evaluation. Unsuccessful trials restore the checkpoint without restoring spent budgets or consumed randomness. No loop adjusts thresholds, candidate legality or the player’s saved state.

### Counterexample-directed arithmetic correction

Fix construction witness **W** and independently validate a competing completion **X** of the current public puzzle. Prefer **X ≠ W**. If the exact checker establishes multiplicity without supplying a competing board, record multiplicity without fabricating a counterexample.

1. Compare the ordered tuples of **W** and **X** in every cage. Where they are identical, a witness-preserving clue on the same cells cannot reject **X**.
2. For each viable operator–target pair from D, require the **new public relation** to admit the tuple of **W**. An exact test that the relation rejects the tuple of **X** is a valid local separation. For hidden operators use the disclosed union relation, including every eligible interpretation of the target.
3. Respect E’s approved allocation constraints. A group of edits can reject several retained counterexamples. Count only actual separations and recheck shared dependencies. A replacement can also admit assignments the old clue rejected, so rerun uniqueness after each proposal.
4. Keep construction evidence in the repair controller. Pass the revised public puzzle to I and J separately. The exact checker and its completion examples never supply positive deduction steps.

G’s row/column links, cage incidence and tuple support, together with bounded counterexample records, help identify where a defect originates. A cutoff, a rare tier or a stalled trace alone identifies no faulty mathematical rule.
