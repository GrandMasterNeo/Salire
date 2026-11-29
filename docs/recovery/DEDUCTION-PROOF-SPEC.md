# Salīre deduction witness and replay specification

## Trust boundary

`PositiveDeductionSolver.solve` accepts a `PublicPuzzle`. This immutable projection holds dimensions, permitted digits, ordered cage cells, targets and disclosed operators. It contains no answer, entries or pencil marks. Certification starts with the full permitted digit set at each cell. A cage given follows from its public clue and is reduced through the same proof machinery. Global certification has no player-state seed. The conditional next-step contract below has a separate replay entry point. The player can continue using any valid method and order.

The producer searches for typed premises. It calls the core `ProofSession` to prove and record each proposed effect. The separately callable `PositiveProofVerifier.replay` constructs a new session from the supplied public puzzle and recomputes the effect of every premise in order. It requires no producing solver, legacy strategy implementation, saved state or mutable proposal cache. The producer and replay share the theorem kernel and public positional enumerator. An independent small-board test enumerator uses separate arithmetic and Latin checks to audit the rules. The production exact-counting implementation and isolated reveal assignment API are outside this call path.

## Version 1 record

The serializable root `DeductionProof` contains `version`, `puzzleSha256` and ordered `witnesses`. The puzzle digest hashes UTF-8 dimensions, sorted digits, and each cage's ordered positions, target and ordered permitted operators. Reordering cage indices changes the digest. The digest binds a trace to a rule definition. It carries no trusted claim of correctness.

Each witness contains the following fields.

| Field | Meaning |
| --- | --- |
| `strategyId` | Stable theorem identifier. Replay checks its agreement with the typed premise. |
| `premise` | Serialized discriminator and rule-specific positions, cages, line indices, digits or cardinalities. The theorem table defines the justification for that premise. |
| `rows`, `columns` | Zero-based coordinates of the involved cells. A cell ID is zero-based row-major. A proof line names its axis and zero-based index. |
| `domainsBefore` | Complete current domains for all premise and affected cells, keyed by cell ID. Every premise is recomputed using the verified prefix. |
| `cageAssignments` | Zero-based cage index, current ordered tuple count, and SHA-256 of the canonical surviving positional relation. Enumeration uses sorted digits, stored cage position order, and all disclosed operator alternatives. Tuples join digits with commas and join rows with semicolons. Replay reconstructs the relation rather than trusting a claimed count, checksum or supplied subset. |
| `domainsAfter` | New nonempty domains for changed cells only. The set difference from `domainsBefore` identifies every eliminated candidate. |
| `placement` | An optional cell/digit confirmation. Only a previously unconfirmed singleton domain can be placed. |
| `dependencies` | Zero-based indices of the latest domain changes for cells in the witness scope. These edges record conservative state provenance. They do not establish that a step or strategy was mathematically necessary. |

Version 1 compares the entire canonical derived witness with the supplied record. False dependencies, stale domains, fabricated placement, incomplete tuple relations and unsupported edits cannot contribute to certification. A narrowed domain stays inside the prior domain and cannot be empty. A pure confirmation is recorded only once. Version 1 is intended for local analytical evidence. The project has no untrusted network parser or persisted player proof cache.

## Admitted theorems

A full line has one cell per allowed digit and therefore contains every digit exactly once. A shorter rectangular line only enforces at-most-once. All cage premises use complete position-preserving local support. A tuple must satisfy the disclosed arithmetic and cannot repeat a value within a shared row or column.

