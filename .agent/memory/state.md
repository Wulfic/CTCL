# Current State

> Rewritten at every phase boundary — not appended to. Keep it under ~30 lines so it is
> cheap to read at the start of every session. History belongs in `decisions.md` and
> `gotchas.md`; this file only answers "where am I right now?".

**Last updated:** 2026-12-09 (Stage 18: sweep Part 1 (Fabric) green; Parts 2–3 (NeoForge, Forge) next)
**Branch:** `band/26.1` for code, `main` for memory and `TODO.md`. **One folder**, branches switched in place
(`decisions.md` "One folder, no worktrees"). Stages 10–17 are done. Stage 18 (26.4) is in progress.

## Where we are
- **Public since 2026-10-22** (`decisions.md`, `TODO.md` Stage 17). SHAs from before then refer to the private archive.
- **Releases:** `v1.2.0+26.1-26.3` (one four-loader jar) and `v1.0.0+1.21.11`. Backup: `~/.ctcl-backups/public-migration/`.
- **Stage 18, local commits on `band/26.1`, NOT pushed** (answer 46: one push): 18.1 pins `c91489e`, 18.2 one jar per loader
  `0fc3d3a` (answer 48), 18.3 Quilt dropped `8d88e25` (answer 47), 18.4 client fix `7e30a42` + 26.4 pins/Loom 1.19.7/Gradle
  9.8.2 `8990c99`, docs `f53a507`. `release.py plan` → `1.3.0`: `ctcl-1.3.0+26.1-26.4-Fabric.jar`,
  `ctcl-1.3.0+26.1-26.4-NeoForge.jar` (26.4 on `26.4.0.4-beta`), `ctcl-1.3.0+26.1-26.3-Forge.jar` (Forge has no 26.4 build).
- **18.6 Part 1 green** on `4e2ab43`: base build (all three loaders), staging, Fabric prod on all 6 pins incl. 26.4's first
  prod client. **CI on `band/26.1` is red until the push** (26.3 betas).

## What's next
1. **18.6 Parts 2 and 3** (`TODO.md` 18.6 "Resume"): `bash ~/.ctcl-backups/sweep-18.6/sweep.sh neoforge` (~60 min), read
   it, then `forge` (~50 min). Needs ≥ 12 GB free commit: nothing heavy running (another project's server ate 8.8 GB
   mid-run, `gotchas.md`). Game windows open; run it in the session that reads it.
2. **18.5:** Forge 26.4 once Forge publishes a build. **Quilt** returns once a build provides `fabricloader >=0.20.0`.
3. **18.8:** v1.2.0 is backed up (`~/.ctcl-backups/release-v1.2.0+26.1-26.3/`). Answer 50: the push is pre-approved only
   if 18.6 is fully green. Push `band/26.1` + `main`, watch CI (Loom 1.19.7 adds
   `-Drenderpearl.vulkan.allowcpudevice=true` under Xvfb: watch the CI client jobs).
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
