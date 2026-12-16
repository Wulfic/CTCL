# Decisions

> **Append-only.** Newest entries at the bottom. Never edit or delete a past decision —
> if it gets reversed, append a new entry that says so and links back to it.
>
> Record a decision when a real alternative existed. "Used the standard library function"
> is not a decision. "Chose Postgres over SQLite because we need concurrent writers" is.
>
> Write the **reasoning**, not the diff. Git already stores what changed; it cannot store
> why, or what you rejected.

## Entry template

```markdown
## YYYY-MM-DD — Short title
**Context:** what forced the decision
**Choice:** what we did
**Why:** the actual reason
**Rejected:** what we didn't do, and why not
**Affects:** src/path/to/file.ts
```

---

## 2026-08-12 — Agent memory is repo-local files, not an MCP server
**Context:** Instructions mandated persisting decisions to the `mem0` MCP server, but
`mem0` was never present in the active `.mcp.json`, so nothing was actually being recorded.
**Choice:** Memory lives in `.agent/memory/` as committed Markdown: `decisions.md`,
`gotchas.md`, `state.md`.
**Why:** Works identically in Copilot and Claude Code with no network call, survives a
dead server, and shows up in code review where it can be corrected. A memory write that
silently no-ops is worse than none, because it feels like it worked.
**Rejected:** `mem0` MCP — cross-project recall wasn't worth an invisible failure mode on
the one guarantee that matters most. Also rejected keeping both as a mirror: two sources
of truth means neither is trusted.
**Affects:** `AGENTS.md`, `.agent/memory/`, `.github/skills/recall-session`, `.github/skills/save-memory`

## 2026-08-12 — Dropped the `think` MCP server
**Context:** Every skill routed reasoning through `mcp_wulfnet-think_think_invoke_tool`
before acting.
**Choice:** Removed the server and all call sites. Reasoning happens natively; the
`think-plan` skill was replaced by `plan-work`, which produces a written plan in `TODO.md`.
**Why:** Opus 5 reasons natively. The round-trip added latency and a failure mode without
improving output. A plan written to a file is also a checkable artifact — an MCP call is
not, which matters under Copilot where step-skipping can't be enforced.
**Rejected:** Keeping it for the `criticize` operation — self-review against an explicit
checklist in `code-review` covers the same ground without the dependency.
**Affects:** `AGENTS.md`, `.mcp.json`, all skills that previously called `think`

## 2026-08-12 — MCP surface cut to `github` + `context7` only
**Context:** Nine MCP servers were configured. `filesystem` and `git` had zero references
in any skill — dead config. The rest duplicated capability that is now native to both
Copilot and Claude Code.
**Choice:** Dropped `filesystem`, `git`, `gitnexus`, `playwright`, and `context-mode`.
Kept `github` (with a `gh` CLI fallback) and `context7`.
**Why:** The bar is now "does this do something native tools cannot?" Only two clear it.
`context7` serves live docs that training data can't; `github` returns structured JSON for
issues/PRs/CI. Everything else was a network round-trip and a failure mode in exchange for
what grep, the terminal, and native web fetch already do.
**Rejected:** Keeping `gitnexus` for cross-repo symbol lookup — real capability, but it
doesn't pay for itself on single-repo work, which is the norm here. Keeping `playwright`
for E2E — see the separate entry below; that turned out to be a category error on our part.
**Affects:** `.mcp.json`, `.claude/mcp.vscode-reference.json`, `AGENTS.md`,
`.github/copilot-instructions.md`, `code-explore`, `research-docs`

## 2026-08-12 — E2E runs through the project's own runner, not an MCP browser
**Context:** Dropping the `playwright` MCP server looked like it would remove E2E testing
capability, since `test-iterate` routed E2E through the old `web-task` skill.
**Choice:** E2E tests are committed spec files executed from the terminal
(`npx playwright test`, `npx cypress run`). The `web-task` skill was deleted.
**Why:** The playwright *MCP server* and Playwright *the test library* are different
things, and conflating them was the original mistake. Ad-hoc agent browser-driving isn't
a test — it can't run in CI and it isn't repeatable. Committed specs are strictly better,
and they need a terminal, not an MCP.
**Rejected:** Keeping the MCP for exploratory UI checks — real but rare, and native web
fetch plus the runner's own `--headed` mode and trace viewer cover the debugging case.
**Affects:** `test-iterate`, `AGENTS.md`, deleted `web-task`

## 2026-08-12 — Merged `git-ops` and `github-workflow` into `git-github`
**Context:** Two skills split one linear workflow: branch → commit → push → PR → CI.
**Choice:** Single `git-github` skill covering local git and GitHub remote operations.
**Why:** The split forced loading two skills for one continuous task and duplicated the
pre-commit checklist across both. The seam was in the docs, not in the work.
**Rejected:** Keeping them separate as "local vs remote concerns" — a clean distinction on
paper that nothing in the actual workflow respects.
**Affects:** `.claude/skills/git-github/`, `.github/skills/git-github/`, `AGENTS.md`,
`.github/copilot-instructions.md`

## 2026-08-12 — Destructive-action doctrine: prose first, permission rules as backup
**Context:** The template had no unified stance on irreversible operations — only scattered
rules in `git-github` (force-push, `.env`). Nothing covered filesystem deletion, database
drops, container/volume pruning, or the guards that code *we write* should carry. Needed a
gate that survives Copilot (no permission layer, no hooks) and a truncated context.
**Choice:** Two layers. (1) Doctrine — a `Destructive Actions` section in `AGENTS.md` as
rule zero, the `guard-destructive` skill holding the full procedure, and per-skill guards
in `code-review`, `git-github`, `build-run`, `plan-work`, `test-iterate`. (2) Mechanical —
`permissions.deny` (unrecoverable) and `permissions.ask` (destructive-shaped) in a new
`.claude/settings.json`. The doctrine is primary; the rules are a seatbelt.
**Why:** Permission rules match on **command prefix**, so `cd sub && rm -rf ../..` walks
straight past them, `PowerShell` coverage is unverified, and Copilot has no permission
layer at all. Anything that only exists as config would therefore cover roughly half the
actual usage. Conversely, prose alone loses to a truncated context. Each layer covers the
other's blind spot, and stating the rules' limits in writing is what stops them being
trusted past their range.
**Rejected:** A `PreToolUse` command-hook script — it would need to be cross-platform and
correct, and a hook that silently no-ops is worse than none (same reasoning that dropped
`mem0`). A `type: "prompt"` hook classifying every shell command semantically *would* catch
the compound-command cases, but costs a model call on every `ls`; documented in
`guard-destructive` as an opt-in escalation instead of a default. Also rejected
`disableBypassPermissionsMode` — locking the owner out of their own tool without asking.
**Affects:** `AGENTS.md`, `.github/copilot-instructions.md`, `.claude/settings.json`,
`.claude/skills/guard-destructive/`, `.github/skills/guard-destructive/`, `code-review`,
`git-github`, `build-run`, `plan-work`, `test-iterate`, `TODO.md`

## 2026-09-23 — CTCL scope: private, uncapped, SP + LAN, removal-safe
**Context:** The plan left three questions open: id and license, a server cap, and target
environments. The owner answered them before Stage 1.
**Choice:**
- Mod id `ctcl`, package `net.wulfnet.ctcl`, license `ARR`. The repo stays private. (Superseded 2026-10-22: public, MIT.)
- No cap on the number of tables or on chunk count, with no config.
- The target is singleplayer plus Open to LAN. Removing the mod must never break a save.
**Why:** It's a personal mod for the owner's own worlds, played with trusted LAN guests.
Caps and permission checks would only get in the owner's way, and there is no untrusted
player to defend against. "Removal can't break a save" is the owner's hard requirement.
It rules out any registry content (blocks, items, block entities) and any persisted state
of a mod-owned type inside vanilla files.
**Rejected:**
- A server config with per-player or per-dimension caps: nobody needs it.
- Dedicated-server support as a tested target: it's not a use case, though nothing in the
  design prevents it.
