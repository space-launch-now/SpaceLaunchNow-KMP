# AGENTS.md: SpaceLaunchNow-KMP

<!-- BEGIN:sln-process (source: SpaceLaunchNow-Contracts/ops/agents/public-block.md; edit it there, not here) -->
## For maintainers' agents

The maintainer's own agents follow a private process. It is in the `SpaceLaunchNow-Contracts` repo, in its `AGENTS.md`. If you can read that repo, read that file before you start and follow it.

If you cannot read it, ignore this section and follow the rules below.

## For all agents

1. **No AI attribution** in commits or pull requests: no AI `Co-Authored-By` trailer and no "Generated with ..." line.
2. **Run the checks.** Run this repo's build and tests and read the output before you say the work is done.
3. **Commits** use a one-line Conventional Commit subject.
<!-- END:sln-process -->

## This repo

## Project

Space Launch Now is a Kotlin Multiplatform Compose app (Android, iOS, Desktop, Wear OS) backed by The Space Devs Launch Library 2 (LL2) and SNAPI APIs. Indie freemium with RevenueCat billing, AdMob, Firebase, and Datadog RUM.

## Toolchain

- **JDK 21** required (JetBrains JDK recommended — Compose Hot Reload depends on it). Kotlin compiles to `JVM_11`. Unit tests need **JDK 26 or newer**: basic-ads 1.2.x ships Java 26 bytecode (`UnsupportedClassVersionError` on older JDKs); CI uses 26.
- Kotlin 2.1, Compose Multiplatform, Koin, Ktor, SQLDelight, DataStore, kotlinx-datetime/-coroutines/-serialization.
- Three Gradle modules: `:composeApp` (shared Kotlin Multiplatform library for Android, iOS and desktop; the Android target uses `com.android.kotlin.multiplatform.library`), `:androidApp` (the phone application: manifest, `MainActivity`, `MainApplication`, launcher resources, signing, Firebase plugins, R8), `:wearApp` (Wear OS standalone, same `applicationId`).
- `.env` file at repo root must exist before any build (see `.env.example`). API keys, RevenueCat keys, AdMob unit IDs, Datadog tokens, Maps key, and the debug-menu TOTP secret reach Android code through `AndroidEnvConfig` (generated from `.env` by `:composeApp:generateAndroidEnvConfig`) and manifest placeholders (`androidApp/build.gradle.kts`). The version name, version code and debug flag come from `androidApp`'s `BuildConfig` and are passed to `AndroidBuildConfig` in `MainApplication.onCreate`.

## Commands

```bash
# Generate API clients (LL2 + SNAPI). Generated sources are NOT committed —
# run after a clean checkout or after editing schema/openapi-config-*.yaml.
./gradlew openApiGenerate              # LL2 only
./gradlew generateSnapiClient          # SNAPI v4 only
./gradlew generateAllApiClients        # both

# Run / install
./gradlew installDebug                 # phone APK to device/emulator
./gradlew :wearApp:installDebug        # Wear OS APK (needs API 30+ Wear emulator)
# ./gradlew desktopRun                 # JVM desktop app (GUI): a person runs it; an agent never does
./gradlew compileKotlinDesktop         # fast desktop compile check

# iOS — open iosApp/iosApp.xcodeproj in Xcode, run iosApp scheme.
# After fresh clone or .env change: ./scripts/generate-ios-secrets.sh

# Tests
./gradlew test                         # all platforms; has no :composeApp test task, so add the next line (as CI does)
./gradlew :composeApp:desktopTest      # commonMain tests via the JVM (desktop) target
./gradlew :composeApp:testAndroidHostTest # Android host (unit) tests of the shared module
./gradlew :composeApp:desktopTest --tests "me.calebjones.spacelaunchnow.util.LaunchFormatUtilTest"
./gradlew :androidApp:lint             # Android lint (the CI lint step); the build has no ktlint task
```

An agent runs each of these under a time limit, for example `timeout 1800 ./gradlew :composeApp:desktopTest`
(see "Safety rules").

Debug builds use `applicationIdSuffix = ".kmpdebug"` (separate install slot from release).

## Safety rules

For every agent and every child brief, the board loop included:

- Every command that can block (`./gradlew`, builds, tests, emulator and `adb` commands) runs under a time limit, for
  example `timeout 1800 ./gradlew :composeApp:desktopTest`. No dev servers, watch modes or interactive commands.
- Never run a GUI app such as `./gradlew desktopRun`: it opens a window and never returns.
- Never run `git stash`: every worktree of the repo shares one stash list. Commit the work on the branch, or copy the
  diff to a scratch folder.
