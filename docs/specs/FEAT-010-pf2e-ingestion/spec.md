# FEAT-010 PF2E Ingestion Spec

## Objective

Define how Dr Marut imports PF2E JSON data from the local `pf2e-data` source into a normalized internal model.

## Initial Focus

- Select the first packs to support
- Parse source JSON deterministically
- Preserve raw source and source metadata
- Register sync version information

## Implementation status

- `Pf2eFoundryImporter` reads `packs/pf2e/conditions/*.json` (one JSON per entry), cleans Foundry HTML/`@UUID` markup into `summary_text`, and preserves the raw file in `raw_payload`.
- Runs are executed via `IngestionRunner` under the `ingestion` profile; source version is the submodule commit SHA.
- Next packs (`actions`, then `spells`) reuse the same importer contract.