**Affects:** `TODO.md` (Constraints, Stage 4, Stage 6), `fabric.mod.json`

## 2026-09-23 — No click rate limit on the cycle packet
**Context:** Plan step 4.4 proposed a per-player rate limit, because one click re-tickets up
to 81 chunks.
**Choice:** Dropped it.
**Why:** The owner ruled out limits of any kind. Adding and removing a ticket is cheap, and
chunk loading is asynchronous, so the real cost is the chunks the player *asked* to load,
which is the whole point of the mod. A rate limit would only make fast clicking feel broken.
**Rejected:** Coalescing clicks into one ticket update per tick. It's a possible
optimisation if 6.2 load testing shows a spike, not a v1 feature.
**Affects:** `TODO.md` Stage 4

## 2026-09-23 — One git branch per Minecraft version band, fixes cherry-picked forward
**Context:** The mod targets 1.21.11 (obfuscated, Java 21, remapping Loom) and 26.x
(unobfuscated, Java 25, non-remap Loom). The build scripts differ between them, and so may
some APIs.
**Choice:** `band/<mc>` branches. A fix lands in the oldest affected band and is
`git cherry-pick -x`'d forward. Tooling lands on `main` and is merged main → band only.
A new band is created only when widening the version range of the newest band fails.
The rules are in `BANDS.md`.
**Why:** The owner chose it. Each branch builds with plain Loom and no preprocessor, and
cherry-picking keeps version-specific build files from leaking between bands.
**Rejected:**
- Stonecutter or Architectury: more tooling than a small mod needs, and the owner declined it.
- Merging band → band: it drags `build.gradle` and `gradle.properties` across versions.
**Affects:** `BANDS.md`, all `band/*` branches

## 2026-09-23 — Loader state in a per-dimension SavedData, not a block entity
**Context:** Each crafting table needs a stored size, but the vanilla crafting table has
no block entity.
**Choice:** A `SavedData` (`ctcl_loaders`) per dimension maps `BlockPos → size`, storing
only non-zero sizes. A validation pass drops entries whose block is no longer a crafting table.
**Why:** A block entity means replacing or mixing a BE into `CraftingTableBlock`, which
writes mod data into chunk NBT and breaks, or at least spams errors, when the mod is
removed. A SavedData file in `data/` is ignored by vanilla, and it survives a remove and
reinstall.
**Rejected:**
- A block entity: it breaks removal safety.
- Block state properties: they add registry-visible state, and modifying a vanilla block
  breaks vanilla LAN clients.
**Affects:** `LoaderData`, Stage 3

## 2026-09-23 — Mod-owned non-persistent chunk ticket, not setChunkForced
**Context:** We need the chunks to stay loaded while the table is set, and to stop loading
when the mod is removed.
**Choice:** A mod-owned, non-persistent ticket type, re-applied from `LoaderData` on
level load.
**Why:** `setChunkForced` shares state with `/forceload`, so turning a table off would
unforce chunks someone force-loaded by hand, and the reverse. Forced chunks are also saved
in vanilla data, so they would keep loading after the mod was removed. A non-persistent
ticket is never saved, so removing the mod leaves nothing behind.
**Rejected:**
- `setChunkForced` / `/forceload` state: it collides with `/forceload` and persists after removal.
- A persistent custom ticket: it's written to `chunks.dat` under a type that no longer
  exists once the mod is gone.
**Affects:** `LoaderTickets`, Stage 3

## 2026-09-23 — Mojang official mappings on the 1.21.11 band
**Context:** 1.21.11 is the last obfuscated release. 26.x ships with Mojang names, and
Fabric no longer publishes Yarn for it.
**Choice:** Use `officialMojangMappings()` on `band/1.21.11`.
**Why:** Every symbol then has the same name in both bands, so the 26.1 port is mostly a
build-script change instead of a rename of every symbol. Cherry-picking fixes forward
also stays clean.
**Rejected:** Yarn on 1.21.11. It's more common in older Fabric examples, but every
cherry-pick to 26.x would need a hand-rename.
**Affects:** `band/1.21.11` `build.gradle`

## 2026-09-23 — Stable releases only, for every build dependency
**Context:** FabricMC's example mod for 1.21.11 pins `loom_version=1.17-SNAPSHOT`.
**Choice:** The owner ruled that every version is a stable release, in every band. That
covers Loom, Gradle, Fabric Loader (`"stable": true` in meta.fabricmc.net), Fabric API,
and any library. No `-SNAPSHOT`, `-alpha`, `-beta`, or `-rc`.
**Why:** The owner said "always use stable releases". A snapshot also resolves to
different bytes over time, so a band branch wouldn't build the same way twice.
**Rejected:** Copying the example mod's `1.17-SNAPSHOT`. We use `1.17.21`, the newest
stable release in that line.
**Affects:** every band's `gradle.properties`, `gradle-wrapper.properties`, `BANDS.md` porting checklist

## 2026-09-23 — Tests: JUnit 5 + Mockito for logic, Fabric gametests for integration
**Context:** The owner asked for Mockito. The plan had plain JUnit for pure logic and
gametests for everything that touches Minecraft.
**Choice:** Three layers:
1. **JUnit 5 + Mockito, the bulk of the suite.** Server logic sits behind small seams we
   own: `TicketSink` (add or remove a ticket), `LoaderStore` (read or write sizes), and a
   `MenuResolver` that returns a crafting-table position or empty for an open container.
   The cycle handler, validation pass, removal, and overlap logic are tested against
   mocks, with `verify(...)` / `verifyNoInteractions(...)` asserting that bad input
   touches nothing.
2. **`fabric-loader-junit`** for tests that need real Minecraft classes but no world,
   such as the SavedData codec round-trip and the decode-failure guard, run after
   `Bootstrap.bootStrap()`.
3. **Fabric gametests**, only for what a mock can't prove: that a ticket actually makes
   the N×N chunks entity-ticking, that breaking or pushing a table releases them, and
   that chunks come back after reload.
