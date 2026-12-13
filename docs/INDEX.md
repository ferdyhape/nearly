# Documentation Index — Nearly

Single entry point to all project documentation (see [AGENTS.md](../AGENTS.md) for agent instructions).

## Structure

```
docs/
├── spec/          source of truth for domain & business rules
├── prd/           requirements per module
├── architecture/  technical decisions
└── development/   working process: roadmap, checklist, git workflow, logs
```

**Reading flow:** Spec (what & why) → PRD (module detail) → Architecture (how it is built) → Development (how it is worked).

## Core documents

- [spec/specification.md](spec/specification.md)
- [prd/README.md](prd/README.md), [prd/00-overview.md](prd/00-overview.md), [prd/99-open-questions-and-assumptions.md](prd/99-open-questions-and-assumptions.md)
- [architecture/README.md](architecture/README.md), [00-tech-stack-adr.md](architecture/00-tech-stack-adr.md), [01-architecture-overview.md](architecture/01-architecture-overview.md)
- [development/roadmap.md](development/roadmap.md), [plans/](plans/) (one standalone file per plan, each with its own checklist: [release-1.2.md](plans/release-1.2.md)), [checklist.md](development/checklist.md), [git-workflow.md](development/git-workflow.md), [codebase-map.md](development/codebase-map.md), [local-testing.md](development/local-testing.md), [work-log.md](development/work-log.md), [autonomous-decisions.md](development/autonomous-decisions.md), [manual-test-plan.md](development/manual-test-plan.md), [revision-log.md](development/revision-log.md)

## Optional documents (added only when the user chose them)

<!-- scaffold:optional-docs  (marker used by scaffold.sh; keep it, do not translate it. Links for chosen packs are added right below.) -->
- [development/server-access.md](development/server-access.md) — server access (gitignored)
- [architecture/04-design-system.md](architecture/04-design-system.md) — design system
- [architecture/03-flow-diagrams.md](architecture/03-flow-diagrams.md) — flow diagrams
- [architecture/02-data-model.md](architecture/02-data-model.md) — data model

## Keeping Documentation in Sync

1. **One source of truth per kind of information.** Never duplicate the same information in two places.
2. **Requirement changes are two-way:** update the PRD, the spec Decision History, and any affected architecture document in the same change, and log it in the revision log.
3. **Never assume when ambiguous:** ask first with a concrete example.