- Never kill a process by name (`pkill`, `killall`, `taskkill /IM`). Kill only a PID you started.
- Never run `./gradlew --stop` (or `gradlew.bat --stop`) and never kill a Gradle or Kotlin daemon: several sessions share
  one daemon. If the Kotlin daemon runs out of memory, add `-Pkotlin.daemon.jvmargs=-Xmx8g` to the Gradle command.
- Never print a secret, write one to a file or export one for the session.
- Push and merge: a worker of the board loop on a claimed task pushes its task branch and opens its PR. It never merges
  in this repo: Caleb merges (`ops/loop/OWNER.md` §6 in the Contracts repo). Never push to a default branch.

## Architecture

Target architecture is documented in `docs/architecture/ARCHITECTURE_OVERVIEW.md` and ADRs `0001`–`0006`. **Read the ADRs before any non-trivial repository or domain change.** The codebase is mid-migration to a layered architecture:

```
UI (Compose + ViewModels)
   ↓ domain types only
domain/      model/ + mapper/ + (planned) usecase/
   ↓ domain types only
data/repository/   stale-while-revalidate, returns Result<…>
   ↓
SQLDelight cache  +  Generated OpenAPI client (api.launchlibrary.*, api.snapi.*)
```

**Golden rules from ADR-0001:**
1. `me.calebjones.spacelaunchnow.api.*.models.*` may be imported **only** by `api/extensions/` and `domain/mapper/`. Everything else uses `domain/model/*`.
2. ViewModels depend on repositories (or use cases when they exist), never on mappers or API extensions directly.
3. Cache blobs should be domain JSON with a `schema_version` (in progress — see ADR-0004).

Known debt to avoid making worse: god repositories (e.g. `LaunchRepositoryImpl` ~1,400 lines), monolithic Compose screens (>1,000 lines), and the triple-nested `Result<DataResult<PaginatedResult<T>>>` wrapper. Don't add to these — split when touching them.

## Generated API client pattern

OpenAPI generates from `schema/ll_2.4.0.json` and `schema/snapi_v4.yaml` into `composeApp/src/openApiLL/` and `composeApp/src/openApiSNAPI/`. Generated methods have **70+ positional parameters** — never call them directly.

Always go through extension functions in `composeApp/src/commonMain/kotlin/me/calebjones/spacelaunchnow/api/extensions/`:

```kotlin
// ✅ Use this
launchesApi.getLaunchMiniList(limit = 10, upcoming = true, ordering = "net")

// ❌ Never this
launchesApi.launchesMiniList(null, null, null, /* …70 params… */)
```

When you need a new filter, add the parameter to the extension signature and map it through to the generated call. Do not introduce a new direct call site.

Auth: `setApiKey(...)` + `setApiKeyPrefix("Bearer")` on the generated client. Launch IDs are UUIDs (`UUID.fromString(id)` when needed).

## DI (Koin)

- `di/AppModule.kt` — ViewModels (`viewModelOf`) + repositories (`bind<Interface>()` singletons).
- `di/NetworkModule.kt` — Ktor clients with platform engines (Android/Darwin/CIO).
- `di/ApiModule.kt` — generated API client instances.
- `di/AnalyticsModule.kt`, `di/ImageLoaderModule.kt` — supporting graph.
- Platform-specific Koin setup goes through the `nativeConfig()` expect/actual pattern.

When adding a screen: register the VM in `AppModule.kt` (`viewModelOf(::FooViewModel)`) and the repository with `single { FooRepositoryImpl(...) } bind FooRepository::class`.

## UI conventions

