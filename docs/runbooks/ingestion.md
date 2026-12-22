# Runbook — Ingestão de regras

## Pré-requisitos

- JDK 21 e Maven 3.9+
- PostgreSQL local (`docker compose up -d`)
- Submódulo PF2e inicializado e no commit desejado (`git submodule update --init --depth 1 pf2e-data`)

## Importar condições PF2e

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=local,ingestion
```

O runner (perfil `ingestion`) lê `pf2e-data/packs/pf2e/conditions/*.json`, resolve a
versão via `git -C pf2e-data rev-parse HEAD`, grava um `rule_import_runs`
(`RUNNING` → `SUCCESS`/`FAILED`) e faz upsert em `rule_entries` por
`(game_system, canonical_key)` — reexecutar é seguro e idempotente.
Caminhos alternativos: `DRMARUT_INGESTION_PF2E_ROOT` (raiz do submódulo).

Verificação rápida:

```sql
select game_system, source_version, status, item_count, synced_at
from rule_import_runs order by id desc limit 5;

select count(*) from rule_entries where game_system = 'PF2E';
```
