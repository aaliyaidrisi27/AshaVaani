# Database (Room, local only)

## Table `cases`
| Column | Type | Notes |
|---|---|---|
| id | Long PK auto | |
| createdAt | Long | epoch ms |
| language | String | mr / hi / en |
| transcript | String | confirmed text |
| ageYears | Int? | optional |
| trimester | Int? | 1-3, optional |
| signIds | String | comma-separated IDs |
| riskLevel | String | RED / YELLOW / GREEN (retries are not saved) |
| actionKey | String | key into strings |
| synced | Boolean | default false, for future PHC sync |

No patient name or phone number in v1 (privacy by design). A later optional `patientRef` can be a worker-entered code.

## Table `guideline_chunks` (stretch, FTS4)
`id`, `source` (document + page), `topic`, `text`, `lang`. Search by matched sign IDs and keywords.

## Rules data (not in DB)
`data/danger_signs.json` is bundled as an asset and loaded at startup. Edit the JSON, not code, to change rules.

## Migrations
Version 1 at launch. Any schema change bumps version and adds a migration, recorded in DECISIONS.md.
