# Current State

> Rewritten at every phase boundary — not appended to. Keep it under ~30 lines so it is
> cheap to read at the start of every session. History belongs in `decisions.md` and
> `gotchas.md`; this file only answers "where am I right now?".

**Last updated:** 2026-12-16 (Stage 18: sweep fully green incl. Forge 26.4; pushing v1.3.0, answer 53)
**Branch:** `band/26.1` for code, `main` for memory and `TODO.md`. **One folder**, branches switched in place
(`decisions.md` "One folder, no worktrees"). Stages 10–17 are done. Stage 18 (26.4) is at 18.8, the push.

## Where we are
- **Public since 2026-10-22** (`decisions.md`, `TODO.md` Stage 17). SHAs from before then refer to the private archive.
- **Releases:** `v1.2.0+26.1-26.3` (one four-loader jar, backed up in `~/.ctcl-backups/release-v1.2.0+26.1-26.3/`;
  keep-1 deletes it on the next release) and `v1.0.0+1.21.11`.
- **Stage 18 code is done and swept:** pins `fa18ff4` (Forge 26.4 = `67.0.6` beta, NeoForge 26.4 = `26.4.0.34-beta`,
  newest Forge recommended builds; answers 51–53), docs `f7da802`. The sweep on `fa18ff4` was 145/145 phases, 0 reruns
  (`TODO.md` 18.5). `release.py plan` → `1.3.0`: `ctcl-1.3.0+26.1-26.4-{Fabric,NeoForge,Forge}.jar`.
- **Quilt** stays dropped (answers 47, 52): no Quilt build provides `fabricloader >=0.20.0` (`gotchas.md` 2026-12-16).

## What's next
1. **18.8:** push `band/26.1` + `main` (answer 53: pre-approved on the green sweep), watch CI on `band/26.1`; a green run
   releases v1.3.0. Watch the CI client jobs (Loom 1.19.7 adds `-Drenderpearl.vulkan.allowcpudevice=true` under Xvfb).
   Record the runner minutes and the verify job count (now 6 Fabric + 6 NeoForge + 6 Forge pins) in `BANDS.md`.
2. **26.4.1** is at rc-3 (2026-12-15): add its pins once it's released (no RC pins).
3. **Quilt** returns once a build provides `fabricloader >=0.20.0`. NeoForge 26.4 / Forge 26.4 move to stable when they ship.
4. **The owner:** delete `Wulfic/CTCL-private-archive` by hand, and the LAN checklists in `TESTING.md`.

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