- Add screens to the `Screen` sealed class in `navigation/Screen.kt`.
- Responsive layout switches via `isTabletOrDesktop()` between `PhoneLayout` and `TabletDesktopLayout`.
- Prefer existing components in `ui/components/` over building new ones.
- Use `LaunchFormatUtil.formatLaunchTitle(launch)` for any "LSP | Rocket Configuration" title — never roll a one-off.
- Use `DateTimeUtil` for any datetime formatting (it honors the user's UTC toggle).
- **Every new Composable gets dual previews** — light + dark — wrapped in `SpaceLaunchNowPreviewTheme()` and `SpaceLaunchNowPreviewTheme(isDark = true)`.

## Versioning & releases

`version.properties` is the single source of truth. Both phone and Wear read from it; CI bumps `versionBuildNumber` per release.

- Phone `versionCode = 1_100_000_000 + (build * 2)`
- Wear  `versionCode = 1_100_000_000 + (build * 2) + 1`

Both share `applicationId = me.calebjones.spacelaunchnow`, so wear must always outrank phone in the same release. **Never decrease a versionCode** — Play requires monotonic forever, per applicationId.

## Commits & CI

Conventional Commits are mandatory — they drive automated versioning:

- `feat:` → minor bump · `fix:`/`chore:` → patch bump · `feat!:` or `BREAKING CHANGE:` footer → major bump.
- Scopes encouraged: `feat(ui):`, `fix(api):`, `chore(deps):`.
- Don't suggest "Update files" / "Fix bug" style messages.
- Don't bump major without human review.

Workflows: `pr-validation.yml` (PRs → tests + debug APK) and `release-main.yml` (Master Deploy, manual dispatch from `main` → version bump, signed Android release to Play internal and Firebase Distribution, and the iOS build to TestFlight through `release-ios.yml`, called as a job). `release_ios=false` skips iOS (a macOS run costs ~12× Android); `release-ios.yml` also runs by hand for an iOS-only rebuild. Full details: `docs/cicd/CICD_PIPELINE.md`, `docs/cicd/HYBRID_RELEASE_STRATEGY.md`.

## No AI attribution

Never add AI attribution: no `Co-Authored-By` trailer, no "Generated with Claude Code" or "Generated by Claude Code" line, and no `claude.ai/code` session link. This holds for commits, pull requests, issue bodies and comments, on any login.

## Secrets — do not commit

`.env`, `keystore.properties`, `*.keystore`/`*.jks`, `google-services.json`, `GoogleService-Info.plist`, `iosApp/iosApp/Secrets.plist`. CI provides these via secrets/base64-encoded artifacts.

## Worktrees for agent work

A worker of the board loop gets its worktree from the coordinator, at `<code root>/SpaceLaunchNow-KMP-Main.worktrees/tasks-<n>`
(the Code root row of `ops/loop/skills/board-steward/SKILL.md` in the Contracts repo), on a branch `task-<n>-<kind>-<slug>`. It never
makes another worktree and never touches one that is not its own. Agents never use `isolation: "worktree"` in the Agent tool
call: the coordinator or the person makes the worktree by hand with `git worktree add --no-track`, then runs
`bash .claude/scripts/bootstrap-worktree.sh` inside it. A new worktree has no gitignored secret file, and the build fails
without them.

**What the script copies from the main checkout (only if missing in the worktree):**
- `.env` — required for every Gradle build
- `androidApp/google-services.json` — Firebase Android config
- `iosApp/iosApp/GoogleService-Info.plist` — Firebase iOS config
- `iosApp/iosApp/Secrets.plist` — iOS secrets (if present; generated by `scripts/generate-ios-secrets.sh` from `.env`)
- `composeApp/src/desktopMain/kotlin/me/calebjones/spacelaunchnow/util/DesktopSecret.kt` — desktop secrets

The `SessionStart` hook in `.claude/settings.json` runs the same script when a session starts inside a worktree.

**Requirement:** `.claude/settings.json` and `.claude/scripts/bootstrap-worktree.sh` must be committed to the branch the worktree is created from.

**Adding a file to the sync list:** edit the `files=(...)` array in [`.claude/scripts/bootstrap-worktree.sh`](.claude/scripts/bootstrap-worktree.sh).

**Platform:** the script runs under `bash`, which works on macOS, Linux, and Windows via Git Bash.

## Skills & docs lookup

- **`android-cli` skill** — use the `android` command-line tool for SDK management, emulator/device control, deployment, and environment diagnostics rather than hand-rolling `adb`/`sdkmanager` invocations.
- **Compose-related skills** — when working on Compose Multiplatform UI, animations, navigation, or Material 3 / Wear Compose specifics, invoke the relevant Compose skill to pull in current API docs and idioms before guessing.
- Reach for these proactively when a task touches Android tooling or Compose APIs you haven't verified — beats inventing flag names or deprecated symbols from memory.

## Useful entry points

- App startup: `androidApp/src/main/kotlin/.../MainApplication.kt`, `MainActivity.kt`; desktop `MainKt`; iOS framework exports as `ComposeApp` (static).
- Common ViewModels & state: `ui/viewmodel/`, `ui/state/`.
- Feature screens: `ui/home/`, `ui/schedule/`, `ui/detail/`, `ui/explore/`, `ui/newsevents/`, `ui/onboarding/`, `ui/subscription/`.
- Notifications & widgets: `data/notifications/`, `widgets/` (commonMain) + platform implementations under `androidMain/widgets/`, `iosApp/LaunchWidget/`.
- Wear OS app: `wearApp/src/main/` — uses Wear Compose M3, ProtoLayout tiles, complications, and DataLayer for phone↔watch sync.
- Specs in flight: `specs/<feature>/` — check tasks.md before starting work in that area.


DO NOT ADD Claude as a co-author in commits.