| Strategy identifier | Justification and effect |
| --- | --- |
| `SinglePossibleInCell` | Confirm the sole digit of a current singleton domain. |
| `FixedDigitExclusion` | A singleton domain consumes its digit in either containing line. Remove the digit from the other cells of the named line. |
| `RemovePossibleWithoutCombination` | Intersect each cage cell's domain with digits appearing at that position in all viable tuples taken together. |
| `SinglePossibleInLine` | All except one cell of a full line lack a required digit. Restrict its one position to that digit. |
| `NakedSubset2`–`NakedSubset4` | Two to four distinct cells in one line have a joint domain of their cardinality. Each member has two or more options. These cells must exhaust those digits, so remove those digits from other cells in the line. |
| `HiddenSubset2`–`HiddenSubset4` | In a full line each selected digit has support, and their positions are confined jointly to the same number of cells. Restrict those cells to the selected digits. |
| `CageForcesLineDigit` | Every surviving cage tuple contributes the digit in the cage/line intersection. Exclude it from the rest of the line. |
| `LineForcesCageDigit` | All positions of a required digit in a full line lie in one cage. Filter that cage's tuples to those placing the digit in an eligible intersection cell and project the survivors. |
| `CrossCageCombinationSupport` | A tuple must have a compatible tuple in the second relation across all shared rows or columns. Compare at most 10,000 tuple pairs, filter the first relation and project survivors. This test uses simultaneous local support. |
| `PositionalFish2`, `PositionalFish3` | Each full base line must use the digit. At least two positions in each base remain, and their union lies in exactly as many perpendicular cover lines as base lines. The cover lines each consume one occurrence, so remove the digit from non-base cells there. |

The rule families rely on necessary public constraints. They include no speculative placement, trial propagation, Nishio rule or fallback to exact search. A finite projection checks all members of its local relation and may prove several exclusions in one witness.

## Outcomes and execution limits

`Deduced` requires fresh complete replay, a verified placement at every position and final satisfaction of public cage and Latin constraints. Mathematical uniqueness can be tested separately. The new solver changes no production difficulty classification and has no player-facing integration.

`Stalled` means no enabled premise progressed from the current state. `VerifiedPrefix` means separate replay accepted the supplied partial sequence. `Contradictory` records an empty required support, incompatible forced digits or a contradictory consequence. `InvalidProof` indicates a bad version, puzzle digest, premise or witness reconstruction. `Canceled` reports observed cancellation. `Inconclusive` includes unsupported numeral domains, timeout, work budget, assignment limit and proof-step limit. A canceled coroutine may also propagate cancellation through its caller. None of the partial or failed outcomes establishes a certificate.

The default proof profile admits positive integer digits `1..n` through `n = 11`, including rectangular lines checked at their actual lengths. The explicit `LegacyZeroOrigin` profile admits `0..n-1` with the same distinct-value count and size limit. Proof numbers use decimal encoding. The public snapshot has no UI numeral-system setting. The zero-origin profile evaluates legacy inputs and changes no production generator selection. Defaults per pass are eight seconds, six million work checkpoints, 40,000 initial positional rows and 4,000 steps. On a complete trace the solver and independent replay each receive a separate budget. The local tuple projections and state-change indices exist only within their request. The pigeonhole proofs can reject structural near-misses even when an exhibited final board would happen to match a fabricated deduction.

Diagnostics describe initial cell candidates, initial positional and unordered cage assignments, candidate reduction, placements excluding givens, steps per rule, placement drought, dependency depth, bounded work and local elapsed time. These quantities are sensitive to traversal, rule grouping and machine load. They support descriptive comparisons. No cognitive-difficulty scale or strategy necessity follows.


## Phase 2.1 premise extensions

The existing version 1 witness fields and puzzle digest remain in use. New serialized premise tags extend the rule vocabulary. A Phase 2 reader may reject an unknown tag.

