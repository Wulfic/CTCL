# Current State

> Rewritten at every phase boundary — not appended to. Keep it under ~30 lines so it is
> cheap to read at the start of every session. History belongs in `decisions.md` and
> `gotchas.md`; this file only answers "where am I right now?".

**Last updated:** 2026-12-08 (Stage 18 planned: Minecraft 26.4)
**Branch:** `band/26.1` for code, `main` for memory and `TODO.md`. **One folder**, branches switched in place
(`decisions.md` "One folder, no worktrees"). Stages 10–17 are done. Stage 18 (26.4) is in progress.

## Where we are
- **Public since 2026-10-22** (`decisions.md`, `TODO.md` Stage 17). `Wulfic/CTCL` is a fresh repo, MIT, one commit per
  branch. The old history is `Wulfic/CTCL-private-archive` (private, archived). **SHAs in these notes from before
  2026-10-22 refer to the archive**, not this repo.
- **Releases** (re-published byte for byte, sha256 checked): `v1.2.0+26.1-26.3` (one four-loader jar) and
  `v1.0.0+1.21.11`. Their tags are on the band tips. Backup: `~/.ctcl-backups/public-migration/`.
- **CI** (`ci.yml`): plan (with `check_pins.py`) → build → 14 verify jobs → release, on `band/**` pushes and
  `workflow_dispatch`. **A green band run releases.** Diagnose on a throwaway `ci/*` branch with its own workflow.

## What's next
1. **Stage 18** (`TODO.md`, answers 44–46): 26.4 on `band/26.1`. **26.4 isn't released yet** (rc-2 on 2026-12-07), so
   wait for it. Now: 18.1 pin fixes and Fabric Loader 0.20.1 as local commits, then the 18.2 sweep. **Don't push**:
   it all goes out in one push with 26.4 (answer 46). **CI on `band/26.1` is red until then** (`check_pins.py`: the
   26.3 betas have stable builds now).
   **Blocker B1:** no Quilt build provides `fabricloader >=0.20.0`, which Fabric API 26.4 needs.
2. **Watch:** Forge's early-window timeout (one retry, answer 43) and the Forge 26.1.2 restart hang (1 in 8 runs). On
   either, read `<console>-threads.txt` in the failure artifact.
3. **The owner:** delete `Wulfic/CTCL-private-archive` by hand, and do the LAN checklists in `TESTING.md`.

## Environment
- JAVA_HOME and PATH `java` are Temurin 25. JDK 21 is also installed. Use the Gradle wrapper only.
- `gh` is logged in as Wulfic. The `github` MCP doesn't connect; use `gh`. There's no `jq` in Git Bash, so use `gh ... -q`.
- Python is `python` (3.11), not `python3`. Python edits: always `encoding="utf-8"`.
- Commits use `34788214+Wulfic@users.noreply.github.com` (set in this clone's git config). Never the personal email.
- A long sweep dies with the session that started it (`gotchas.md`). Run it in the session that will read it.

## Do not forget
- `.env`, `.mcp.json`, `.claude/mcp.vscode-reference.json` are local-only and gitignored. Template: `.mcp.example.json`.
- Backups in `~/.ctcl-backups/`: releases, the superflat stash (patch + bundle), `ci/1.21.11-diag`, `band/26.2`.
- `.claude/skills/` and `.github/skills/` are hand-synced copies. Edit both.
