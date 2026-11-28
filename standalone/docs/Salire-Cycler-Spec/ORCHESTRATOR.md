# Unified Cycler Generator — implementation contract

This is a prospective design, not an implementation of the Kotlin generator. Keep the classic generator intact. Compile the modules into one immutable policy per request. Hard mathematical and privacy invariants override heuristic targets; configuration conflicts fail closed.

## Request-local execution

```text
policy = validate_and_compile(modules)
context = new_request(policy, OS_random_root_or_explicit_test_seed)
try:
    witness = construct_latin_square(context.stream("latin"))
    checkpoint = initialize(witness)
    while context.global_budget_remaining():
        proposal = generate_or_repair(checkpoint, context.ledger, context.streams)
        validate_public_constraints(proposal)
        uniqueness = exact_count(public_puzzle(proposal), limit=2)
        if uniqueness != UNIQUE: record_failure_and_choose_repair(); continue
        proof = derive_using_public_constraints_only(proposal)
        if invalid_proof: abort_certification()
        if incomplete_proof: record_stall_and_choose_repair(); continue
        verify_proof_independently(proof)
        profile = evaluate_completed_traces(proposal, proof)
        if experimental_tier_not_calibrated: return explicit_uncalibrated_test_result
        if outside_tier_or_guardrails: record_failure_and_choose_repair(); continue
        atomically_save(public_puzzle(proposal), selected_difficulty, format_version)
        return accepted_puzzle
    return typed_generation_failure
finally:
    release_request_local_state_and_ledger()
```

The experimental pipeline must not label a puzzle as certified if uniqueness, deduction or classification remains unresolved. Development mode may report partial results without presenting them as certified gameplay outputs. A classic production path remains separate until validated. Exact uniqueness uses only disclosed rules; candidate density is a generation preference unless expressly adopted as a public solving rule.

## Feedback controller

Record stage, exact failure predicate, bounded evidence, canonical state signature and prior related event IDs. Rank repair proposals using request-local observations: e.g. a repeated fragmented residual region suggests a local repartition instead of another identical retry. A successful repair may update its local ranking; never rewrite the policy, widen constraints or alter tier thresholds. Avoid declaring entire shape families invalid from local failures. Use an exact-state comparison after hash matches, and treat budget exhaustion as UNKNOWN rather than a proof of impossibility. Backtrack to an earlier valid checkpoint when local repairs exhaust their budget. Every mutation invalidates affected candidate caches and all downstream certificates. The full final verifier is rerun after the final modification.

## Randomness contract

Production uses a fresh OS-generated 256-bit root for each request. Use a reviewed deterministic PRF/DRBG implementation with explicit domain separation and versioned encoding. Separate streams for Latin square, singleton count, geometry, operators, repair choice and optional random tier. Derive streams from root + policy version + stage + canonical branch path; use a counter within each stream. Never reseed from wall clock, device identifiers, prior games, or failure counts alone. Rejection-sampled integers avoid modulo bias; Fisher–Yates provides unbiased shuffles under uniform draws. Deterministic test roots are explicit and never production defaults. A budget-dependent early exit can make output nondeterministic across hardware; use fixed operation budgets for reproducibility tests and report wall-clock aborts separately.

Measure proposal versus accepted distributions across seeds, per tier and board size. Check position/value marginals, shape families/orientations conditioned on feasibility, operator distribution, repeated canonical fingerprints in the test sample, serial dependence and repair bias. Different seed does not guarantee different puzzle. Uniform random choices do not imply a uniform distribution over valid puzzles; acceptance and repair change the distribution. No claim of perfect randomness or permanent non-repetition without storing history. Do not add a persistent used-puzzle registry.

## Persistence contract

Only the accepted puzzle payload persists as a generator output. Do not persist root seeds, rejected puzzles, temporary solutions, trace graphs, cache state, or discrepancy records. Regular player-controlled save state remains separate. Audit Android logging, crash handling, backup, temporary files and process-death behavior. A diagnostic test export may contain synthetic or explicitly requested developer-run records only; never automatically export gameplay data. Memory cleanup means releasing references and avoiding disk writes; it is not a guarantee of physical RAM erasure.

Show mistakes requires an isolated, compatible correctness mechanism: derive a solution from public constraints on demand if needed and keep it out of strict deduction; audit performance and compatibility before changing existing saves. No hidden gameplay gating.
