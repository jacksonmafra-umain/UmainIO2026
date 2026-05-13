# Using the Android CLI + Agent Skills

This page is the **usage** companion to [`docs/SETUP.md`](SETUP.md).
SETUP covers how to install the toolchain; this one walks through how
to actually drive the project once everything is wired.

## Mental model

```
   ┌───────────────────────────┐
   │   You (natural language)  │
   └─────────────┬─────────────┘
                 │
   ┌─────────────▼─────────────┐         reads at startup
   │   Skills-compatible agent │ ─────►  .skills/<name>/SKILL.md
   │   (Android CLI / Gemini   │         (frontmatter only)
   │    CLI / Claude Code /    │
   │    Copilot / Codex / …)   │ ─────►  loads full body only when
   └─────────────┬─────────────┘         a task matches `description`
                 │
                 ▼ executes shell snippets, runs ./gradlew, calls adb,
                 ▼ etc., as instructed by the activated skill
   ┌───────────────────────────┐
   │       This repo          │
   │       (your codebase)     │
   └───────────────────────────┘
```

Three surfaces collaborate:

1. **Android CLI** (`android`) — Google's terminal front-door for
   agent-driven Android development. Owns `android init`,
   `android info`, `android skills list / add`. Config lives at
   `~/.androidrc`.
2. **Agent Skills** — folders under `.skills/` containing `SKILL.md`
   files. The frontmatter's `description` is the trigger; the body
   is the procedure. Same open-standard format that Android CLI,
   Gemini CLI, Claude Code, Copilot, Codex, and Cursor all read.
3. **App Functions** — typed entry points on
   `BaseUmainAppFunctionService` that the system AI assistant invokes
   directly on the user's behalf (see [`APPFUNCTIONS.md`](APPFUNCTIONS.md)).
   Skills tell the *developer's* agent **how to build, test, and
   debug** those functions; the assistant on the user's device
   **calls** them at runtime.

## Triggering a skill

Skills load by intent, not by command name. You don't type
`/android-build` — you describe what you want and the agent matches
the request against each skill's `description`.

Compare:

| You say…                                       | Skill that fires             |
|------------------------------------------------|------------------------------|
| "Can you check my Android setup?"              | `android-toolchain-check`    |
| "Make sure the app still builds."              | `android-build`              |
| "Push the latest build to my phone."           | `android-install`            |
| "What functions does this app expose to Gemini?" | `android-appfunctions-schema` |
| "The widget is showing stale data."            | `android-widget-refresh`     |

Some agents (Android Studio, Copilot) also let you invoke a skill
explicitly with `@skill-name` in their chat surface — useful when the
agent picks the wrong skill or you want to be specific.

## Walkthrough: the five shipped skills

### 1. `android-toolchain-check`

**You:** "I just cloned this repo on a new laptop. Can you make sure
my Android toolchain is ready?"

**The agent will:**
- Run `./setup.sh --check`.
- Read the ✓ / ! / ✗ output for `java`, the SDK root, `sdkmanager`,
  `adb`, and each required SDK component.
- Report a summary back.
- **Not** install anything without your confirmation — the skill's
  body explicitly tells the agent to ask first because `sdkmanager`
  accepts Android SDK licences on your behalf.

If the agent reports missing components, follow up with: "Go ahead
and install them." The agent will switch to the install path
(`./setup.sh` without `--check`) and stream the sdkmanager output.

### 2. `android-build`

**You:** "Make sure it still compiles."

**The agent will:**
- Run `./gradlew :app:assembleDebug`.
- Read the build log, filtering for the project's known
  false-positive patterns:
  - Compose Remote's "Calling a UI Composable …" warning is
    ignored.
  - The `org.jetbrains.kotlin.android` deprecation is informational.
- On failure, summarise the first real error and propose a fix
  rooted in the cause (no `--ignore-error` workarounds).

The skill explicitly tells the agent **not** to install the APK —
that's the next skill's job, so the two compose cleanly.

### 3. `android-install`

**You:** "Push the build to the device."

**The agent will:**
- Run `adb devices` and verify at least one line ends in `device`.
- If nothing's plugged in, walk you through enabling USB debugging
  or starting the bundled AVD
  (`emulator -avd UmainIO2026_API37`).
- Run `./gradlew :app:installDebug`.
- Launch the activity via
  `adb shell am start -n com.umain.io2026/.MainActivity`.

The skill carries a hard guard: never call
`pm clear com.umain.io2026` without explicit confirmation — that
wipes the saved Credential Manager record, the loyalty balance, and
the active order stage.

### 4. `android-appfunctions-schema`

**You:** "Show me the App Functions schema that ships in the APK."

**The agent will:**
- Resolve the APK path with `adb shell pm path com.umain.io2026`.
- `adb pull` the base APK to `/tmp/umain.apk`.
- Run `unzip -p /tmp/umain.apk assets/umain_app_functions.xml | xmllint --format -`.
- Print the schema and call out the three functions
  (`getRewardsBalance`, `getOrderTrackingStatus`,
  `advanceOrderStage`) plus their KDoc descriptions.

