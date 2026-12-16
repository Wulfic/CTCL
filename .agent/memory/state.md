# Current State

> Rewritten at every phase boundary — not appended to. Keep it under ~30 lines so it is
> cheap to read at the start of every session. History belongs in `decisions.md` and
> `gotchas.md`; this file only answers "where am I right now?".

**Last updated:** 2026-12-16 (Stage 18 done: `v1.3.0+26.1-26.4` released for Fabric, NeoForge, and Forge)
**Branch:** `band/26.1` for code, `main` for memory and `TODO.md`. **One folder**, branches switched in place
(`decisions.md` "One folder, no worktrees"). Stages 10–18 are done.

## Where we are
- **Public since 2026-10-22** (`decisions.md`, `TODO.md` Stage 17). SHAs from before then refer to the private archive.
- **Releases:** `v1.3.0+26.1-26.4` (run 49894522184; `ctcl-1.3.0+26.1-26.4-{Fabric,NeoForge,Forge}.jar`) and
  `v1.0.0+1.21.11`. Keep-1 removed v1.2.0; backup in `~/.ctcl-backups/release-v1.2.0+26.1-26.3/`.
- **Pins:** NeoForge 26.4 = `26.4.0.34-beta`, Forge 26.4 = `67.0.6` (both beta: no stable yet). `check_pins.py` 0 notices
  on 2026-12-16. **Quilt** is dropped (answers 47, 52) until a build provides `fabricloader >=0.20.0`.
- CI on `band/26.1` is green. `band/1.21.11` still stores `gradlew` as `100644`: **its next push fails with exit 126**
  until it gets `git update-index --chmod=+x gradlew` (`gotchas.md` 2026-12-16; any change there is the owner's call).

## What's next
1. **26.4.1** is at rc-3 (2026-12-15): add its pins once it's released (no RC pins), then sweep and push.
2. **Beta pins to stable:** when NeoForge 26.4 or Forge 26.4 ship a stable/recommended build, `check_pins.py` fails CI.
3. **Quilt** returns once a build provides `fabricloader >=0.20.0` (`TODO.md` Stage 18 "Blocker B1").
4. **The owner:** fix `gradlew` on `band/1.21.11` (above), delete `Wulfic/CTCL-private-archive` by hand, and the LAN
   checklists in `TESTING.md`.

## Environment
- JAVA_HOME and PATH `java` are Temurin 25. JDK 21 is also installed. Use the Gradle wrapper only (9.8.2 on `band/26.1`).
- `./gradlew clean` before switching `-Pminecraft_version`: 26.4 upgrades an old dev world and failed doing so here (`gotchas.md`).
- `gh` is logged in as Wulfic. The `github` MCP doesn't connect; use `gh`. There's no `jq` in Git Bash, so use `gh ... -q`.
- Python is `python` (3.11), not `python3`. Python edits: always `encoding="utf-8"`.
- Commits use `34788214+Wulfic@users.noreply.github.com` (set in this clone's git config). Never the personal email.
- A long sweep dies with the session that started it (`gotchas.md`). Run it in the session that will read it.

## Do not forget
- `.env`, `.mcp.json`, `.claude/mcp.vscode-reference.json` are local-only and gitignored. Template: `.mcp.example.json`.
- Backups in `~/.ctcl-backups/`: releases, the superflat stash (patch + bundle), `ci/1.21.11-diag`, `band/26.2`.
- `.claude/skills/` and `.github/skills/` are hand-synced copies. Edit both.
