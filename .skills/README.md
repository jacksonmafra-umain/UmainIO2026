# Agent Skills — `.skills/`

This directory holds project-scoped **Agent Skills** in the
[open-standard format](https://agentskills.io) — the same layout
Google's [Android Skills](https://developer.android.com/tools/agents/android-skills)
guidance recommends and that the Android CLI's `android skills add`
recognises.

Each subfolder is a single skill containing a `SKILL.md` file with
YAML frontmatter (`name`, `description`) plus the procedure the agent
should follow when the skill triggers. Skills are progressive-disclosure:
the agent loads just the name + description at startup and reads the
full body only when a task matches.

The same files are loaded by every skills-compatible agent — Android
CLI, Gemini CLI, Claude Code, GitHub Copilot, Codex, Cursor, etc. —
so writing a skill once works across them all.

## Skills shipped with this repo

| Skill                            | When to use it                                                                       |
|----------------------------------|--------------------------------------------------------------------------------------|
| `android-toolchain-check`        | Read-only `./setup.sh --check` runner — verify the host before any first build.      |
| `android-build`                  | `./gradlew :app:assembleDebug` with the project's known false-positive warnings.     |
| `android-install`                | Sideload + launch on a connected device or emulator.                                 |
| `android-appfunctions-schema`    | Pull `assets/umain_app_functions.xml` out of the installed APK and pretty-print.     |
| `android-widget-refresh`         | Force-redraw the rewards + order-tracking Glance widgets.                            |

## Authoring a new skill

```
.skills/<your-skill-name>/
├── SKILL.md          # required — frontmatter + instructions
├── scripts/          # optional — executable code the skill can invoke
├── references/       # optional — docs the skill cites
└── assets/           # optional — templates / fixtures
```

The frontmatter only needs `name` and `description`:

```markdown
---
name: my-new-skill
description: One-line, intent-matching summary. The agent uses this to
  decide when to activate the skill, so write it from the user's
  perspective ("trigger when the user says X").
---

# Body
Step-by-step instructions go here.
```

Once your `SKILL.md` lands, the Android CLI picks it up the next time
the agent runs:

```bash
android skills list
```

References:
- [Agent Skills specification](https://agentskills.io/specification)
- [Android Skills guide](https://developer.android.com/tools/agents/android-skills)
- [Catalog of community skills](https://goo.gle/android-skills)
- [`docs/AGENT_SKILLS.md`](../docs/AGENT_SKILLS.md) — usage guide
  with per-skill walkthroughs and an authoring recipe.
- [`docs/SETUP.md`](../docs/SETUP.md) — Android CLI install + the
  `./setup.sh --android-cli` wire-up step.
