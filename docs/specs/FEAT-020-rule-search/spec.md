# FEAT-020 Rule Search Spec

## Objective

Define the first searchable experience over imported PF2E content.

## Initial Focus

- Query normalization
- Exact-name and alias-first search
- Basic ranking and confidence policy
- Honest no-answer and disambiguation behavior

## Implementation status

- Cascade: exact `canonical_key`/`normalized_title`, then normalized `aliases`; results are `ExactMatch` / `Ambiguous` / `NotFound`.
- FTS/prefix ranking deferred until exact+alias proves insufficient on real data.
