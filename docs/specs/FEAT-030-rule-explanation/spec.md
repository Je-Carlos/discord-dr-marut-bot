# FEAT-030 Rule Explanation Spec

## Objective

Define how search results become short, traceable, user-facing explanations.

## Initial Focus

- Short summary formatting
- Source citation
- Exception highlighting
- Avoiding raw PF2E text dumps

## Implementation status

- `RuleExplanationService` returns title, length-capped plain-text body, and source citation.
- Exception highlighting beyond the cleaned summary text is deferred.