| Strategy identifier | Premise and independent replay check |
| --- | --- |
| `AllDifferentMatching` | Supply one actual line. The verifier checks whether all line cells can be matched to distinct digits, then checks support for every cell/digit edge with that edge fixed. The supported edges define the new domains. An empty matching is a contradiction. Short lines use injective matching without a requirement to use all digits. |
| `MultiCageConstraintPropagation` | Supply three or four distinct cages with a connected row/column conflict graph. The verifier takes the complete current tuple relation of each cage, joins them on all cross-cage all-different conflicts, and projects supported values back onto every involved cell. The Cartesian bound is 12,000. A scope above that cap has no proved effect. No prefix of an interrupted join is accepted. |
| `LineTotalSupport` | Supply one to three distinct parallel full lines, or all full lines of one orientation, and one intersecting target cage. Sum every cage's projection onto the region. A target tuple must leave a total supported by the other cages. Exact mode uses finite reachable sums. Parity uses reachable residues modulo two. Interval uses the sum of independent minima and maxima. An optional set of one or two digits turns this into a count of those digits. Each full line supplies every allowed digit once. All surviving rows of every intersecting cage contribute to the evidence. |
| `YWing` | Supply a bivalue pivot and two distinct visible bivalue wings with different pivot links and the same non-pivot digit. At least one wing must carry that digit. Exclude it from cells that see both wings. |
| `CageComplementaryPair` | Supply two distinct nonpeer positions of one cage with the same two-digit domain. Every surviving positional tuple must assign opposite choices. Exclude both digits from common peers. |
| `CageAssistedHiddenPair` | Supply a bivalue cell and a disjoint cage intersecting one of its lines. Every viable cage tuple must contribute at least one of the pair in that intersection. At-most-once consumes both digits in the line, allowing exclusion elsewhere. |

The standard proposer tries full matching, wing and cage pair premises, bounded joins and exact value totals after the Phase 2 rules. It tries up to 192 connected triples and 96 quads, and up to 192 exact-total premises per fallback scan. These bounds limit coverage. The replay kernel also verifies explicit parity, interval and occurrence claims. Exact support dominates its arithmetic relaxations when all are evaluated for the same scope and budget.

Forward and Reverse traverse the same rule families with different deterministic index orders. Both start from independent state and use independent replay on completion. The maximum downstream placement statistic counts a distinct later non-given confirmed cell once for each ancestor witness, then takes the maximum over witnesses. Cross-rule dependencies count recorded edges that join a different rule ID. Initial cage-projected candidate density excludes digits absent from every tuple of their own cage. Neither the schedule nor the dependency graph establishes a human difficulty ranking.

For zero-origin legacy inputs, a division target of zero means exactly one operand is zero. A nonzero quotient requires both operands to be nonzero and the quotient to be exact. A zero factor makes the product zero. Repeated operands are allowed only when their positions do not share a row or column. The test-only reference oracle compares the ordered tuples with separate Cartesian enumeration, arbitrary-precision arithmetic, and explicit Latin constraints. It checks every surviving complete solution at each accepted test step. Its bounded search fails the test if it cannot finish. It supplies no candidate to production deduction.

## Conditional Solve Next Step contract

`SolveNextStep.propose` accepts a public puzzle plus an explicit, revisioned player snapshot. Entries are assumptions for this educational request. Pencil marks affect whether an already-proved exclusion is actionable. They supply no mathematical premises. The method replays one proposed witness against a fresh assumption state and returns a justification, the typed premise, premise domains, relevant cages, the submitted assumptions, and one effect on one cell. It can offer a forced placement or one existing pencil-mark exclusion.

The proposer exposes a preview and has no board mutation or solution interface. The Android Solve Next Step dialog shows the reasoning and offers a separate Apply Deduction action. `NextStepSession` consumes the preview once and `Game` calls `isCurrent` under the same lock as the one-cell edit. Freshness includes the public constraint digest, puzzle ID, revision, entries, and pencil marks. A revision increment also catches changes that are undone before authorization. Closing the dialog or leaving the screen drops the pending proposal. Puzzle replacement, restarting, edits, and deletion of the named save from which the active board was loaded advance the revision.

A local contradiction, a search stall, a proof or resource limit, and cancellation have separate outcomes. The search and independent replay each have their own bounded request-local budget. A locally consistent snapshot can still lack global completions. A conditional next step establishes the implication under the supplied entries, and a stall leaves the puzzle's mathematical status open.
