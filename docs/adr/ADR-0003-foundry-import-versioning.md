# ADR-0003 Import Versioning (multi-source)

## Status

Accepted

## Context

Upstream datasets (Foundry packs, SRD JSON, MTG Comprehensive Rules, Scryfall bulk data) change over time, and the bot must preserve traceability for imported content.

## Decision

All imports must preserve source metadata such as commit SHA, release or tag when available, sync timestamps, and execution status. `source_version` is recorded per `game_system` as:

| System | `source_name` | `source_version` |
| --- | --- | --- |
| PF2E | `foundryvtt/pf2e` | submodule commit SHA |
| DND5E_2014 / DND5E_2024 | upstream repo (SRD 5.1 / 5.2) | commit SHA or SRD release |
| MTG (Comprehensive Rules) | upstream repo or official `.txt` | commit SHA or file SHA-256 |
| MTG (Oracle/Rulings) | `scryfall-bulk` | bulk `updated_at` timestamp |

Each entry also stores a human-readable `source_citation` (publication + version) and its raw payload (`raw_payload` jsonb) for reprocessing.

## Consequences

- Import processes must be auditable.
- The product can explain which version of the source data backed an answer.
- Reindexing must remain deterministic and traceable.
