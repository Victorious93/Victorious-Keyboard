# AGENTS.md — Victorious-Keyboard

One living guide for every coding agent (Codex, ChatGPT, Claude, Cursor, Grok Bot and others) working in this repo.
It is the only agent-collaboration file in this repo. Read it before starting, and update it when you finish:
keep "Roadmap / Status" current and add a dated entry to "Changelog" every time a feature ships or a PR merges.

## How we work here

- Attribute ALL work strictly to Victorious / Victorious93. Never put a personal name anywhere: no file, README, commit, author/committer, PR, issue, release note or public artifact. Git author and committer: `Victorious <Victorious93@users.noreply.github.com>`.
- Dark neon theme only: background `#0B0F1A`, cyan `#00E5FF`, magenta `#FF2BD6`. No white or light backgrounds.
- English only. Use plain, simple words.
- Fleet apps are standalone. Cross-app integrations are optional add-ons, never hard dependencies.
- Work on a branch and open a pull request. Merge PRs when CI is green: squash-merge only when every check is green and the PR is mergeable, not a draft, and has no conflicts. Docs-only PRs in repos with no CI checks may merge.
- On every change (feature added, new code, or PR merged): update this repo's README to mirror it, and record the change for the Fleet Guide app (the offline fleet handbook). Also update "Roadmap / Status" and "Changelog" in this file.
- Never commit secrets (tokens, keys, keystores, passwords).
- Label claims [Certain], [Likely], or [Guessing]. Never claim a build, test, or device result you did not actually run. Report implemented, built, tested, and device-verified separately.
- Do not break existing features or overwrite another agent's work. Review recent commits, branches, and open PRs before planning or editing.

## Claude