If the schema is **absent** from the APK, the skill tells the agent
the diagnostic ("KSP didn't run — likely the `id("com.google.devtools.ksp")`
plugin or the `ksp(libs.androidx.appfunctions.compiler)` dependency
went missing"). That's the same path
[`APPFUNCTIONS.md`](APPFUNCTIONS.md) describes, codified into a skill
the agent runs unattended.

### 5. `android-widget-refresh`

**You:** "The rewards widget is showing my old balance — refresh it."

**The agent will:**
- Broadcast `android.appwidget.action.APPWIDGET_UPDATE` so the
  AppWidget host re-binds every provider.
- If that doesn't help, launch the app + send `KEYCODE_HOME` so the
  `UserRepository` / `OrderTrackingRepository` bootstrap path runs
  and the StateFlow re-emits.
- Suggest the manual remove-and-re-add workflow only as a last
  resort (no `adb` substitute exists for that step).

The skill explicitly warns against `pm clear com.umain.io2026` as a
"fix" — it nukes session state and the user has to re-register a
credential.

## Authoring a new skill

Say you want a skill that runs the Skydoves stability check.

**Step 1** — create the folder:

```bash
mkdir -p .skills/android-stability-check
```

**Step 2** — write the `SKILL.md`. The frontmatter only needs `name`
and `description`. Treat the description like a one-line search query
the agent will match against the user's intent:

```markdown
---
name: android-stability-check
description: Validate Compose parameter stability against the saved
  Skydoves baseline. Trigger when the user says "run the stability
  check", "did stability regress?", or after changes to a screen
  composable's parameters.
---

# Verify Compose stability

1. From the repo root, run:

   \`\`\`bash
   ./gradlew :app:debugStabilityCheck
   \`\`\`

2. If the task fails with a stability drift, ask the user whether to
   refresh the baseline:

   \`\`\`bash
   ./gradlew :app:debugStabilityDump
   \`\`\`

3. Surface the diff at `app/stability/` so the user can see which
   parameter regressed and where.
```

**Step 3** — verify the agent sees it:

```bash
android skills list | grep android-stability-check
# or, in Claude Code / Gemini CLI, just trigger it with a matching prompt
```

**Step 4** — commit it. Skills live alongside the source so the
behaviour ships with every clone.

**Step 5** — (optional) cross-link the new skill from
[`.skills/README.md`](../.skills/README.md) so contributors find it.

## Optional: scripts, references, assets

`SKILL.md` is the only required file. The Agent Skills open standard
lets a skill bundle:

```
.skills/<name>/
├── SKILL.md          # required
├── scripts/          # executable helpers the skill invokes
│   └── run.sh
├── references/       # docs the skill cites
│   └── overview.md
└── assets/           # templates, fixtures, sample data
    └── sample.json
```

Reference them from the `SKILL.md` body with relative paths
(`scripts/run.sh`, `references/overview.md`, …) and the agent will
read them on demand.

## Cross-agent compatibility

Because the Agent Skills format is open
([agentskills.io](https://agentskills.io/specification)), every skill
in `.skills/` works with:

| Agent             | Where it lives  | How it picks up `.skills/` |
|-------------------|-----------------|----------------------------|
| Android CLI       | terminal        | `android skills list` reads the project's `.skills/` directly when the CWD is the repo root |
| Gemini CLI        | terminal        | Same `.skills/` directory; documented in geminicli.com/docs/cli/skills |
| Claude Code       | terminal / IDE  | Reads `.skills/` (and `.claude/skills/` for Claude-specific add-ons) |
| Copilot           | VS Code         | Reads `.skills/`; auto-trigger via description match |
| Cursor / Codex / Codex / OpenCode | varies | All read the open-standard layout |

Writing a skill once means every reviewer using a different agent
gets the same behaviour. That's the bet — and why we ship `.skills/`
instead of `.claude/skills/` even when working from Claude Code.

## Skills × App Functions × Android CLI — how they fit

```
.skills/ → drives the developer agent
                                                       (this guide)
android-build, android-install,
android-appfunctions-schema, …
                       ▲
                       │
                       │ pull / extend / commit
                       │
       ┌───────────────┴───────────────┐
       │  BaseUmainAppFunctionService  │
       │  (@AppFunction methods)       │
       └───────────────┬───────────────┘
                       │
                       │ KSP generates
                       ▼
       UmainAppFunctionService + umain_app_functions.xml
                       │
                       │ installed inside the APK
                       ▼
       ┌─────────────────────────────────┐
       │  System AI assistant (Gemini)   │
       │  reads the schema, picks the    │
       │  matching function on user      │
       │  intent, calls it via           │
       │  AppFunctionManager             │
       └─────────────────────────────────┘
```

Two different agent surfaces:

- **Developer-side agent** (Android CLI / Gemini CLI / Claude Code)
  reads `.skills/` to know how to build, test, and debug the app.
- **End-user-side assistant** (Gemini on the phone) reads
  `umain_app_functions.xml` to know what the app can do when the
  user asks for it ("what's my rewards balance?" →
  `getRewardsBalance`).

Both surfaces use typed entry points + KDoc-derived descriptions to
ground the model in real procedures rather than hallucinated steps.
The two systems are complementary: skills package
**developer** procedures, App Functions expose **runtime**
capabilities.

## Troubleshooting

- **`android skills list` is empty** — the CLI looks at the CWD's
  `.skills/`; run from the repo root.
- **Skill activates on the wrong prompt** — the `description` is the
  matcher; tighten it with explicit trigger phrases ("Trigger when
  the user says X"). Each shipped skill follows that pattern as a
  reference.
- **Skill loads but the agent runs commands you don't want** — the
  body is the contract. Add explicit guards ("Do **not** run
  `pm clear` without confirmation") and the agent will respect them.
- **Conflicting behaviour across agents** — most discrepancies are
  in how the agent *picks* a skill, not how it executes one. If
  Gemini and Claude pick different skills for the same prompt,
  refine the `description` until they converge.

## References

- [Android CLI overview](https://developer.android.com/tools/agents/android-cli)
- [Android Skills guide](https://developer.android.com/tools/agents/android-skills)
- [Agent Skills specification](https://agentskills.io/specification)
- [`SETUP.md`](SETUP.md) — toolchain install + adb recipe sheet.
- [`APPFUNCTIONS.md`](APPFUNCTIONS.md) — the App Functions surface
  the system assistant calls at runtime.
