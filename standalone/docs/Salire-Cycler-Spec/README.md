# Salīre — modular Cycler Generator specification

This package contains 12 independent JSON constraint modules, a Python standard-library compiler, a compiled unified policy including the exact generated polyomino catalogue, an orchestration contract, and a Codex handoff. It does not contain an implemented Kotlin solver, generator or APK.

Run `python3 compile_policy.py` to regenerate `compiled-policy.json`. The digest covers the canonical policy before its digest field is appended. It identifies the specification, not a puzzle or player. `python3 test_policy.py` validates the compiler and shape counts.

Required mathematical and privacy rules are distinguished from proposed algorithms and experimental sampling/resource parameters. The 15-second and node budgets are starting points based on the earlier calibration, not approved production defaults. Difficulty thresholds are intentionally unset. The only persistent generator output is an accepted puzzle, without seed or ledger. See `ORCHESTRATOR.md` and `CODEX-HANDOFF.md`.