**Why:** Mockito makes the guard tests cheap and exact ("a wrong container id → the
`TicketSink` is never called"), and they run in milliseconds. Mocks of vanilla
internals, though, only prove the code calls what we *think* loads a chunk. The 1.21.5
ticket rework is exactly where that belief can be wrong, so the real-world layer stays,
kept narrow.
**Rejected:**
- Mocking `ServerLevel` or `ChunkMap` directly: deep vanilla objects need a bootstrapped
  registry, and the mocks encode our assumptions about vanilla, not vanilla's behaviour.
  We mock our own seams instead.
- Dropping gametests: that would leave no test proving the mod's whole purpose.
**Versions (stable):** JUnit BOM 5.14.4, Mockito 5.24.0, fabric-loader-junit 0.19.5. We
stay on JUnit **5**, not 6.x, because fabric-loader-junit 0.19.5 is built against the
JUnit 5 platform (`junit-bom` 5.10.0 in its POM).
Mockito's inline mock maker is attached with `-javaagent` in the `test` task, not
self-attached, because JDK 21+ warns about dynamic agent loading.
**Affects:** `build.gradle`, `src/test/`, Stages 2–5

## 2026-09-23 — TODO.md and .agent/memory/ commit separately on the band being worked
**Context:** Band rule 4 says docs land on `main` and flow main → band. But progress
tracking and gotchas are written *while* working on a band branch, and a truncated
session has to recover from the branch it's on.
**Choice:** On a band branch, `TODO.md` and `.agent/memory/` changes go in their own
`docs(memory): …` commits and never mix with code. At a stage boundary, cherry-pick those
commits onto `main` (`git cherry-pick -x`).
**Why:** The branch you're on always holds the current plan and memory. `main` stays the
source of truth. Memory-only commits cherry-pick cleanly because they never touch build files.
**Rejected:**
- Switching to `main` for every memory write: it would interrupt band work constantly and
  invite committing in the wrong tree.
- Merging band → main: forbidden by band rule 3.
**Affects:** `BANDS.md` rule 4, every band branch

## 2026-09-23 — 26.1: loader sizes reset when a 1.21.11 world is upgraded
**Context:** 26.1 moves per-dimension saved data to `<world>/dimensions/<ns>/<dim>/data/`
and upgrades old world folders with a "file fixer" that only knows vanilla files.
`SavedDataType` now takes an `Identifier`, not a bare string.
**Choice:** On `band/26.1` the data id is `ctcl:loaders`, stored at
`dimensions/<ns>/<dim>/data/ctcl/loaders.dat`. There's no import of the 1.21.11
`ctcl_loaders.dat`: after a Minecraft upgrade every table reads 0 until someone clicks it
again. The old file is never read, moved, or deleted. The README says so.
**Why:** The owner chose it (2026-09-23). A migration would mean reading a file whose
post-upgrade location depends on vanilla's file fixer, plus a guard and a cross-version
test, all to save a few clicks.
**Rejected:**
- A one-time import of the legacy file. It's the extra code path above, and it's reversible later if asked for.
- Keeping the `minecraft:ctcl_loaders` id so the filename matches: it squats on the vanilla
  namespace and still wouldn't match, because the parent folder moved.
**Affects:** `band/26.1` `server/LoaderData.java`, `tools/uninstall_check.py`, `README.md`

## 2026-09-23 — 26.1 pins Loom 1.17.21, not 1.18.x
**Context:** Loom 1.18.2 is the newest stable release. Fabric's example mod for 26.1 – 26.1.2 uses `1.17-SNAPSHOT`.
**Choice:** Pin `1.17.21`, the same Loom as `band/1.21.11`, and change only the plugin id
to the non-remapping `net.fabricmc.fabric-loom`.
**Why:** One variable at a time. The port already changes the platform (unobfuscated MC,
Java 25, renamed Fabric API). A new Loom line on top would make every build failure ambiguous.
**Rejected:** Loom 1.18.2 now. It's a candidate for its own later bump, tested on its own.
**Affects:** `band/26.1` `gradle.properties`

## 2026-09-23 — No CI; branches pushed to the private origin
**Context:** `gh auth` started working (Wulfic, keyring), which unblocked TODO 6.5.
**Choice:** The owner declined CI. `main` and `band/1.21.11` were pushed (fast-forward and a new branch, no force) to the private `Wulfic/CTCL`.
**Why:** The owner chose it. Actions minutes cost money on a private repo, and the local
suite (`build`, `runClientGameTest`, `uninstall_check.py`) is the gate.
**Rejected:** A build-only workflow, and build plus an xvfb client gametest.
**Affects:** TODO 6.5, `.github/workflows/` (none)

## 2026-09-24 — 26.2 and 26.3 get their own bands, even with test-only divergence
**Context:** The 26.2 widening test (band rule 1) compiled `main` and `client` unchanged, but
`CtclClientGameTest` broke: `Minecraft#screen` → `Gui#screen`, plus a Fabric gametest rename.
26.3 also breaks it, since GLFW was replaced by SDL.
**Choice:** The owner chose (2026-09-24) `band/26.2` from `band/26.1` and `band/26.3` from `band/26.2`.
Each declares `~26.x` and is built and fully tested against that version. Divergence in any
compiled source set, tests included, counts as "the code has to diverge".
**Why:** A single jar with a widened range would need proof that the 26.1-built jar runs
unmodified on 26.2/26.3. The recompile-based check doesn't give that proof, and the
26.1-built gametest jar can't run there at all.
**Rejected:**
- One branch with per-version jars: the test would need reflection to pick `client.screen` or `client.gui.screen`.
- A single jar across 26.1–26.3: it needs a new binary-compat harness, for an unproven gain.
**Affects:** `BANDS.md`, `band/26.2`, `band/26.3`

## 2026-09-24 — Cut a band only for a major code change (supersedes "band per version" above)
**Context:** The owner clarified band rule 1: "we only need to cut bands if there is a major
code change. If we can get one band to work for multiple versions with relative ease, we
should be doing that." That replaces the answer recorded in the entry above.
**Choice:** `band/26.1` covers 26.1 – 26.3. `main` and `client` compile unchanged on all
three. The client gametest's version-specific calls are replaced with calls that exist in
all three: a `ScreenEvents` tracker instead of `client.screen`, `InputConstants` instead of
GLFW, and no chunk-render wait. The band ships **one jar per Minecraft version from the same
source**: `fabric.mod.json` declares `~${minecraft_version}`, and `gradle.properties` maps each
version to its Fabric API pin (`fabric_api.<mc>`), so `-Pminecraft_version=<mc>` is enough.
Each jar is built and fully tested against exactly the version it declares.
**Why:** One source tree means one place to fix bugs, with no cherry-picking between bands.
Per-version jars keep the rule that a jar is tested on what it declares.
**Rejected:**
- `band/26.2` and `band/26.3`: the only divergence was a handful of test lines, which is not a
  major code change. `band/26.2` (`9896337`) was never pushed.
- One jar with a wide range (e.g. 26.1 – 26.3): it needs proof that the 26.1-built jar runs
  unmodified on 26.2/26.3. The recompile-based suite can't show that.
- Version-specific source directories or reflection in the test: both unnecessary, because
  version-neutral calls exist.
**Rule of thumb:** divergence you can remove with a version-neutral call is not a reason for a
band. A new band is for when the mod's own code (mixins, core logic, API use) has to differ.
**Affects:** `BANDS.md` rule 1, `band/26.1` `build.gradle`, `gradle.properties`, `fabric.mod.json`, `CtclClientGameTest.java`

## 2026-09-24 — CI with automatic releases (reverses "No CI" of 2026-09-23)
**Context:** The owner asked for CI that bumps the version and cleans up old tags after a successful build.
**Choice:** GitHub Actions (`.github/workflows/ci.yml`, on `main`, merged into the bands). A green push to
`band/**` releases when the commits since the band's last tag call for it:
- `feat` → minor; `fix`/`perf` → patch; `!` or `BREAKING CHANGE` → major. Other types don't release.
- A change in the jar's range label forces at least a patch release.
- The first release is `mod_version` (1.0.0).

The version comes **from tags** (`tools/release.py plan` → `-Pmod_version`). CI never commits a bump.
After a release, `tools/release.py cleanup --force` keeps only that band's newest tag and release (owner: keep 1).
The owner chose to release right away, before the LAN checks (6.1 and 7.8b).
**Why:** It's what the owner asked for. Tag-derived versions mean no bot commits on band branches, no push
permission for the bot to write code, and no bump commits racing a developer's push.
**Rejected:**
- A bump commit to `gradle.properties`: bot writes to a band, a loop risk, and noise in the history.
- A patch on every push: docs-only pushes would release.
- Manual dispatch only: the owner wanted it automatic.
- Keeping 3 per band, or superseded patches only: the owner chose to keep 1.
**Cost:** A Free private repo gets 2000 Actions min/month. A 26.x push runs about 5 jobs. Docs-only paths are ignored.
**Affects:** `.github/workflows/ci.yml`, `tools/release.py`, `BANDS.md` rule 5

## 2026-09-24 — One range jar per band, proven by a production harness (reverses per-version jars)
**Context:** The owner: "multiversion jars should be labeled with the mc jar range i.e 26.1-26.3 covering
everything inbetween." Stage 8 rejected a single range jar, because recompiling per version can't show that
the 26.1-built jar runs on 26.2 or 26.3.
**Choice:** Built on the band's base (lowest pin), the jar is `ctcl-<v>+26.1-26.3.jar` and declares
`"minecraft": ["~26.1", "~26.2", "~26.3"]`. The missing proof is now a harness:
- `prodServerGameTest` and `prodClientGameTest` (Loom `ServerProductionRunTask` / `ClientProductionRunTask`)
  run the **prebuilt** ctcl and gametest jars in a production Fabric install of each pinned version.
- CI runs them on every pin, next to the existing recompile suite.
**Why:** The owner's call. The harness turns "compiles on 26.3" into "the shipped bytes run on 26.3", which was
the objection in Stage 8.
**Rejected:**
- `">=26.1 <26.4"`: it admits `26.4-snapshot-N`, which sorts below 26.4. An OR of `~` ranges excludes it.
- Keeping per-version jars and only renaming: the owner asked for one jar that covers the range.
**Affects:** `band/26.1` `build.gradle`, `fabric.mod.json`, `TESTING.md`, `README.md`

## 2026-09-24 — Byte-identity is the primary proof of a range jar; production gametests back it up
**Context:** The range jar (above) needs proof that the 26.1-built bytes work on 26.2 and 26.3.
**Choice:** `checkReleaseJarBytes` requires the release jar's classes and resources, apart from
`fabric.mod.json` and the manifest, to be byte-identical to each pinned version's compile. The full suite
also runs on each version. Identical bytes plus a green suite means the shipped jar is tested there.
The production gametests (`prodServerGameTest` and `prodClientGameTest`, with the prebuilt jars in a real
Fabric install) add a runtime check that covers what bytes can't: Loader accepting the `depends` range,
mixins applying, and the production classpath.
**Why:** The production client test alone missed nothing this time, but it only covers what its scenario
exercises. Byte-identity covers every class. It found that compile-time constants differ between versions
(`MOUSE_BUTTON_LEFT`), a trap no amount of recompiling shows.
**Rejected:** Production gametests only (partial coverage); recompile only (Stage 8's gap).
**If it fails:** a version whose compile differs isn't covered by the release jar. Either remove the
version-specific construct (usually an inlined constant) or cut a band (`BANDS.md` rule 1).
**Affects:** `band/26.1` `build.gradle`, `.github/workflows/ci.yml`

## 2026-09-29 — Quilt, NeoForge, and Forge on 26.x; 1.21.11 stays Fabric-only (reverses v1 "Not doing")
**Context:** v1 shipped Fabric-only on both bands. The owner wants the other loaders, with as few bands as possible.
**Choice:** Add Forge, NeoForge, and Quilt to the 26.x releases only. `band/1.21.11` stays Fabric and doesn't change.
All loaders share `band/26.1`: a loader never justifies a band. `BANDS.md` rule 1 still decides when one is cut.
The proposed layout is a multi-project Gradle build (`common` + one subproject per loader, each on its native plugin).
Quilt is covered by the Fabric build. Both are confirmed or changed in `TODO.md` Stage 10.
Owner rules (2026-09-29):
- The order is Quilt → NeoForge → Forge.
- **Stable loader versions only.** A loader with no stable build for a version skips that version.
- One jar may serve several loaders and versions if each is fully supported.
- The jar name lists the range plus each loader, e.g. `ctcl-1.0.0+26.1-26.3-Fabric-Quilt-Forge-NeoForge.jar`.
**Why:** The owner's call. One band per loader would multiply the cherry-pick-forward work by four.
**Rejected:**
- A band per loader: it contradicts "keep bands to a minimum."
- Architectury: declined in v1, and it adds a runtime API dependency. It stays rejected unless Stage 10 research changes that.
**Affects:** `TODO.md`, `band/26.1` layout, `ci.yml`, `tools/release.py`, `BANDS.md`

## 2026-09-29 — Multi-loader shape after Stage 10 research: two jars today, one build
**Context:** Stage 10 checked each loader's stable 26.x builds and spiked a jar that carries all four loaders' metadata.
The facts are in `gotchas.md` 2026-09-29.
**Choice:**
- **Layout:** a multi-project Gradle build on `band/26.1`: `common` plus `fabric`, `neoforge`, and `forge`, each using its
  native plugin (Loom, ModDevGradle 2.0.147, ForgeGradle 7). This is confirmed as proposed.
- **Quilt:** covered by the Fabric build. It gets no `quilt.mod.json`, no code, and no extra jar. The `fabricloader`
  floor drops to `>=0.19.3`, because stable Quilt 0.30.1 provides 0.19.3 (the owner's call). Fabric CI keeps building
  on 0.19.5.
- **What counts as stable:**
  - NeoForge: no `-beta` suffix.
  - Forge: a `-recommended` promotion exists for that Minecraft version (the owner's call).
  - Quilt: no `-beta` suffix.
- **Combined jar:** feasible. The spike loaded one jar on all four loaders, cleanly. The owner's grouping rule still
  splits by range, so today there are **two jars per release**:
  - `ctcl-<v>+26.1-26.3-Fabric-Quilt.jar`
  - `ctcl-<v>+26.1.2-26.2-Forge-NeoForge.jar` (Forge and NeoForge share it; their ranges match)

  When the ranges line up, for example once NeoForge and Forge have stable 26.3 and Fabric's floor moves, the build
  merges them into one jar with no code change. Grouping is computed from the pins, never hard-coded.
- **Mixin configs:** `compatibilityLevel` `JAVA_21` and `minVersion` `0.8` on every loader, because Forge's upstream
  Mixin 0.8.7 rejects `JAVA_25`. The jar gets a `pack.mcmeta`.
- **CI:** no trim. Quilt runs fold into the existing Fabric verify job per pin. Forge and NeoForge each get
  build + 2 verify jobs. Estimated cost: ~33 → ~80 billed min per `band/26.1` push, ~24 pushes/month in the 2000 min Free
  budget. Measured on run 36468438495: build 4.5 min, verify 5.3–6.6 min per pin.
**Why:**
- Separate jars per range follow the owner's rule, and they avoid a jar whose name claims a range that one of its
  loaders doesn't cover.
- One build that emits any grouping keeps the "add a pin, push" workflow for new versions.
- `JAVA_21` costs nothing: the level only gates Mixin features, and nothing here needs newer ones.
**Rejected:**
- A single four-loader jar named for the widest range: it would declare 26.1/26.1.1/26.3 for loaders that skip them.
- `quilt.mod.json`: not needed, since the Fabric jar passes on Quilt.
- Waiting for Quilt 0.30.2 to keep the 0.19.5 floor: it's beta, and nothing needs 0.19.5.
- Forge `-latest` builds as "stable": they're unpromoted.
- Trimming the Forge/NeoForge verify matrix: it has only two pins, so there's nothing to trim.
**Affects:** `fabric.mod.json`, `ctcl*.mixins.json`, `gradle.properties`, `build.gradle`/`settings.gradle`, `ci.yml`, `tools/release.py`

## 2026-09-29 — Repo stays private; no history scrub; CI on push only
**Context:** The owner asked about making the repo public, which would mean scrubbing `.env`, the MCP tokens, the
author email, and the history. Closed PRs #1–3 pin the old commits through `refs/pull/*`, so a force-push can't
remove them. Going public cleanly would take a fresh repo plus a credential rotation.
**Choice:** The repo stays private, with no scrub and no history rewrite (the owner's call). CI triggers are `push` to
`band/**` plus `workflow_dispatch`. The `pull_request` trigger is dropped, and there has never been a `schedule`.
**Why:** Going public isn't worth the rewrite and rotation cost right now. PR runs only doubled the minutes.
**Rejected:** Rename to an archive + fresh public repo; delete + recreate; force-push in place (it leaves the secrets reachable).
**Affects:** `.github/workflows/ci.yml`, `BANDS.md`

## 2026-09-29 — Stage 11 layout: common/ compiled by each loader, seams passed in by the entrypoint
**Context:** Splitting `band/26.1` for NeoForge and Forge (Stages 13–14) without changing Fabric behaviour.
**Choice:**
- `common/` is its own Loom project that depends on `minecraft` plus `compileOnly sponge-mixin`, so a loader import
  there fails to compile. That's the guard, and it was proven with a probe file.
- `fabric/` adds `common/src/{main,client,gametest}` as extra `srcDir`s and compiles them itself. The Fabric jar is one
  compile, so `checkReleaseJarBytes` still compares like with like.
- Seams are explicit and passed in by each loader's entrypoint:
  - `CtclNetworking.init(PayloadSender)`;
  - the public `CtclServer.on*` handlers;
  - `LoaderButtons.attach`/`refresh`;
  - `CtclTickets.ID`/`LOADER`, which each loader registers.
- The Fabric entrypoints moved to `net.wulfnet.ctcl.fabric.*`. The gametest bodies are static `*Cases` methods in
  `common`, and Fabric keeps same-named `@GameTest` delegates.
**Why:**
- A `srcDir` is the least Loom machinery. MultiLoader's `compileOnly project(':common')` + task-level source
  injection needs cross-project configurations and gains nothing here.
- No ServiceLoader: the combined jar (decided earlier today) would list every loader's implementation in
  `META-INF/services`, and loading one on the wrong loader crashes.
- The ticket type isn't registered in `common`, because NeoForge freezes vanilla registries before mod init.
**Rejected:**
- MultiLoader's source-injection configurations.
- A ServiceLoader `Services.PLATFORM`.
- Keeping the entrypoints in the root package, which would clash with the other loaders' entrypoints in one jar.
**Affects:** `build.gradle`, `common/`, `fabric/`, `settings.gradle`, `gradle.properties` (`sponge_mixin_version`)

## 2026-09-29 — Stage 12: how Quilt is proven and named
**Context:** Quilt runs the Fabric jar. The owner's bar is the whole suite on Quilt, not "it launches".
**Choice:**
- **Server:** the real `quilt-installer` 0.15.1 `install server --download-server` into
  `run/prodServerGameTest/quilt-<mc>`, run with `java -jar quilt-server-launch.jar`.
- **Client:** Loom's `ClientProductionRunTask`, with Fabric Loader and its 7 libraries swapped for Quilt Loader and the
  libraries in its `quilt-loader-<v>.json`, and main `org.quiltmc...KnotClient`. The swap fails closed.
- **Restart restore:** asserted by every prod server run on an existing world, on both loaders.
- **Uninstall check:** `uninstall_check.py --world` runs it on the Quilt-saved world.
- **Name:** loaders come from the pins (`Fabric`, then `-Quilt` when every Fabric pin has a Quilt pin) and go on as the
  jar's classifier. Partial Quilt coverage fails the build.
- **CI:** the Quilt steps run inside the existing build and verify jobs, skipped for any version without a Quilt pin.
**Why:**
- Quilt has no client installer that runs without a launcher, and Loom's client task already has the right game
  classpath. The server installer is the path real users take.
- A classifier keeps the gametest and sources jars' names unchanged.
**Rejected:**
- Quilt Loom: a second Loom fork just for test runs.
- A `quilt.mod.json` variant: unnecessary, since the Fabric jar passes.
- A separate Quilt CI job: every step needs the base's jars anyway, and it would duplicate the setup (the 10.6 estimate).
**Affects:** `fabric/build.gradle`, `gradle.properties`, `tools/uninstall_check.py`, `.github/workflows/ci.yml`

## 2026-09-29 — Stage 13: how NeoForge is built and proven
**Context:** NeoForge fires `RegisterGameTestsEvent` only outside production, and it has no client gametest API.
The owner still wants the same bar as Fabric and Quilt. The owner's answers are TODO.md 6–9.
**Choice:**
- **Build:** `neoforge/` on ModDevGradle 2.0.148 (it was 2.0.147 at the Stage 10 check), compiling `common/src/{main,client}`
  itself like `fabric/`.
  - `settings.gradle` includes it unless an explicit `-Pminecraft_version` has no `neoforge.<mc>` pin.
  - With no `-P`, it builds its release jar on its own base, the lowest NeoForge pin.
  - Label, `minecraft` range, and `neoforge` range all come from the pins.
  - The `neoforge` range is the tested pin and newer on each line (owner): `[26.1.2.112,26.2),[26.2.0.88,26.3)`.
- **Gametests:** vanilla's data-driven registration, the same in dev and production.
  - Each case is a `TEST_FUNCTION` registered through the loader's registry API.
  - Test instances are JSON in `common/src/gametest/resources`, with an empty structure.
  - A drift guard fails the run when functions and instances don't match.
- **Production server:** the NeoForge installer's real server, launched through FML's `GameTestServer` main.
  - The restart restore is a normal `Server` run on that world, because `GameTestMainUtil` resets its world each run.
  - The cross-loader world move and the uninstall check reuse those worlds.
- **Client and vanilla guest:**
  - `tools/mclaunch.py` runs a client from installed version JSON. It serves NeoForge (`--install-client`), vanilla, and Forge.
  - A loader-neutral client driver in `common/src/gametest` runs only under `-Dctcl.clientSmoke` and writes PASS or FAIL.
  - The vanilla guest joins a normal NeoForge server through `--quickPlayMultiplayer`.
**Why:**
- The data-driven path is vanilla. It needs no NeoForge internals, it runs the same code in dev and production, and Forge
  can share the JSON.
- A launcher script is the only way to run a real NeoForge or Forge client without a launcher. It also gives a real
  vanilla client without borrowing Loom's classpath from `fabric/`.
**Rejected:**
- The ModDevGradle dev gametest server as the only proof: the owner chose a real install.
- A test mixin that forces `GameTestHooks.isGametestEnabled`: it depends on a NeoForge internal. Kept as the fallback if
  datapack instances don't load.
- An in-memory datapack: more code, and it isn't known whether that pack gets enabled on the gametest server.
- A manual client or vanilla-guest checklist only: the owner chose automation.
- A floor of every stable build (`.71`/`.57`): those builds are never tested.
**Affects:** `settings.gradle`, `build.gradle`, `gradle.properties`, `neoforge/`, `common/src/gametest`, `tools/mclaunch.py`

## 2026-09-29 — Stage 13.5: tick the test runner ourselves, instead of the planned mixin fallback
**Context:** The data-driven registration worked in production, but NeoForge also gates the test *ticker* on
`isGametestEnabled()` (`gotchas.md`).
**Choice:** The gametest jar ticks `GameTestTicker` on `ServerTickEvent.Post` when the server is a `GameTestServer` and
NeoForge's gate is off. It uses public vanilla and NeoForge API, and it's test-only.
**Why:** It's the smallest change that runs the same tests in dev and production. It reads NeoForge's gate instead of
guessing at it, so it can't double-tick.
**Rejected:**
- The mixin fallback that forces `isGametestEnabled()` true: it rewrites a NeoForge internal, and it would also fire the
  event we don't use.
- A dev-only NeoForge suite: the owner chose a real install.
**Affects:** `neoforge/src/gametest`

## 2026-09-29 — Stage 13.7: mclaunch prepares, Gradle launches; the client smoke driver is loader-neutral
**Context:** NeoForge installs clients only into a launcher dir, and it has no client gametest API.
**Choice:**
- `tools/mclaunch.py` does the launcher's part and writes the java command as JSON:
  - it follows `inheritsFrom` and applies the rules;
  - it downloads and sha1-checks libraries and assets, into a shared `~/.gradle/caches/ctcl-mclaunch/assets`;
  - it substitutes `${...}`, and an unknown placeholder fails.

  Gradle starts the command itself.
- `ClientSmoke` (`common/src/gametestClient`) is a tick-driven state machine, compiled loader-free in `common`. It clicks
  through the screen's own mouse handling. Each loader's gametest mod feeds it ticks and screen events. Forge reuses it.
- The vanilla guest check uses the plain server (the release jar alone) and a real vanilla client through
  `--quickPlayMultiplayer`.
**Why:**
- Gradle owning the process means a timeout kills exactly that game, and nothing else.
- Screen events are the only version-neutral way to know the current screen (`gotchas.md`).
- The same install root holds the vanilla version, so the guest needs no Loom classpath from `fabric/`.
**Rejected:**
- mclaunch running the game itself: on Windows, killing Python leaves the Java child behind.
- Borrowing Loom's production client classpath for the vanilla guest: it couples `neoforge/` to `fabric/`.
- Raw GLFW input for the click: Fabric's client test already covers it for the same shared button code.
**Affects:** `tools/mclaunch.py`, `common/src/gametestClient`, `neoforge/build.gradle`, `neoforge/src/gametest`

## 2026-09-29 — One folder, no worktrees
**Context:** The repo was checked out three times: `CTCL` (`band/26.1`), plus the worktrees `../CTCL-main` (`main`) and
`../CTCL-1.21.11` (`band/1.21.11`). The owner saw three folders and said a band is just a branch and doesn't need its own.
**Choice:** Both worktrees were removed with `git worktree remove` (both clean; only Gradle and Python caches were
lost). Everything lives in one `CTCL` folder, and branches are switched in place with `git switch`. Memory and
`TODO.md` commits still go on `main`: switch to it, commit, switch back, and merge `main` into the band.
**Why:** It's the owner's call, and one checkout can't drift from what the owner sees.
**Rejected:** Keeping worktrees so `main` can be committed during a long band run. Instead, wait for the run to end.
**Undo:** `git worktree add ../CTCL-main main` (branches and `stash@{0}` live in the shared repo and were never touched).
**Affects:** the workflow only; no files.

## 2026-09-29 — Stage 14: Forge server cases run in a normal server; one merged jar per range
**Context:** A real Forge install has no gametest-server launcher. `ForgeProdLaunchHandler` has only `Client` and `Server`,
and `server_gametest` (`net.minecraft.gametest.Main`) exists only in the dev and userdev handlers.
`ForgeGameTestHooks.isGametestEnabled()` is false in production. Stage 13's NeoForge flow used FML's `GameTestServer`
main, and that has no Forge equivalent.
**Choice:**
- **Server cases (the owner's answer 10):** a normal Forge server boots with the release jar and the Forge gametest jar.
  With `-Dctcl.gameTestReport=<absolute path>`, the gametest mod runs every `ctcl_gametest` instance through vanilla's
  `GameTestRunner` at server start. It reports through `GlobalTestReporter`/`JUnitLikeTestReporter`, then stops the
  server. The same `checkGameTestReport` then requires exactly the 13 cases, all passed. This works because Forge ticks
  `GameTestTicker` and registers `/test` with no production gate. The runner is vanilla-only, so it lives in `common/src/gametest`.
- **Shared harness:** the loader-neutral parts of `neoforge/build.gradle` move to `gradle/harness.gradle`. They are
  the processes, servers, the restore check, the report check, the installers, and mclaunch. The label and range logic
  moves to `gradle/pins.gradle`.
- **One jar per range:** the root task `releaseJars` groups the loader projects by label. A one-loader group is copied
  as it is. A group of several is merged, and the merge fails on any shared path whose bytes differ, or on a
  conflicting manifest attribute. `checkReleaseJarBytes` ignores only the paths other loaders own.
- **Closing sweep (the owner's answer 11):** every loader on every pin.
**Why:**
- A normal server is the most real install possible. The shipped jar carries nothing test-related, and the report
  proves each case ran.
- The dev launch target in an install would make FML believe it isn't in production, which defeats the point.
- A merge task computed from labels keeps "grouping comes from the pins, never hard-coded". A second copy of the
  harness would drift.
**Rejected:**
- The dev `server_gametest` target inside an installed server.
- Dev-only gametests for Forge, which is below the owner's bar.
- Forge's `@GameTest` annotation scan, which is off in production.
- Copying NeoForge's harness into `forge/build.gradle`.
- Having `neoforge/` compile Forge's entrypoints, which couples two plugins in one project.
**Affects:** `forge/`, `gradle/harness.gradle`, `gradle/pins.gradle`, root `build.gradle`, `common/src/gametest`, `neoforge/build.gradle`

## 2026-09-29 — Stage 14.2–14.4: Forge wiring
**Context:** Forge's `@Mod` has only `value()`, no `dist`, and its payload channel fixes every handler when it's built.
NeoForge let a separate `@Mod(dist = CLIENT)` class register the clientbound handler later.
**Choice:**
- **One `@Mod` class, `CtclForge`.** It picks the clientbound handler by `FMLEnvironment.dist` and calls
  `CtclForgeClient.init(channel)` only on a physical client. The client class is referenced only inside that branch (a
  method reference and a static call), so a dedicated server never loads it.
- **One optional payload channel, `ctcl:main`,** carrying both payloads on `play()`, with `addMain` so both handlers run on
  the game thread. The codecs are `StreamCodec<ByteBuf, ...>`, so they're `.cast()` to Forge's `RegistryFriendlyByteBuf`.
  `canSend` is `channel.isRemotePresent(connection)`, the Forge counterpart of NeoForge's `hasChannel`.
- **`merge-source-sets=true` in `gradle.properties`,** the MDK's setting, not a hand-written output-dir override in
  `forge/build.gradle`. FG7 owns what it means, and only FG7 reads it.
- **The harness is wired now** (`loaderHarness(...)` with Forge's installer spec), because the dev run's report check
  lives in it. Its production tasks are proven in 14.5–14.7.
**Why:** It's the smallest Forge-native shape that keeps the "server never loads a client class" rule without a mutable
static handler slot.
**Rejected:**
- A static `volatile` clientbound handler that the client class fills in: it adds shared mutable state for no gain.
- A channel per payload: two handshake entries and two presence checks for one feature.
- The `eventbus-validator` annotation processor from the MDK: not tried. Under `-Xlint:all -Werror`, any processor risks
  `-Xlint:processing` warnings for the Mixin annotations it doesn't claim. The dev run sets
  `eventbus.api.strictRuntimeChecks` instead.
**Affects:** `forge/src/main/java/net/wulfnet/ctcl/forge/`, `forge/build.gradle`, `gradle.properties`

## 2026-09-30 — Stage 14.5: how a normal Forge server runs the gametests
**Context:** Forge has no production gametest launcher, and it ticks the test runner only outside production (owner
answer 10, and the corrected plan fact). The run has to leave a world the restart can check.
**Choice:**
- **`ProdGameTests` does what vanilla's `GameTestServer` does, with vanilla API only.** It runs only with
  `-Dctcl.gameTestReport=<absolute path>`. Once the server has started, it sends every `ctcl_gametest` instance through
  `GameTestRunner` and a `StructureGridSpawner` at (1024, -59, 1024). It writes `JUnitLikeTestReporter` through
  `GlobalTestReporter`, then calls `server.halt(false)`, which saves the world.
- **It lives in `forge/src/gametest`, not in `common/src/gametest` as the plan said.** 26.3 changed the runner's API,
  and Fabric compiles common's gametest sources on 26.3 (`gotchas.md` 2026-09-30).
- **A new world each run** (`worlds/gametest-<stamp>`), never a reused one. A restart on an old world could pass the
  restore check on an earlier run's tables. A new name needs no delete code, and old worlds go with `:forge:clean`.
- **`server.properties` is written fresh each run:** flat with the classic layers spelled out, `generate-structures=false`,
  `pause-when-empty-seconds=0` (an empty server must not pause mid-run), a free port, and offline mode.
- **Guards, each failing before any test runs:**
  - the world isn't flat;
  - the server is a `GameTestServer`;
  - the report path is relative;
  - the registration drifted, or the instance count isn't the case count.

  A start that fails logs and halts the server at once, with no report, instead of relying on how Forge treats a listener
  that throws.
- **The installer resolves through a named `prodInstaller` configuration** that the Mavenizer repo skips.
- **`runServer` takes optional `jvmArgs`,** placed before the args files.
**Why:** It's the smallest loader-side piece that turns a plain server into a gametest run and still fails closed.
The harness's report check and restore check stay exactly as NeoForge uses them.
**Rejected:**
- Prepending `-D` to a copied args file (how NeoForge swaps the main class): inside quotes, Java's @argfile parser reads
  the backslashes in a Windows path as escapes.
- Deleting and recreating one world dir each run, the way `GameTestMainUtil` does: it adds a delete path and gains
  nothing over a new name.
- Random ±15M positions (vanilla's): a fixed spot makes a failed run's world easy to inspect.
- Downloading the installer by URL: the repository filter keeps Gradle's resolution and checksums.
**Affects:** `forge/src/gametest/java/net/wulfnet/ctcl/forge/gametest/`, `forge/build.gradle`, `gradle/harness.gradle`

## 2026-09-30 — Stage 14.8: how the release jars are named, merged, and picked
**Context:** Forge and NeoForge build the same range (26.1.2-26.2) and must ship as one jar, and every harness has to
find its jar in one directory that holds every loader's jars.
**Choice:**
- **A jar's loaders are the name tokens after the version** (`jarLoaders` in `gradle/release.gradle`). Every harness
  filters a prod-mods directory by them, and a gametest jar is one whose last token is `gametest`. So Fabric's gametest
  jar became `*-Fabric-Quilt-gametest.jar`, and `ci.yml`'s copy line follows.
- **Loader order and ownership live in one map** (`loaderOrder`, `loaderOwned`): each loader owns its metadata file
  and `net/wulfnet/ctcl/<loader>/`, and Quilt owns nothing. `checkReleaseJarBytes` ignores the owned paths of the
  other loaders **the release jar's name lists**, so a Forge-NeoForge jar with a `fabric/` entry still fails.
- **The merge is strict and never deletes.** Entries keep the loader jars' order behind a merged manifest, and the
  result is written to a temp file and moved into place. A file in `build/release` that the run won't write fails the
  task. Its own planned names are replaced.
- **`checkReleaseJarMerge` self-tests the guards** on synthetic jars, and `releaseJars` depends on it (it takes under a
  second).
**Why:** The name is the one thing a player, CI, and the harness all see, so it's the contract. An owned-path map
beats per-project ignore lists, which would drift when a fourth loader joins.
**Rejected:**
- Matching `*-${loader}.jar`: a merged name ends in only one loader, and `*-Forge.jar` doesn't match `...-NeoForge.jar`.
- A per-loader staging directory for each harness: it works, but CI would need one artifact per loader.
- Deleting stale jars in `releaseJars`: that's a delete path for a case a message covers.
- The `base` plugin on the root, to hang `releaseJars` on `build`: a root `clean` would wipe the pre-split leftovers in
  `build/`.
**Affects:** `gradle/release.gradle`, `build.gradle`, `gradle/harness.gradle`, `fabric/build.gradle`, `.github/workflows/ci.yml`

## 2026-09-30 — Stage 15.2: `release.py publish` derives the expected jars itself
**Context:** A band release now carries one jar per loader range (two today). CI stages them, and `publish` has to be
sure it ships exactly the right set, each jar correctly named and declared.
**Choice:**
- **`publish` reads `gradle.properties` itself**, from `--branch`. It computes the expected jar names from the pins,
  mirroring `fabric/build.gradle`, `gradle/pins.gradle` (`loaderPlan` labels, the gap rule), and `gradle/release.gradle`
  (grouping by label, loader order). It does not trust a list that CI passes in. `plan` outputs the same names (`jars`)
  so that CI can stage them, plus the verify `matrix`.
- **The jar's metadata must match its name:**
  - `fabric.mod.json` means Fabric, `META-INF/mods.toml` means Forge, and `META-INF/neoforge.mods.toml` means NeoForge.
  - Quilt is in the name with no metadata, and it's allowed only when every Fabric pin has a Quilt pin.
  - Every metadata file must declare `<version>+<that jar's label>`. Its `ctcl` entry is read with `tomllib`, so this
    needs Python 3.11+ (CI's is 3.12).
- **One `gh release create`** with every jar, under the band tag `v<version>+<band label>` (owner answer 15). The notes
  open with a Jar | Loader | Minecraft table, with one row per loader listing its exact pins, so NeoForge's skipped
  26.1.1 is visible.
- **A rerun is a no-op only when the assets match.** Otherwise it refuses and leaves the fix to a human.
- A single-project band (`band/1.21.11`) keeps its unsuffixed v1 name.
**Why:** Two independent computations of the jar set, Gradle's and `release.py`'s, that must agree before anything
ships. A CI-passed list would only prove CI agrees with itself.
**Rejected:**
- `--jar` repeated with CI's glob: it trusts the staging step.
- One release per jar: that breaks keep-1 by band, and answer 15 said one tag.
- Checking only the name: 14.8's merge could in principle ship a `-Forge-NeoForge` jar missing a metadata file.
**Affects:** `tools/release.py`, `tools/test_release.py`, `.github/workflows/ci.yml` (15.1)

## 2026-09-30 — CI's loader matrix (15.1): one Xvfb per job, and a static test of the workflow
**Context:** 15.1 moves the 14.9 sweep into `ci.yml`. The owner dropped the Docker shakedown (answer 20), so the first
Linux run of the NeoForge/Forge harness is the 15.4 push.
**Choice:**
- The NeoForge/Forge jobs start `Xvfb :99` once and write `DISPLAY` to `GITHUB_ENV` before any Gradle call. The harness
  starts those clients itself (`mclaunch.py` via `ProcessBuilder`), so Loom's automatic `xvfb-run` doesn't cover them.
- `tools/test_ci_workflow.py` runs in the `plan` job with the other tool tests. It checks that:
  - every `release.py` call parses with `release.parser()`;
  - every `needs.plan.outputs.X` is a plan-job output that `plan_outputs` prints;
  - every `./gradlew` task is qualified;
  - `PROD_MODS` is absolute;
  - `setup-gradle` writes the cache.
  All 8 mutants were killed, and today's `ci.yml` fails 4 of these checks.
- The loader verify steps are the sweep's `part2`, and the build job stages exactly `plan.jars`, plus one gametest jar per loader.
**Why:**
- `xvfb-run -a ./gradlew` would give `DISPLAY` to the Gradle client. The running daemon's children would get it only
  through Gradle's environment propagation, which is untested here, and there's no Linux shakedown to find out.
- The workflow runs only after a push. A test that fails locally is the only pre-push check left, and it caught three
  real problems: stale `publish` flags, bare tasks, and a relative prod-mods dir.
**Rejected:**
- `xvfb-run` around each client step (above).
- `actionlint` (not installed, and it's a third-party download).
- `act`, which the Stage 15 plan already said no to.
**Affects:** `.github/workflows/ci.yml`, `tools/test_ci_workflow.py`

## 2026-10-01 — Forge and NeoForge use a beta only when a version has no stable build (Stage 16)
**Context:** v1.1.0 ships Forge and NeoForge only for 26.1.2–26.2, because of the 2026-09-29 stable-only rule. Fabric
and Quilt cover 26.1–26.3. The owner wants the same range on every loader. A live check on 2026-10-01 found no new
stable builds: NeoForge 26.1, 26.1.1, and 26.3 are still `-beta`, and Forge has `-recommended` only for 26.1.2 and 26.2.
**Choice:**
- Owner answer 27: a pin may be a beta (NeoForge `-beta`, or Forge `-latest` with no `-recommended`) **only** when that
  Minecraft version has no stable build. A beta pin moves to stable when one ships.
- Answer 28: one combined jar if the code builds from one base. Otherwise split by range, still on `band/26.1`.
- The loader range becomes one `[pin, bound)` per pinned Minecraft version, not one per release line.
- `tools/check_pins.py` enforces answer 27 in CI's `plan` job and fails closed.
**Why:**
- Without the betas, Forge and NeoForge users on 26.1, 26.1.1, and 26.3 have no build at all. These betas are the only
  builds that exist for those versions, and NeoForge's 26.1 and 26.1.1 betas will likely never go stable.
- Per-line ranges assume one loader major per line. Forge breaks that rule (62, 63, and 64 all sit on the 26.1 line), so a
  per-line range would reject Forge on 26.1.1 and 26.1.2.
- Before this, the rule lived only in which pins existed, and nothing checked it. A guard turns "move to stable when it
  ships" from a reminder into a failing build.
**Rejected:**
- Widening the declared range without testing those pins: the jar would claim support it never proved.
- Keeping stable-only: the owner asked for the full range.
- A warning instead of a failure in `check_pins.py`: a warning gets ignored, and the fix is a one-line pin bump.
**Affects:** `gradle.properties`, `gradle/pins.gradle`, `tools/check_pins.py`, `.github/workflows/ci.yml`, release notes

## 2026-10-22 — Public release: fresh repo, MIT, no history
**Context:** The owner chose to release the repo publicly. The old history holds `.env` (passwords), the GitHub PAT, the
Context7 key, LAN hosts, and the owner's email, and closed PRs pin it through `refs/pull/*` (2026-09-29 entry).
**Choice:** The path that entry named: the old repo became the archived, private `Wulfic/CTCL-private-archive`, and
a fresh `Wulfic/CTCL` started from each branch tip as one commit (`main` the root, each band a child of it). The
credentials and MCP configs are local-only and gitignored, with `.mcp.example.json` as the template. The license moved
from ARR to MIT. Notes were redacted (hosts, local paths). Releases `v1.2.0+26.1-26.3` and `v1.0.0+1.21.11` were
re-published with the same jars, their tags on the fresh band commits. The commits use the GitHub noreply address.
**Why:** It's the owner's call. A fresh repo is the only way no old object stays reachable from the public one.
**Rejected:** Rewriting history in place (`refs/pull/*` keeps it reachable); deleting the old repo (keeps no record).
**Note:** Commit SHAs in memory and `TODO.md` before this date refer to the archived history, not this repo.
Every credential that was ever in the old repo must be rotated: the archive still holds it.
**Affects:** `.gitignore`, `.mcp.example.json`, `LICENSE`, `README.md`, mod metadata, `.agent/memory/`

## 2026-12-08 — 26.4: wait for the release; Quilt may use a beta; the 26.3 pin fix rides the 26.4 push (Stage 18)
**Context:** The owner asked to start on 26.4 "as it dropped today". The live check found that it hasn't: Mojang's manifest
says release 26.3, and the newest build is `26.4-rc-2`. Fabric API `+26.4` needs `fabricloader >=0.20.0`, and no Quilt
build (stable 0.30.2 or beta 0.31.0-beta.6) provides more than 0.19.5. CI on `band/26.1` is red, because NeoForge and
Forge 26.3 now have stable builds and we pin the betas (answer 27).
**Choice:**
- Answer 44: wait for the final 26.4, with no RC spike. The prerequisites (pin fixes, Fabric Loader 0.20.1) go in now.
- Answer 45: answer 27 extends to Quilt. A Quilt beta pin is allowed only when no stable Quilt runs that version, and
  only if the full suite passes on it.
- Answer 46: the 26.3 pin fix goes into the 26.4 push, and doesn't get a release of its own.
**Why:** It's the owner's call. RC pins would be thrown away at release. One push costs about 200 runner-minutes,
and one combined push saves one of the roughly nine green pushes a month that fit the free limit.
**Rejected:** spiking on rc-2 (the owner declined); releasing the 26.3 fix on its own (an extra CI run); dropping
Quilt from 26.4 by default (answer 45 prefers a beta).
**Open:** If no Quilt build can load Fabric API 26.4 when it ships, that's blocker B1 in `TODO.md` Stage 18.
**Affects:** `gradle.properties`, `tools/check_pins.py`, `tools/release.py`, `TODO.md` Stage 18

## 2026-12-09 — One jar per loader; Quilt dropped until it can load Fabric API 26.4 (Stage 18, answers 47–48)
**Context:** 26.4 shipped on 2026-12-08. Fabric API 26.4 needs `fabricloader >=0.20.0`, and no Quilt build (stable
0.30.2 or beta 0.31.0-beta.6) provides more than 0.19.5 (blocker B1). Our build and `release.py` need Quilt on every
Fabric version or on none. Forge has no 26.4 build, so the release splits by range either way.
**Choice:**
- Answer 47: drop the `quilt_loader.*` pins. Quilt returns once a Quilt build provides `fabricloader >=0.20.0`.
- Answer 48: ship **one jar per loader** from now on (`…+26.1-26.4-Fabric.jar`, `…+26.1-26.4-NeoForge.jar`,
  `…+26.1-26.3-Forge.jar`), each covering that loader's own range. `releaseJars` copies each loader's jar; nothing merges.
**Why:** The owner's call. A player picks the jar for their loader, and one loader's range no longer changes another
loader's jar name. The owner pointed at mcMMO as the model, but mcMMO ships one jar per Minecraft line with every
loader inside; asked directly, the owner chose one jar per loader.
**Rejected:** mcMMO's per-Minecraft-line jars (the owner chose per loader); holding the release for Quilt; a narrower
Quilt range (the most new code, for a loader that can't run the newest version anyway).
**Kept:** `mergeReleaseJars` and its `checkReleaseJarMerge` guard tests (the one-jar copy runs through it; deleting tests
needs the owner's say-so), and the dormant Quilt harness for Quilt's return.
**Supersedes:** 2026-09-29 "one merged jar per range" and Stage 16's one-jar goal (answer 28's split is now the norm).
**Affects:** `build.gradle`, `tools/release.py`, `tools/test_release.py`, `gradle.properties`, README, TESTING, BANDS

## 2026-12-16 — Forge 26.4 joins v1.3.0; every loader pin to its newest allowed build (Stage 18, answers 51–53)
**Context:** A week after the 18.6 sweep plan, Forge published 26.4 (`67.0.6`, `-latest` only), NeoForge 26.4 moved from
`.4-beta` to `.34-beta`, and Forge's recommended builds moved on 26.1.2, 26.2, and 26.3. Sweep Part 1 was green on the old
pins, and Parts 2–3 hadn't run. Quilt still can't load Fabric API 26.4.
**Choice:**
- Answer 51: Forge 26.4 goes into this release as a beta pin (answer 27), and every Forge/NeoForge pin moves to its newest
  allowed build. The whole sweep runs again.
- Answer 52: ship three loaders now; Quilt stays dropped (answer 47) until it provides `fabricloader >=0.20.0`. The owner
  noted Quilt usually runs Fabric jars unchanged; the blocker is Quilt refusing Fabric API 26.4, not our jar.
- Answer 53: push on green at answer 50's bar.
**Why:** One release with all three loaders on 26.1–26.4 costs one CI push instead of two (answer 46's reasoning), and
Part 1 alone isn't a release-ready sweep anyway.
**Rejected:** shipping the swept-but-older pins and adding Forge 26.4 later (a second ~200-minute push); holding the
release for Quilt (no Quilt build since 2026-11-04); a snapshot-era Fabric API `+26.4` pin to let Quilt in (`gotchas.md`).
**Kept:** Fabric API pins where they are: they never tracked latest, and no rule asks them to.
**Affects:** `gradle.properties`, `TODO.md` 18.5–18.6, the v1.3.0 jar names (Forge now `+26.1-26.4`)
