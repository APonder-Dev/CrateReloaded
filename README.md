# CrateReloaded

> **Upstream:** [Hazebyte/CratePlugin](https://github.com/Hazebyte/CratePlugin) (original plugin), via the
> [Fruit-Servers/CratePlugin](https://github.com/Fruit-Servers/CratePlugin) fork. Issue history:
> [Hazebyte/CrateReloaded](https://github.com/Hazebyte/CrateReloaded/issues).

[![Version](https://img.shields.io/badge/version-2.4.4--alpha.4-orange.svg)](CHANGELOG.md)
[![Minecraft](https://img.shields.io/badge/Minecraft-1.8.8%20%E2%80%93%2026.x-orange.svg)](https://github.com/APonder-Dev/CrateReloaded/wiki/Compatibility)
[![Java](https://img.shields.io/badge/Java-8%2B-blue.svg)](#which-jar-do-i-need)
[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)](LICENSE)
[![Sponsor](https://img.shields.io/badge/Sponsor-GitHub-ea4aaa.svg?logo=githubsponsors)](https://github.com/sponsors/APonder-Dev)

A crate plugin for Paper and Spigot servers, Minecraft 1.8.8 to 26.x: key, mystery and supply crates with animated openings (CSGO, Roulette and
more), weighted rewards, previews, holograms, NPC crates (with Citizens) and a claim system for rewards that can't be
delivered right away. Other plugins can build on it through the [developer API](https://github.com/APonder-Dev/CrateReloaded/wiki/Developer-API).

This is a maintained modernization of [Hazebyte's CrateReloaded](https://github.com/Hazebyte/CratePlugin), built on
the [Fruit-Servers fork](https://github.com/Fruit-Servers/CratePlugin). It keeps the plugin name, commands, data
folder and configuration format, so existing `config.yml`, crate files (`crates/*.yml`) and claim files keep working.

---

## Which jar do I need?

From 2.4.1 there is **one jar for every version**: `CrateReloaded-2.4.4-alpha.4.jar`. It runs on Paper, Spigot and Folia
from Minecraft 1.8.8 to 26.4.1, on whatever Java your server already uses (8 or newer). Holograms work with
DecentHolograms, HolographicDisplays (2.x and 3.x), FancyHolograms (Java 21+) or CMI. From 2.4.4-alpha.2, servers on
Minecraft 1.19.4 and newer also get built-in holograms when none of those is installed.

On Minecraft 1.8 there is no particle API, so particle effects are skipped; crate sounds and the other
particle-free effects still play. Servers newer than 26.4.1 start with a warning that the version is untested.

### Tested status

| Version | Status |
|---|---|
| Paper 26.4.1 (build 84, alpha), Spigot 26.4.1 (build 4680) | 2.4.4-alpha.4 jar on a real server: starts without the untested-version warning, loads all 12 test crates (one with 105 rewards), shows built-in holograms, simulates openings, reloads, restarts and stops cleanly |
| Paper 26.4 (build 67, alpha), Spigot 26.4 (build 4677) | 2.4.4-alpha.1 jar on a real server: starts without the untested-version warning, loads all 14 test crates (one with 105 rewards), simulates openings, lists crates, reloads and stops cleanly. DecentHolograms 2.10.2 does not load on 26.4 yet, so holograms need another hologram plugin there; from 2.4.4-alpha.2, built-in holograms are used instead (tested on Paper 26.4 build 67 and Spigot 26.4 build 4677) |
| Paper 26.3 | 2.4.3 jar on a real server: starts, loads all 14 test crates (one with 105 rewards), lists crates, reloads and stops cleanly |
| Folia 26.3 (build 31) | 2.4.4-alpha.4 jar on a real server: loads all 12 test crates, shows built-in holograms in two regions, simulates openings, reloads, restarts and stops cleanly |
| Folia 26.3, 1.21.11 | 2.4.2 code on a real server: starts with crates bound to blocks in different regions, runs commands, simulations and reloads, and stops cleanly |
| Paper 26.3 | 2.4.2 code under load: 5,000 claims written in 10 seconds with no tick over 51 ms, and 20 reloads in a row with stable memory |
| Paper 1.8.8, 1.12.2, 1.16.5, 1.20.4, 1.21.11, 26.3 | 2.4.1 universal jar: starts, loads crates, binds a crate block, runs commands and reloads cleanly, with HolographicDisplays 2.x/3.x or DecentHolograms |
| Spigot 1.8.8, 1.12.2, 1.16.5, 1.20.4, 1.21.11 | Same as above |
| Paper 1.20.4, 1.21.11, 26.1.2 | Also passed in-game tests on the 2.4.0 per-version jars (crate openings of every type, an attempt to take items from an animation, quitting mid-animation, offline gives) |
| Other Paper and Spigot versions from 1.8.8 to 26.x | Not yet tested on a real server; checked in CI against the 1.8.8, 1.12.2, 1.16.5, 1.20.4, 1.21.11, 26.3, 26.4 and 26.4.1 APIs |
| Newer than 26.4.1 | Starts with a warning that the version is untested |

Each row names the build it was tested with; later releases only add fixes and features on top. Hologram plugins
were last tested with the 2.4.1 jar, and most in-game tests date from the 2.4.0 jars. Details and known gaps: [Compatibility](https://github.com/APonder-Dev/CrateReloaded/wiki/Compatibility).

---

## What changed in 2.4.0

Highlights. The full list is in [CHANGELOG.md](CHANGELOG.md).

- **No more lost or doubled rewards.** Each animated opening's prize is saved as a claim before the animation
  starts and paid out exactly once, even if the player quits, rejoins, the plugin reloads or the server crashes
  (#540, #496).
- **No item duplication from crate menus.** Clicks and drags in every crate GUI are blocked, even when another
  plugin un-cancels them (#475, #573).
- **Claims are safer.** Claims written by 2.3.8 can be claimed again (#600). Claim file errors after
  `/cr claim all` are gone (#601), and a claim that can't be read is kept on disk instead of deleted.
- **Correct stacks.** Unstackable rewards (totems, armour, shulker boxes) go one per slot (#486).
- **`/cr give all <crate> [n] offline`** now puts the crates in each online player's `/cr claim` (#445, #524).
- **Version fixes.** `hide:true` items no longer crash on 26.x. Potions and enchantments resolve on every
  version. The NBT library that warned on every crate open was removed (#599).
- **Smaller fixes.** `{player-name}` works in `item:` rewards (#586). `{date}` works in the claim menu (#610).
  `{month}` is 1–12. The CSGO_REVERSE start frame is fixed (#536). There is an optional `crate.private-sounds`
  setting (#597), and the preview-menu title is read from `crate.menu`.

> **Upgrading from 2.3.x:** your configuration is not rewritten. One visible change: the preview menu title now
> comes from `crate.menu` in `config.yml`, as documented. Older versions read an undocumented `crate.name` key
> and ignored `crate.menu`.

---

## Configuration and commands

Everything is configured in `plugins/CrateReloaded/config.yml` and the crate files in `crates/`. Full documentation:
[the wiki](https://github.com/APonder-Dev/CrateReloaded/wiki). The original documentation still
applies: [crate.hazebyte.com](https://crate.hazebyte.com/).

New or changed options in 2.4.0:

| Key | Default | Meaning |
|---|---|---|
| `crate.menu` | `'Menu'` | Preview menu title (now actually used) |
| `crate.hotbar` | `false` | Allow moving crate items with hotbar number keys |
| `crate.private-sounds` | `false` | Crate sounds are heard only by the player opening the crate |

Changed command:

```
/cr give all <crate> [amount] [online|offline]   # offline = into each online player's /cr claim
```

---

## Getting help

- **Questions:** [Discussions Q&A](https://github.com/APonder-Dev/CrateReloaded/discussions/categories/q-a)
- **Bugs:** [bug report form](https://github.com/APonder-Dev/CrateReloaded/issues/new?template=bug_report.yml)
- **Won't start, or clashes with a server version or plugin:** [compatibility report](https://github.com/APonder-Dev/CrateReloaded/issues/new?template=compatibility.yml)
- **Wrong or missing message in a language:** [translation form](https://github.com/APonder-Dev/CrateReloaded/issues/new?template=translation.yml)
- **Ideas:** [Discussions Ideas](https://github.com/APonder-Dev/CrateReloaded/discussions/categories/ideas)
- **Security problems:** report them [privately](https://github.com/APonder-Dev/CrateReloaded/security/advisories/new), never in a public issue ([SECURITY.md](SECURITY.md))
- **Docs:** [the wiki](https://github.com/APonder-Dev/CrateReloaded/wiki), including [FAQ and Troubleshooting](https://github.com/APonder-Dev/CrateReloaded/wiki/FAQ-and-Troubleshooting)

New issues are labelled from the form and reviewed. A fixed issue gets `awaiting feedback` and stays open until the
reporter confirms the fix works. [Contributing](https://github.com/APonder-Dev/CrateReloaded/wiki/Contributing) on the
wiki explains each step.

## Contributing

Everyone is welcome to help: answering questions, improving the wiki, translating messages or sending pull requests.
[CONTRIBUTING.md](CONTRIBUTING.md) has the details. In short:

1. Fork, branch off `main`, and keep each pull request to one fix or feature, with tests.
2. Run `mvn -pl bukkit,common,nms spotless:apply` and `mvn verify` before pushing.
3. Add a line under `## [Unreleased]` in [CHANGELOG.md](CHANGELOG.md) for anything a server owner would notice.
4. Link issues with `Refs #123`, not `Fixes #123`, so they stay open until the fix is confirmed.

Issues marked `good first issue` or `help wanted` are a good place to start. Everyone taking part follows the
[code of conduct](CODE_OF_CONDUCT.md).

## Supporting the project

CrateReloaded is free and open source. If it helps your server, you can support its development through
[GitHub Sponsors](https://github.com/sponsors/APonder-Dev). Every contribution helps keep it updated for new
Minecraft versions.

## Usage statistics

CrateReloaded reports anonymous usage statistics to bStats: server and player counts, how many crates and rewards
are set up, and which crate types and animations are used. The same data goes to this fork's page,
[CrateReloaded-Ext](https://bstats.org/plugin/bukkit/CrateReloaded-Ext/35751), and to the original plugin's page,
[CrateReloaded](https://bstats.org/plugin/bukkit/CrateReloaded/1661), so the original's long-running history continues.
Server owners can turn this off for every plugin by setting `enabled: false` in `plugins/bStats/config.yml`.

[![bStats](https://bstats.org/signatures/bukkit/CrateReloaded-Ext.svg)](https://bstats.org/plugin/bukkit/CrateReloaded-Ext/35751)

## Building from source

### Requirements

- Maven 3.9+
- JDK 25 (the jar is Java 8 bytecode; its FancyHolograms support is compiled for Java 21)
- Python 3 for the checks below (optional)

### Build the jar

```bash
mvn -Puniversal package
```

The jar is written to `bukkit/target/CrateReloaded-<version>.jar`. To confirm it loads on Java 8 (bundled libraries
included), run:

```bash
python3 scripts/check-bytecode.py bukkit/target/CrateReloaded-2.4.4-alpha.4.jar 8 --allow com/hazebyte/crate/cratereloaded/provider/holographic/fancy/
```

### Tests

The plugin's tests need MockBukkit, which exists for 1.21+ only, so they run with the universal jar's classes on
the 1.21.11 and 26.3 APIs (after `mvn -Puniversal install`):

```bash
scripts/cross-version-test.sh mc121 1.21.11-R0.1-SNAPSHOT -Deffectlib.paper.api.version=1.21.11-R0.1-SNAPSHOT  # JDK 21
scripts/cross-version-test.sh mc26 26.3.build.249-stable                                                       # JDK 25
```

Older versions are covered by `scripts/api-scan.py`, which checks every server-API reference in the jar against
each version's API (see [Building from Source](https://github.com/APonder-Dev/CrateReloaded/wiki/Building-from-Source)). The `mc26`, `mc121` and `mc120` profiles still build per-version jars and
run their own test suites. CI runs the lint, the tests and the universal jar checks on every push and pull request.

Each CI job keeps its own Maven cache, so a normal run downloads almost nothing; after a `pom.xml` change the next run
downloads everything once. Maven Central is listed before the plugin repositories in `pom.xml`, and
[`.mvn/maven.config`](.mvn/maven.config) retries a download up to 6 times when a server answers
`429 Too Many Requests`. CI runs the formatter by its full plugin name, which skips Maven's plugin-list lookups on
Maven Central, and Dependabot keeps the GitHub Actions up to date. If a job still fails on a download
(`Could not transfer artifact` or `Could not resolve`),
re-run it: the change itself is fine. See
[Building from Source](https://github.com/APonder-Dev/CrateReloaded/wiki/Building-from-Source#downloads-and-rate-limits).

### Code style

[Spotless](https://github.com/diffplug/spotless) with Palantir Java Format:

```bash
mvn -pl bukkit,common,nms spotless:check   # check (the same check CI runs)
mvn -pl bukkit,common,nms spotless:apply   # fix
```

---

## Project layout

| Module | Contents |
|---|---|
| `bukkit` | The plugin itself; version differences live in `com.hazebyte.crate.cratereloaded.compat` |
| `api` | CrateReloadedAPI, the public developer API (MIT), see [api/README.md](api/README.md) |
| `common`, `utils` | Shared code bundled into the plugin |
| `effectlib` | Vendored [EffectLib](https://github.com/elBukkit/EffectLib) (MIT) for crate effects |
| `cmi-stub` | Compile-time stubs for optional CMI hologram support (not shipped) |
| `nms` | Placeholder for server-internal adapters; currently empty |

Documentation: [the wiki](https://github.com/APonder-Dev/CrateReloaded/wiki).

---

## Licence

CrateReloaded is licensed under the **GNU General Public License v3.0**; see [`LICENSE`](LICENSE). The original
Hazebyte README advertised GPLv3 but never included the licence text; this fork adds it.

Bundled components keep their own licences: the `api` module is MIT (© 2019 Hazebyte, `api/LICENSE`) and the
vendored EffectLib is MIT (`effectlib/LICENSE`). The GPL and both MIT texts ship inside the plugin jar.

## Credits

Original plugin by [Hazebyte](https://github.com/Hazebyte). Paper 26.x modernization by RebornIV
([Fruit-Servers](https://github.com/Fruit-Servers/CratePlugin)). Multi-version builds, fixes and test tooling in
this fork by Anthony Ponder.