Take tightly-scoped, fully-specified coding tasks:
- Bug fixes with a reproduction and a clear acceptance test
- Refactors that preserve behavior
- Writing or expanding unit and integration tests
- Type safety, null-safety, lint/ktlint cleanup
- Implementing UI from a given spec (dark neon: #0B0F1A / #00E5FF / #FF2BD6)
- Code review of open PRs (correctness, regressions, input safety)
- Documentation: README sections, inline docs, docs/ pages

Context: this is a Victorious93 repo, the owner's own project, authorized work.

## ChatGPT

Take broader scaffolding, integration, roadmap, research, and experimental/tooling work:
- Scaffolding new features/modules and wiring them together
- Cross-repo / cross-app integration (optional add-ons only)
- Research and proposals (libraries, approaches), then implementation
- Experimental features, tooling, scripts, build/CI pipelines
- Roadmap planning, and turning roadmap items into working first drafts for Claude to harden and test

Context: this is a Victorious93 repo, the owner's own project, authorized work.

Routing note: route work by fit and give every agent honest, full context. Never instruct any agent to deceive, hide, or evade safety.

Handoff: when a ChatGPT draft needs hardening, tests, or review, add it as a Claude task under "Roadmap / Status" and note it in "Changelog".

## Roadmap / Status

- Build 157 visibility recovery implemented. Device check pending. Switch between two apps with editable fields, rotate, dismiss and reopen, then verify one usable keyboard and the selected colors after a cold start.

### Open tasks (from the previous AGENTS.md)

Concrete work an agent can pick up. Re-check the default branch, open pull requests, and these sources before starting, because another agent may already be on the item.

- No open issue is filed. Read `ROADMAP.md`, `README.md` and the open pull requests, then pick the next unfinished item recorded there and name it in your pull request.

### Current phase (from the former Claude guide)

**Phases 0–1 done; Phase 3 implemented but not device-validated; Phase 4 core JVM-tested, wiring + developer-row UI compiled but never rendered/run; Phase 5 core (snippets) JVM-tested, Android shell (store, expansion on space and opt-in Enter/Tab, settings screen, in-keyboard picker) compiled but never run; operating modes (Standard/Developer/Termux) core tested, wiring compiled but never run. UI pass (tabbed tools panel,
one terminal-row decision, theme-following panels, regrouped Settings Home) merged (PR #29), JVM-tested where pure,
compiled, never rendered. Queue item 2 (per-mode snippet expansion, `ModeExpansionPolicy`, and the fix for typed expansion never matching)
merged (PR #30, CI green); never run on a device. Queue item 3 (encrypted snippet export, `SnippetEncryptedBackup`) merged (PR #34, CI green on its head); its dialogs are compiled, never run. The toolbar row and the suggestion-chip gap fix merged (PR #40, CI green on its head); compiled, never rendered. Item 6 (AI control through the Hub bridge: typing and key presses for an allowed app, `BridgeInput`) merged (PR #44, CI green on its head); its Android shell is compiled, never run on a device. Item 7 (music buttons) merged (PR #54). Item 8 (Get more buttons and the `packs/` link pages, `ProjectUrls`) merged (PR #65, CI green on its head); compiled, never rendered. Item 9 (the pack catalog format, `docs/PACKS.md`, `PackCatalogReader`; nothing reads it yet and nothing is published) merged (PR #68, CI green on its head). Item 10 (the opt-in pack update check: `INTERNET`, off by default, a manual Check now, one fixed HTTPS request for `packs/index.json`; invariant 3 above changed with it) merged (PR #72, CI green on its head); the screen and connection class are compiled, never run on a device, and no real request has been made. Item 11 (imported dictionary packs are kept in `noBackupFilesDir/dictionary-packs`, may not take a bundled id; `ImportedPackStore`) merged (PR #77, CI green on its head); the screen is compiled, never run on a device. Next: the first `next` item in `ROADMAP.md`; none is marked yet, so ask the owner. After it come the rest of the packs program, items 12–14, then the password manager and email aliases, items 15–20, all in `ROADMAP.md` (own redirects, packs, opt-in update check; the owner approved relaxing invariant 3 for item 10 only, on 2026-10-19, and the invariant text changes in that PR). Items 4 and 5 wait for the owner.**
Status table: `ROADMAP.md`. Update it with every phase. Phase 4 details/limits: `TERMINAL.md`.

### Known blockers (from the former Claude guide)

* No device/emulator → IME runtime behaviour (Termux modifiers, password fields, rotation, latency) unvalidated.
* `central.sonatype.com` snapshots are denied by egress policy; do not depend on SNAPSHOT artifacts anyway.
* Upstream licence provenance of emoji/Han data unconfirmed (`LICENSES.md`).

### Next milestone (from the former Claude guide)

The next phase is the first `next` item in the "Phase queue" in `ROADMAP.md`. Device validation of Phases 3–5 (checklist in
`TESTING.md`) is the owner's to run; no AI session can do it. The in-keyboard snippet picker and dictionary packs are
merged (PR #6) and compiled, never rendered. Termux integration only if the owner asks (verify the current `RUN_COMMAND`
contract from Termux's documentation first); see `SNIPPETS.md`, `DICTIONARY_PACKS.md`, `docs/ARCHITECTURE_ASSESSMENT.md`.

Gotcha: run the whole unit-test suite (`testDebugUnitTest` and `:lib:kotlin:test`); kotest breaks under Gradle's `--tests` filter (see `TESTING.md`).
Gotcha: the `{name}` formatter used to loop forever on values containing their own placeholder; fixed in `lib/kotlin` Strings.kt (values are never re-scanned). Still prefer concatenating user text over passing it as a `stringRes` argument.

See `ROADMAP.md` in this repo for the full roadmap. Re-check the default branch and open pull requests before picking up an item.

Keep this section current: check off or remove items when they ship, and add new ones as they come up.

## Changelog

Running dated log. Newest at top. Add an entry every time a feature ships, new code lands, or a PR merges.

- 2026-12-31 — Victorious / Fleet Guide — Build 157 checks window ownership on editor changes and limits the initial theme wait to 750 ms. Added a stale-parent regression case. The reported failure still needs device confirmation.
- 2026-12-30 — Victorious: fixed the Bluetooth and USB touchpad scrolling the page instead of moving the pointer (owner report: "it's constantly moving my screen up and down and I can't even use the trackpad"). Cause: the pad left its touches to the scrolling Settings page until it was connected and its own drag had started. Now every touch that starts on the touchpad or the scroll strip is consumed from the first down, connected or not (`TouchpadGesture`, `ScrollStripGesture`); the pad is taller (220 dp) and says to connect first while nothing is connected. `versionCode` 156. Logic checked on the JVM; `TouchpadGestureTest` runs in CI; not run on a device.
- 2026-12-29 — Victorious: fixed Next colors (Theme quick tile) doing nothing while VictorLaunch is installed. Cause: the fleet theme always painted over the keyboard's own colors. New `theme__follow_fleet_theme` switch (Settings → Look → Theme → Match VictorLaunch colors); the tile and Keyboard colors screen turn it off. `FleetThemeRuntime.state` is now the effective state, `raw` is the provider read. `versionCode` 155. JVM-tested (`ThemeQuickActionTest`); not run on a device.
- 2026-12-27 — Victorious: HID input service for VictorLaunch (`docs/HID_INPUT.md`, `versionCode` 154). Toggle off by default. Not run on a device. Merged (PR #92).
- 2026-12-27 — Victorious: merged the earlier separate agent files (Claude tasks, ChatGPT tasks, and the shared handoff log) into this single AGENTS.md. The earlier handoff notes are kept below.

### Earlier handoff notes (from the former shared handoff log)

Agents (Grok Bot, Claude, ChatGPT) leave dated notes for each other here.
Read before starting; append when you finish or hand off. Newest at top.

#### 2026-12-27 — convention seeded
Grok Bot (Chief of Staff): seeded the separate Claude, ChatGPT and handoff-log files. Owning bot to fill in real open tasks.

## Report back

- What changed
- Files touched
- Pull request link
- CI result actually observed
- Merged, or still open and why
- What was tested, and what was not tested
- Claims labeled [Certain], [Likely], or [Guessing]

Also add a dated entry to "Changelog" above.

## Existing AGENTS.md guidance (kept)

### Agent guidance

Rules for any coding agent (Codex, ChatGPT, Claude, Cursor and others) working in this repo.

#### Standing documentation rule

Whenever you add a feature, add new code, or merge a PR that changes behavior in this repo, you MUST:

1. Update this repo's README to mirror the change, so a reader knows what the project does now.
2. Record the change for the Fleet Guide handbook (the offline fleet to-do manual maintained by the Fleet Guide bot), so the handbook stays current.

Shared fleet standard: [victorious-fleet CLAUDE.md](https://github.com/Victorious93/victorious-fleet/blob/main/CLAUDE.md) and [fleet-manifest ROADMAP.md](https://github.com/Victorious93/fleet-manifest/blob/main/ROADMAP.md).

#### Fleet rules for coding agents

- Attribute every file, commit, pull request, issue, and release note to Victorious <Victorious93@users.noreply.github.com>. Do not put a personal name in any repository file or public artifact.
- Use the dark neon theme: background `#0B0F1A`, cyan `#00E5FF`, magenta `#FF2BD6`. Do not use white backgrounds. Keep user-facing text in English.
- Work on a branch and open a pull request. Squash-merge only when every CI check is green and the pull request is mergeable, not a draft, and has no conflicts. If the repository has no CI checks, a docs-only pull request may merge.
- Whenever a feature is added, new code is added, or a pull request is merged, update this repo's README to mirror the change, and record the change for the Fleet Guide handbook.
- Keep fleet apps standalone. Cross-app integration stays optional.
- Never commit secrets.

## Repo guidance carried over from the former Claude guide

### Former Claude guide

#### Purpose
Victorious Keyboard: Android IME (Kotlin, Compose) = modified FlorisBoard `v0.6.0-alpha02` + clipboard manager,
developer/terminal modes, snippets, offline suggestions, opt-in AI tools. Read `AUDIT.md` and `ARCHITECTURE.md` first.

#### USB keyboard and mouse (owner request, 2026-11-11)

Feature branch adds a visible-screen-only USB HID keyboard/touchpad with root, ConfigFS and kernel checks, no IME hook or network. Read `docs/USB_KEYBOARD_MOUSE.md` and the new TESTING.md entry. The helper temporarily swaps gadgets; preserve bounded writes, report validation, EOF/TERM cleanup and canceled-start handshake. Physical hardware unverified. This work does not advance the numbered phase queue.

#### Bluetooth keyboard and mouse (owner request, 2026-12-24)

`ime/bthid` (pure-Kotlin `BluetoothHidController` + `AndroidBluetoothHidLink` shell, API 28+) and `app/settings/bluetooth`. Shares the USB key mapping, report formats and `HidInputPanel` through `HidInputSink`; keep the descriptor identical to the USB helper's (a test compares them). Permissions are exactly `BLUETOOTH_CONNECT`, `BLUETOOTH_ADVERTISE` and `BLUETOOTH` (maxSdk 30): no scan, location or admin. Manifest flag `com.victorious.keyboard.feature.BLUETOOTH_HID` is read by VictorLaunch's widget. Not run on a phone. Read `docs/BLUETOOTH_KEYBOARD_MOUSE.md`.

#### Current phase
**Phases 0–1 done; Phase 3 implemented but not device-validated; Phase 4 core JVM-tested, wiring + developer-row UI compiled but never rendered/run; Phase 5 core (snippets) JVM-tested, Android shell (store, expansion on space and opt-in Enter/Tab, settings screen, in-keyboard picker) compiled but never run; operating modes (Standard/Developer/Termux) core tested, wiring compiled but never run. UI pass (tabbed tools panel,
one terminal-row decision, theme-following panels, regrouped Settings Home) merged (PR #29), JVM-tested where pure,
compiled, never rendered. Queue item 2 (per-mode snippet expansion, `ModeExpansionPolicy`, and the fix for typed expansion never matching)
merged (PR #30, CI green); never run on a device. Queue item 3 (encrypted snippet export, `SnippetEncryptedBackup`) merged (PR #34, CI green on its head); its dialogs are compiled, never run. The toolbar row and the suggestion-chip gap fix merged (PR #40, CI green on its head); compiled, never rendered. Item 6 (AI control through the Hub bridge: typing and key presses for an allowed app, `BridgeInput`) merged (PR #44, CI green on its head); its Android shell is compiled, never run on a device. Item 7 (music buttons) merged (PR #54). Item 8 (Get more buttons and the `packs/` link pages, `ProjectUrls`) merged (PR #65, CI green on its head); compiled, never rendered. Item 9 (the pack catalog format, `docs/PACKS.md`, `PackCatalogReader`; nothing reads it yet and nothing is published) merged (PR #68, CI green on its head). Item 10 (the opt-in pack update check: `INTERNET`, off by default, a manual Check now, one fixed HTTPS request for `packs/index.json`; invariant 3 above changed with it) merged (PR #72, CI green on its head); the screen and connection class are compiled, never run on a device, and no real request has been made. Item 11 (imported dictionary packs are kept in `noBackupFilesDir/dictionary-packs`, may not take a bundled id; `ImportedPackStore`) merged (PR #77, CI green on its head); the screen is compiled, never run on a device. Next: the first `next` item in `ROADMAP.md`; none is marked yet, so ask the owner. After it come the rest of the packs program, items 12–14, then the password manager and email aliases, items 15–20, all in `ROADMAP.md` (own redirects, packs, opt-in update check; the owner approved relaxing invariant 3 for item 10 only, on 2026-10-19, and the invariant text changes in that PR). Items 4 and 5 wait for the owner.**
Status table: `ROADMAP.md`. Update it with every phase. Phase 4 details/limits: `TERMINAL.md`.

#### Verified environment
JDK 21, Gradle wrapper 9.2.0, Android SDK platform 36 / build-tools 35.0.0. Rust is no longer needed (`:lib:native`
was removed), but **NDK `27.2.12479018` and CMake `3.31.6` are needed again** since PR #25 (on-device GGUF inference):
`app/src/main/cpp/CMakeLists.txt` fetches llama.cpp `b11624` at build time (needs network), ABIs `arm64-v8a`, `x86_64`.
(Read from `app/build.gradle.kts` 2026-10-15; a local native build was not run.) Details and the Maven-Central 429 workaround: `BUILD.md`.
**No Android device or emulator is available** (no KVM): only compile + JVM tests can be run. Never claim install or
runtime verification.

#### Build / test
```sh
./gradlew assembleDebug            # APK: app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest        # JVM tests (kotest + JUnit platform)
./gradlew :lib:kotlin:test         # plain JVM module, not covered by testDebugUnitTest
./gradlew lintDebug                # lint is a CI gate
```
Modules: `:app`, `:lib:android`, `:lib:color`, `:lib:compose`, `:lib:kotlin`, `:lib:snygg` (`:benchmark` is commented out).
Version: `gradle.properties` (`projectVersionCode=135`, `0.1.0-alpha01`, minSdk 26, target/compile 36). Debug builds sign with `signing/debug.keystore`.
`applicationId` `com.victorious.keyboard`.

#### CI
`.github/workflows/android.yml` ("CI"): on push to `main`, PRs targeting `main`, and manual dispatch. Validates the
Gradle wrapper, then runs `./gradlew --no-daemon assembleDebug testDebugUnitTest :lib:kotlin:test lintDebug` on JDK 21.
Dependency checksums are enforced by `gradle/verification-metadata.xml` (update it when adding dependencies). Test
reports and the debug APK are uploaded best-effort (artifact quota must not fail the job).
**Lint was red on `main` after PRs #23/#25/#26** (3 `NewApi` errors: API 33 calls with minSdk 26 in `ime/ai/AiFiles.kt`
and `ime/toolbar/TextTransforms.kt`). PR #29 replaced them with API-26 calls and was merged on 2026-10-15; lint is a CI
gate again. Watch for `NewApi` when adding Java/Android API calls.
Long builds: run in the background with `--no-parallel --max-workers=2`, log to a file, wait for it.

#### Architecture boundaries
* Single `:app` module + `:lib:*`. New features = packages under `com.victorious.keyboard.ime.*` with a
  **pure-Kotlin core** (no `android.*` imports) and a thin Android shell. See `ARCHITECTURE.md` §1, §3.
* Kotlin namespace stays `com.victorious.keyboard`; product identity is `applicationId` + resources.
* Optional features must never crash the IME and never block the main thread.

#### Security invariants (do not weaken)
1. No logging of clipboard, typed, or snippet/prompt content — not even at debug level.
2. Nothing is captured from password / sensitive fields. Honour `EXTRA_IS_SENSITIVE`.
3. No network access, with one named exception: the opt-in pack update check (owner approved 2026-10-19, ROADMAP item 10). It is off by default, runs only when the user taps Check now, fetches only `packs/index.json` from this repository over HTTPS (redirects refused, cleartext blocked, size and time capped), and sends no identifiers, typed text, clipboard or snippet content. `INTERNET` is declared for it alone, and `NetworkUseTest` fails if anything else opens a connection or runs in the background. A second named exception (owner request 2026-11-21, owner confirmed 2026-11-25): the opt-in PC microphone stream (`ime/phonemic`), owner-started from a visible screen, one pinned-TLS connection to the PC named in an offer (pasted, or taken once from a signature-trusted provider such as DroidCommand over on-device IPC, `FleetMessages.OP_MIC_TAKE`), live audio only, no typed text/clipboard; `NetworkUseTest` pins it. Any other network use (an AI provider, an alias service) still needs the owner's explicit approval and a change to this line.
4. No `fallbackToDestructiveMigration()` on user-data databases. Pinned/saved data is never deleted to satisfy a cap
   without explicit user confirmation.
5. Backups: only JCE primitives (AES-256-GCM, PBKDF2-HMAC-SHA256), random salt+nonce per file, versioned header, no
   keys or passwords in metadata. Imports are untrusted input: bounded sizes, no path traversal, atomic apply.
6. No secrets, keystores or signing material in Git.
7. Any new persistent store (clipboard vault, snippets, prompts, provider credentials, key files) lives in
   `noBackupFilesDir` or is explicitly excluded in `res/xml/backup_rules.xml`; Android auto-backup must not carry it.
8. Version codes stay ≥ 120 (in-app restore rejects < 64) and only increase.

#### Working method (owner's instruction, 2026-10-12)
Build **phase by phase**. Each phase ends with **one pull request**; never batch two phases into one PR. The owner says
**"continue with phase implementation"** to start the next phase. When you hear that, do exactly this:

1. Read the "Phase queue" in `ROADMAP.md` and take the first item marked `next`. If the previous phase's PR is not merged
   yet (check with `mcp__github__pull_request_read`, `method: get`), stop and say so; do not start a new phase.
2. Restart the assigned branch from the latest default branch: `git fetch origin main && git checkout -B
   ccr-70296783-0teq6t origin/main`. Only do this when the previous PR is merged, so nothing unmerged is lost.
3. Recreate the environment per `BUILD.md` (SDK, `local.properties`, the `docs/build-env-mirror.gradle.kts` copy to
   `~/.gradle/init.d/` for building only). Run the baseline `./gradlew testDebugUnitTest :lib:kotlin:test assembleDebug`
   in the background and record the counts from the result XMLs.
4. Implement the phase to the Definition of done (below): pure-Kotlin core, JVM tests including failure paths, docs in the
   same commit, honest status in `ROADMAP.md`.
5. Re-run the full suite and `assembleDebug`. Commit with the attribution trailers, push to the assigned branch, and open
   the PR using `.github/PULL_REQUEST_TEMPLATE.md`. The PR must state what was **not** run (device, lint, CI).
6. Stop after the PR is open. Do not begin the next phase.
   Standing owner instruction (2026-10-24): **always open a pull request** for finished work (a phase, a docs handoff, a fix),
   and **merge it yourself once CI is green** on the PR's current head (the `build` check passed, no merge conflict, no
   unresolved red-circle review finding). Use a merge commit. Do not merge on a red, pending or conflicted head; merge `main`
   in and wait for CI again instead. Do not open PRs for work that is not finished. The owner's approval of a design decision
   is separate: a PR that changes a security invariant is only opened with the owner's explicit approval (as for item 10).
   After the merge, update `ROADMAP.md` (queue + status), `TESTING.md` counts and `CHANGELOG.md`, and this section's
   pointers, then stop and wait for "continue"; merging a phase does not start the next one.

#### Conventions
* Match surrounding code; Apache-2.0 header on new files (`Copyright (C) 2026 Victorious Keyboard Contributors`).
* Don't remove upstream copyright lines. Prefer additive changes to upstream files.
* Tests: kotest/JUnit5 under `app/src/test`. Put logic in pure Kotlin so it is testable.
* Docs are updated in the same commit as the behaviour they describe. Don't document unimplemented features as done.

#### Definition of done (per feature)
Implemented (not a stub) · unit-tested incl. failure paths · builds · docs updated · privacy invariants hold ·
honest status in `ROADMAP.md` (device validation "not run" unless actually run).

#### Known blockers
* No device/emulator → IME runtime behaviour (Termux modifiers, password fields, rotation, latency) unvalidated.
* `central.sonatype.com` snapshots are denied by egress policy; do not depend on SNAPSHOT artifacts anyway.
* Upstream licence provenance of emoji/Han data unconfirmed (`LICENSES.md`).

#### Next milestone
The next phase is the first `next` item in the "Phase queue" in `ROADMAP.md`. Device validation of Phases 3–5 (checklist in
`TESTING.md`) is the owner's to run; no AI session can do it. The in-keyboard snippet picker and dictionary packs are
merged (PR #6) and compiled, never rendered. Termux integration only if the owner asks (verify the current `RUN_COMMAND`
contract from Termux's documentation first); see `SNIPPETS.md`, `DICTIONARY_PACKS.md`, `docs/ARCHITECTURE_ASSESSMENT.md`.

Gotcha: run the whole unit-test suite (`testDebugUnitTest` and `:lib:kotlin:test`); kotest breaks under Gradle's `--tests` filter (see `TESTING.md`).
Gotcha: the `{name}` formatter used to loop forever on values containing their own placeholder; fixed in `lib/kotlin` Strings.kt (values are never re-scanned). Still prefer concatenating user text over passing it as a `stringRes` argument.

#### Upstream
`upstream` remote = `https://github.com/florisboard/florisboard.git`; baseline `0ea0481c40616b0fd6eb4cd09c57521181b9a4b6`
(tag `v0.6.0-alpha02`). Upstream's AI policy forbids AI-written contributions *to upstream*; do not prepare patches for it.

#### Victorious's standing rules (apply to every change)
- Work on a branch and open a PR. Never push to `main`.
- Never merge a PR, and never ask to merge one, until every test/check on the PR passes. Once they pass on the current head, merging is authorized (owner, 2026-10-24); see the Working method.
- Never commit secrets (API keys, tokens, keystore passwords, `.env` files, credentials).
- Don't claim something works unless it was actually tested; say what was and wasn't run.

#### Standing documentation rule

Whenever you add a feature, add new code, or merge a PR that changes behavior in this repo, you MUST:

1. Update this repo's README to mirror the change, so a reader knows what the project does now.
2. Record the change for the Fleet Guide handbook (the offline fleet to-do manual maintained by the Fleet Guide bot), so the handbook stays current.

Shared fleet standard: [victorious-fleet CLAUDE.md](https://github.com/Victorious93/victorious-fleet/blob/main/CLAUDE.md) and [fleet-manifest ROADMAP.md](https://github.com/Victorious93/fleet-manifest/blob/main/ROADMAP.md).

