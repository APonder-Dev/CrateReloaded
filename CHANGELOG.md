# Changelog

All notable changes to CrateReloaded are documented here. Versions continue the existing release line.

## [2.4.4-beta.1] — 2026-12-29

The first beta for Minecraft 26.4, now that Paper's 26.4.1 builds have moved from alpha to beta. The plugin is
unchanged since 2.4.4-alpha.4. Tested on Paper 26.4.1 build 94, Spigot 26.4.1 build 4682 and Folia 26.3 build 31. Use
2.4.3 on production servers that are not on 26.4.

### Build
- CI compiles against Paper 26.4.1 build 94 (beta) and scans its API.
- The `utils` module no longer asks for the newest TestNG, which none of its tests use. A new TestNG beta that needs
  Java 21 broke the Java 17 build, and TestNG had kept the module's 32 JUnit tests from running. They run now.

## [2.4.4-alpha.4] — 2026-12-23

A fourth pre-release for Minecraft 26.4, with a fix for Folia. Tested on Folia 26.3 build 31, Paper 26.4.1 build 84 and
Spigot 26.4.1 build 4680. Use 2.4.3 on production servers that are not on 26.4.

### Fixed
- Folia: stopping the server with built-in holograms loaded logged "Error occurred while disabling CrateReloaded" and
  skipped the rest of the plugin's shutdown. Folia has already closed its regions at that point, so the holograms are
  now left to go with the server; they are never saved. Crate claims were already saved before the error. This
  affected 2.4.4-alpha.2 and 2.4.4-alpha.3.

## [2.4.4-alpha.3] — 2026-12-23

A third pre-release for Minecraft 26.4, now covering 26.4.1. Tested on Paper 26.4.1 build 84 and Spigot 26.4.1 build
4680. Use 2.4.3 on production servers that are not on 26.4.

### Changed
- Minecraft 26.4.1 is supported: it no longer starts with the "untested version" warning, which the earlier alphas
  show there because their range ended at 26.4. The plugin compiles against the Paper 26.4.1 API with no new
  warnings, and CI also checks every server-API call against the Paper and Spigot 26.4.1 APIs.

## [2.4.4-alpha.2] — 2026-12-15

A second pre-release for Minecraft 26.4, with built-in holograms and the hologram colour fix. Built-in holograms
were tested on Paper 26.4 build 67, Spigot 26.4 build 4677 and Folia 26.3 build 31. Use 2.4.3 on production servers
that are not on 26.4.

### Added
- Built-in holograms: crate holograms without a hologram plugin, as text display entities, on Minecraft 1.19.4 and
  newer. They are used when `hologram-plugin` is `BuiltIn`, or when the configured hologram plugin isn't available
  and no other supported one is installed (for example on 26.4, where DecentHolograms doesn't start yet). The
  entities are never saved with the world, so nothing is left behind after a restart or crash, and they come back
  when their chunk loads again. On older servers nothing changes. `hologram-plugin: none` still turns holograms off.

### Fixed
- `<rainbow>` and `<gradient>` hologram lines stayed still: reading a crate's hologram text replaced the lines as
  written with their formatted colours, so the colour animation found nothing left to move. This affected every
  hologram plugin. The lines as written are now kept.

## [2.4.4-alpha.1] — 2026-12-14

A pre-release for testing Minecraft 26.4, which Paper and Spigot still publish as alpha builds. Tested on Paper
26.4 build 67 and Spigot 26.4 build 4677. Use 2.4.3 on production servers that are not on 26.4.

### Added
- Update notice: when the server starts and every 6 hours, the plugin looks for a newer release on GitHub. A newer
  release is logged once in the console with its download link, and players with the new `cr.update` permission
  (ops by default) are told when they join. Clicking that chat message opens the release page, and hovering over
  it says so. Nothing is downloaded or installed. `update-check: false` in
  `config.yml` turns it off; it is on when the setting is missing. Servers on a pre-release such as
  2.4.4-alpha.1 are told when the matching release (2.4.4) is out; development builds (`-SNAPSHOT`) are not.

### Changed
- Minecraft 26.4 is supported on Paper and Spigot: it no longer starts with the "untested version" warning. The
  plugin compiles against the 26.4 API with no new warnings, and CI checks every server-API call against the Paper
  and Spigot 26.4 APIs. The unit tests still run on the 26.3 API, because MockBukkit has no 26.4 version yet.
  DecentHolograms 2.10.2 does not load on 26.4 yet, so holograms there need another hologram plugin.

### Build
- Maven Central is now asked before the Minecraft plugin repositories, which halves a build without a Maven cache
  (about 4 minutes down to 2 in a test).
- `.mvn/maven.config` makes Maven retry a download up to 6 times, waiting 10 seconds and more between tries, when a
  server answers `429 Too Many Requests` or `503`. Maven Central rate-limits busy CI machines, and the default
  retries gave up after about 30 seconds.
- CI: each job keeps its own Maven cache. They used to share one that the Lint job saved first with almost nothing
  in it, so every test job downloaded all dependencies on every run and failed whenever Maven Central was busy. Jobs
  now finish in under 2.5 minutes.
- CI: Lint calls the formatter by its full plugin name, which skips Maven's daily plugin-list lookups on Maven
  Central. Rate limiting on those lookups once made Lint take 7 minutes instead of under 20 seconds.
- CI: the GitHub Actions used by the workflows are kept up to date by Dependabot.

## [2.4.3] — 2026-12-10

### Fixed
- `confirmation.enabled: true` in a crate file was ignored, so the confirmation menu never opened and the crate
  opened straight away. The setting is now read when crates load.
- In creative mode, clicking *Yes* in the confirmation menu said "You do not have a key" when the key was in the
  inventory but not in the hand. *Yes* now finds the key the same way clicking the crate does.
- A crate with more than 54 rewards (random and constant together) did not load: the log said
  "Preview slots cannot exceed 54" and the crate was missing (GitHub #2). Such crates load again, and the preview
  shows 45 rewards a page with *Next* and *Back* buttons. `preview.rows` above 6 is still refused.

## [2.4.2] — 2026-12-03

Feature requests and bugs from the [original plugin's issue tracker](https://github.com/Hazebyte/CrateReloaded/issues)
(issue numbers below are from there).

### Added
- **In-game reward editor** (#570): `/crate edit <crate>` (`cr.edit`, ops by default), also under *Edit rewards* in
  `/crate admin menu`. Click a reward to change its chance (left/right +1/-1, with shift +10/-10), press the drop key
  to remove it, and click an item in your own inventory to add it as a reward. *Save* writes the crate's
  `reward.rewards` list back to its file and reloads the plugin. Other lines are kept exactly as written. Crates
  that use the `rewards:` section format are still edited in the file. On servers before 1.18.1, saving drops the
  comments in that crate file.
- **Folia support** (#592). All scheduled work runs on Folia's region, entity and global schedulers; elsewhere
  nothing changes. On Folia, crate particle effects (EffectLib) are off, with one log line. Tested on Folia 26.3
  and 1.21.11 with crates bound to blocks in different regions.
- **Claims in a database** (#556): `claim.storage.type` is `yaml` (the default, as before), `sqlite` (one
  `claims.db`) or `mysql` (shared by several servers). Existing YAML claims are not moved. If the database can't be
  reached, claims fall back to YAML with a warning.
- **Open requirements** (#562, #444): `open-permission` limits who can open a crate, and `open-cost` makes one
  opening take several keys, experience levels or money (Vault).
- **Reward tags:**
  - `require-permission:(node)`: only players with the permission can win the reward (#378). With
    `preview.hide-unavailable: true` the preview leaves out rewards the viewer can't win.
  - `win-effect:(key)`: plays the crate's effect with that key when the reward is won. Effects with
    `category: PRIZE` play only this way (#529).
  - Developer API: other plugins can register their own reward tags with `RewardTags.register` (#565).
  - Also in the API: `Crate.getOpenPermission`, `getPreviewLore` and `isPreviewHideUnavailable`,
    `Reward.getCustomTags`, and `CrateRegistrar.getCrate(item, preferred)` for keys shared by several crates.
    All have defaults, so existing implementations keep compiling.
- **Preview:** `preview.lore` adds lines to every reward, in the preview only (#571). `preview.buttons` adds buttons to
  the bottom row that run player or console commands or send a message (#528).
- **Commands:**
  - `/crate open <player> <crate>` also works for offline players: they get the rewards as a claim (#587).
  - `/crate simulate <crate> [openings]` (`cr.simulate`) opens a crate many times without giving anything. It shows
    how often each reward was won and saves a CSV in `simulations/`.
  - `/crate toggle [on|off]` (`cr.toggle`, everyone by default) hides crate broadcasts for that player (#572).
  - `/crate remove` and its new alias `/crate unset` work without a crate name. With several crates on the block,
    the chat lists them to click (#479, #501).
- **Text:**
  - MiniMessage (`<gradient:red:gold>`, `<#ff8800>`) in all crate text on Paper 1.18.2+ (#547).
  - Hologram lines with `<rainbow>` or `<gradient>` animate on Paper 1.18.2+ (`crate.hologram.animation-speed`, #584).
  - PlaceholderAPI placeholders in reward commands, items, messages and preview items (#500).
  - `{item}` in `message.broadcast` names every reward of the opening, not only the first (#485).
- **Settings:** `message-cooldown` stops repeated "need a key"/"inventory full" messages from flooding chat (#518).
  `give-console-output` (`all`, `failures`, `none`) quiets `/crate give` in the console (#464).
- **Animations** keep their pace when the server is below 20 TPS (`crate.lag-compensation`, on by default, #546).
  The frames and the prize are unchanged.

### Fixed
- A key shared by several crates opens the crate set on the clicked block, not the first crate found (#538).
- Potions with custom effects are named after their first effect instead of showing as "Water Bottle", which is
  what Bedrock players saw (#566).
- In `/crate admin menu`, clicking an item in your own inventory no longer presses the menu button in the same slot.

### Performance
- Crate lookups on every click and item interaction skip plain items, and remember items that are no crate (#604).
- Opening a crate takes about half the time: messages without placeholders (such as an empty `broadcast`) no longer
  build every reward's item name, and `{money}` asks the economy plugin only when a message uses it.
- `/crate simulate` with more than 1000 openings runs a few milliseconds per tick instead of freezing the server
  (100,000 openings: under a second, no tick over 25 ms).
- SQLite claim storage writes about 10 times faster (WAL journal).

## [2.4.1] — 2026-12-01

**One jar for every version:** `CrateReloaded-2.4.1.jar` runs on Paper and Spigot from Minecraft 1.8.8 to 26.3, on
Java 8 or newer. It replaces the three per-version jars of 2.4.0 (mc26, mc121, mc120).

The 2.4.0 downloads were replaced on 2026-11-27 and 2026-11-29 with builds that already contain most of these
changes. 2.4.1 is the first tagged release with all of them (and the first that JitPack can build by tag).

### Added
- Minecraft 1.8.8 – 1.20 and Spigot support, through the single universal jar. Where an API changed between
  versions (inventory views, sounds, chat components, potions before 1.9, unbreakable items, skull textures,
  enchantment and potion-effect names) the plugin picks the right one at runtime. Names are mapped with the bundled
  [XSeries](https://github.com/CryptoMorin/XSeries) (MIT).
- HolographicDisplays is supported again, both 2.x and 3.x, next to DecentHolograms, FancyHolograms and CMI. When
  the configured hologram plugin is missing, the first installed one of DecentHolograms, HolographicDisplays,
  FancyHolograms and CMI is used. FancyHolograms is only used on Java 21+ (it needs Java 21 itself).
- On Minecraft 1.8 (no particle API) particle effects are skipped with one log line; sound, firework, jump, turn,
  sky rocket and bleed effects still play.
- NPC crates are built in. With [Citizens](https://www.spigotmc.org/resources/citizens.13811/) installed, right-click
  an NPC with a crate's key to open it and left-click to preview, the same as a crate block. Set them up with the
  commands of the old CrateReloadedNPC add-on, `/cnpc set|remove <id>[,<id>...] <crate>[,<crate>...]`, plus
  `/cnpc list` and `/crate set|remove npc <crate> [id]` (`cr.npc.set`, `cr.npc.remove`, `cr.npc.list`). NPC crates
  are saved in `npcs.yml`. The add-on is no longer needed: remove it, and its NPC crates are imported on the next
  start. See the wiki's NPC Crates page.
- Developer API: `CrateAPI.getNpcCrateRegistrar()` and the cancellable `CrateNpcInteractEvent`.
- The developer API is published through JitPack (`com.github.APonder-Dev:CrateReloaded`), with sources and javadoc.
  Its version is now 2.4.0, and it no longer adds Spigot API or EffectLib to the plugins that use it.

### Changed
- bStats usage statistics now also go to this fork's own page,
  [CrateReloaded-Ext](https://bstats.org/plugin/bukkit/CrateReloaded-Ext/35751), alongside the original plugin's
  [CrateReloaded](https://bstats.org/plugin/bukkit/CrateReloaded/1661) page. Opting out works as before, through
  `plugins/bStats/config.yml`.

### Fixed
- bStats is now shut down when the plugin is disabled. Before, its timer thread stayed alive after a disable or
  `/reload` until its next scheduled run noticed the plugin was off.
- Animated crates: the prize saved when an opening starts (paid if the player leaves, is kicked or the server stops)
  is now the reward the animation lands on. It used to be a separate roll, so a player who saw a poor result coming,
  or already landed, could disconnect before delivery and get a different reward instead.
- `end-animation` (`BLANK` reveal or `RANDOM`) was ignored for every crate: the ending was only attached when an
  animation already existed, which was never the case on the open path. Endings now play again.
- `/crate claim all` deleted each claim before paying it. A claim whose payout was refused (inventory full part-way,
  a plugin cancelling `ClaimEvent`, or a claim of an animation still running) was lost. Claims are now paid first and
  deleted only once paid, and the pending claim of a running animation is skipped.
- A claim can no longer be paid twice when it is on screen twice (owner and admin viewing the same claims, or two
  quick `/crate claim all`).
- Instant (no-animation) crates: a player who disconnects in the few ticks before delivery now gets the rewards as a
  claim instead of losing them.
- `/crate reload` and plugin disable close open crate GUIs, so no player is left in a frozen animation or dead menu.
  Disabling an unrelated plugin no longer closes everyone's crate GUIs.
- If `hologram-plugin` names a plugin that is not available (e.g. `HolographicDisplays` from an older config),
  CrateReloaded uses an installed supported one and logs a warning, instead
  of showing no holograms. `none` still turns holograms off.
- Claims of offline players could not be read: the owner was looked up among online players only, so every read
  failed with "Unable to parse claim data" (a plugin viewing an offline player's claims saw none). The data on disk
  was not affected.
- `/crate set` on a block that already has that crate says so, instead of "Was not able to set". New message key
  `core.block_already_set`, in every bundled language.
- Message keys missing from a server's own `messages/core_<locale>.properties` (which updates never overwrite) use
  the text bundled in the jar for that language, then English, instead of showing `Missing core.<key>`.
- The claims menu is built on the main thread (it formats items and placeholders). The V2 animation cleanup task
  runs on the main thread. The interaction cooldown map is pruned of expired entries instead of being cleared
  every five minutes, which lifted every active cooldown at once.

- The links in `/crate version` pointed to the original author's Discord and plugin page. They now open
  Discussions Q&A, the bug report form and the latest release.
- `/cnpc list` showed every crate on the server for each NPC instead of only the crates set on it (fixed in the
  2.4.1 jar re-uploaded on 2026-12-02). Which crates an NPC opens was not affected.

### Performance
- Claim files no longer stay parsed in memory for the whole uptime once read. A player's file is dropped when they
  leave, and files read for offline players (offline gives, viewing someone's claims) are dropped every five
  minutes. Writes already go to disk immediately, so the file is simply read again when next needed.
- Animations no longer resend the player's whole inventory window every frame; only the changed slots are sent.

### Licence
- Added the GPLv3 licence text (`LICENSE`), which the original README advertised but never included. It also ships
  in the jar as `LICENSE`. The `api` module and the bundled EffectLib stay MIT.

### Build
- `mvn -Puniversal package` builds the universal jar. CI builds it, checks every class loads on Java 8, runs the
  plugin's tests with its classes on the 1.21.11 and 26.3 APIs, and checks its server-API use against the Spigot and
  Paper APIs from 1.8.8 to 26.3 (`scripts/api-scan.py`).
- Each build family and Paper API version compiles into its own folders under `target/`, and jars are always
  rebuilt. Switching `-P<family>` without `mvn clean` used to reuse classes compiled for the previous family (for
  example a Java 17 EffectLib in an mc26 build), which failed only at run time.

## [2.4.0] — 2026-11-26

Three jars, one per Minecraft line: `CrateReloaded-2.4.0-mc26.jar` (26.1–26.3, Java 25),
`CrateReloaded-2.4.0-mc121.jar` (1.21–1.21.11, Java 21) and `CrateReloaded-2.4.0-mc120.jar` (1.20.1–1.20.6, Java 17).

### Build
- Jars are named `CrateReloaded-<version>-<family>.jar`. The jar now ships the MIT licence texts of the bundled
  EffectLib (`LICENSE_EFFECTLIB`) and CrateReloaded API (`LICENSE_CRATERELOADEDAPI`).
- Removed the binary-only, unlicensed `com.hazebyte:base:0.0.1` jar and the in-project `bukkit/repo` file
  repository. Its only use (`ItemBuilder` in `ConfigConstants`) now uses the in-tree, MIT-licensed
  `com.hazebyte.crate.api.util.ItemBuilder`, which applies the same `&`-code replacement. The build is now
  source-reproducible apart from a few SNAPSHOT dependency pins.

- Three build families from one source tree: `mc26` (Java 25, Paper 26.3, default), `mc121` (Java 21, compiled
  against 1.21.1) and `mc120` (Java 17, compiled against 1.20.1). Select one with `-P<family>`. Jars are named
  `CrateReloaded-<version>-<family>.jar`, and `plugin.yml` `api-version` comes from the profile. The compiler uses
  `release` instead of `source`/`target`.
- Paper API 26.1.2 → 26.3 (build 249, the newest build MockBukkit loads; the main code also compiles against build 261).
  MockBukkit `mockbukkit-v26.1.2` 4.113.3 → `mockbukkit-v26.3` 4.124.0.
- The vendored EffectLib core follows the build family. Its Compatibility backends now target Java 17.
- `-Dcratereloaded.debugRewards=true` (JVM flag) logs every reward paid out (constant flag, item count, commands),
  for support and testing.
- The 1.21 test run now compiles EffectLib against the same 1.21.11 API as the plugin. With 1.21.1 it
  crashed on any Sound effect in tests (`Sound` became an interface in 1.21.3). The shipped jars weren't affected.
- Added `scripts/check-bytecode.py`, which fails the build if any class in a jar, shaded libraries included, needs a newer Java than the family targets.

### Compatibility
- **FancyHolograms support** (`hologram-plugin: 'FancyHolograms'`) in the mc121 and mc26 jars. The FancyHolograms
  API needs Java 21, so the mc120 jar doesn't include it. Holograms are created non-persistent, item lines show the
  item's name, and colour codes are converted to MiniMessage. Tested in game with FancyHolograms 2.12.0 on
  Paper 1.21.11 and 26.1.2 (FancyHolograms 2.12 itself needs a Java 25 server).
- Enchantment and potion-effect aliases are resolved by `minecraft:` key instead of Bukkit constants, which were
  renamed in 1.20.5. The same code now works on 1.20 through 26.x.
- New `compat.PotionCompat`: potion base types resolve by name (`SWIFTNESS` or `SPEED`, and so on), and
  `setBasePotionType` is used where it exists, falling back to `PotionData` otherwise.
- New startup check `compat.BuildFamily`: a jar on the wrong Minecraft line logs the jar to install and disables
  itself (override `-Dcratereloaded.allowUnsupportedVersion=true`). A version outside the tested range logs a warning.
- EffectLib `FireworkEffect` spawns fireworks with `spawn(location, Firework.class)` instead of
  `EntityType.FIREWORK_ROCKET`, which does not exist before 1.20.5.

### Fixed
- **#540: rewards lost when a player leaves mid-animation.** Cause: since 1.16 the server closes the open
  inventory *before* `PlayerQuitEvent`. The quit handler only looked for the animation in the open inventory,
  so it never found it, and the animation then "delivered" its reward to a player who was already offline.
  V2 animations (`CSGO_V2`/`ROULETTE_V2`) did the same when the player went offline. Fix: the new
  `OpeningLedger` writes each animated opening's prize to claim storage as a pending claim **before** the
  animation starts, and settles it exactly once (compare-and-set):
  - normal end: the pending claim is deleted and the reward is delivered as before;
  - quit, kick or plugin disable: online players without claims get the prize directly; everyone else keeps
    it as a claim (`/crate claim`, announced on join);
  - server crash: the pending claim is already on disk.

  A pending claim cannot be redeemed while its animation is still running, so it can't be both claimed and
  won. The animation inventory is no longer reopened for a player who has left.
- **First start ran on built-in defaults.** Settings loaded `config.yml` before the bundled default was written, so a
  fresh install logged a "Configuration key … is not set" warning per key and ignored the shipped values (prefix,
  timezone, hologram plugin, claim settings…) until the first `/cr reload`. The default `config.yml` is now
  written first, only if it is missing. Found on a Paper 26.3 test server with 20 other plugins.
- **#494 / #397: `always:()` rewards were never given, on any crate.** The crate parser kept `always:()` lines in
  the random pool (flagged constant, but with `chance:(0)`, so never drawn), and the constant-reward list stayed
  empty. They are now split into the constant list when `crate.yml` loads. They are given on every instant,
  supply and mystery opening, and, as a second fix, on animated openings too: those used to pay only the reward
  the animation landed on. Animated `always:()` rewards are part of the pending claim, so an interrupted
  animation pays them too.
- **V2 reward permissions were inverted.** The legacy `permission:(node)` tag excludes players who have the node,
  and the mapper stores it as `exclusive-permissions`. The V2 prize rule, however, *required* those permissions
  and ignored `inclusive-permissions`. Now `exclusive-permissions` excludes a player who has any of them, and
  `inclusive-permissions` requires all of them. This only affected rewards drawn through the V2 animation API
  (`CSGO_V2`/`ROULETTE_V2` aren't selectable from `crate.yml`).
- **P1 batch.** #536: CSGO / CSGO_REVERSE now fill all seven visible slots, so no glass pane scrolls through
  the row. #586: `{player}` / `{player-name}` are now replaced in `item:` rewards (normal, V2 and supply delivery).
  #610: `{date}` in the claim menu is filled from the claim timestamp. #611: not reproducible with documented
  syntax; custom variables defined without braces now also match `{name}`, and longest keys are replaced first.
  `{month}` is 1–12 (was 0–11). #597: new optional `crate.private-sounds` (default false) plays crate sounds only
  to the opener; previously the target player was never applied to sound effects. #555-class: the preview menu
  title is read from the documented `crate.menu` (fallback `crate.name`), and `crate.hotbar` is in the bundled
  config. #604 (partial): a crate-item lookup that matched now returns the crate instead of `null`, and removing
  a crate no longer breaks other crates that share its material.
- **#599: "There was an error with NBT serialization" on every crate open.** It came from
  `ItemSerialization.appendNbtData`, which used `item-nbt-api` (NMS reflection) and broke on newer servers.
  The call was already disabled in this fork. The dead method and the **`item-nbt-api` dependency are now
  removed**, so the jar no longer ships a library that depends on server internals and would need checking on
  every Minecraft version.
- **#445 / #524: `/cr give all <crate> [n] offline` ignored `offline`.** The command had no online/offline
  argument, so keys went straight to inventories. It now takes `[online/offline]` like `/cr give to`.
  `offline` puts the crates in every **online** player's `/cr claim`, the meaning agreed in #445 (requires
  claims to be enabled, as for `give to … offline`). Also, a `CrateGiveEvent` cancelled for one player used to
  abort the give for everyone after them; it now skips only that player.
- **`hide:true` crashed on 26.x.** `ItemBuilder.hideAll` named `ItemFlag.HIDE_POTION_EFFECTS`, which 26.x
  removed. The API module compiles against an old Spigot API, so the build didn't catch it, and any reward or
  display with `hide:true` threw `NoSuchFieldError` when parsed. It now adds every `ItemFlag` the server
  knows. `hide:false` no longer hides everything. A compile of the `api` and `utils` sources against Paper
  26.3 and 1.20.1 found no other reference to an API member that has since been removed.
- **#600: keys in claims written by 2.3.8 could not be claimed.** 2.3.8 appended raw item NBT, which contains
  spaces, to serialised display items. The item parser split it on spaces and rejected the fragments
  (`Enchantment is invalid: [{Enchantments]`), so the reward came out `null`, and claiming threw a
  `NullPointerException`. The parser now ignores that appended NBT; it only repeats what the plain tokens
  already say. Single-token `{...}` NBT is unchanged. Claim reading is also hardened:
  - unparseable rewards are filtered out completely (`remove(null)` dropped only the first one), and
    `ClaimExecutor` skips `null` rewards when paying, logging and messaging;
  - a claim whose stored rewards all fail to parse is **kept on disk** with a warning; it used to be deleted
    as "empty", destroying the player's reward for good;
  - V1 → V2 migration no longer rewrites a claim if any of its rewards failed to parse (it used to drop them).
- **#601: "Unable to parse claim data … key is not found in config"** after `/cr claim all` or with an empty
  claim menu. Claims were being deleted on one common-pool thread while the menu re-read the same YAML on
  another, so a key could disappear between listing and parsing. All claim I/O now runs on one ordered thread
  (see #540), and a key removed since the listing is skipped quietly.
- **Duplication: #475 / #573, items taken out of crate GUIs.** The per-menu listeners cancelled clicks at
  LOW priority with `ignoreCancelled = true`. When another plugin had cancelled the click first, they skipped
  it, and if a later plugin un-cancelled it, the item moved. V2 GUIs, including the `CSGO_V2`/`ROULETTE_V2`
  animations, only cancelled clicks on button slots, so display items could be taken. No crate GUI handled
  `InventoryDragEvent`. The new `CrateGuiGuardListener` runs at HIGHEST, after all button handlers, and cancels
  every click and drag while a CrateReloaded GUI is open, whatever earlier plugins did. It then resends the
  player's inventory a tick later, which clears the "ghost item" a cancelled shift-click briefly showed (#573).
  The V2 button handler moved from HIGHEST to HIGH so it still runs first.
- **Duplication: #496, quit and rejoin mid-animation for two rewards.** Closed by the #540 `OpeningLedger`: the
  quit settles the opening (prize kept as a claim), and the animation's late ending pays nothing, even when
  the player has already rejoined. Covered by a quit-and-rejoin regression test.
- **#486: unstackable rewards were handed out as one stack** (e.g. 5 totems, shulker boxes or chestplates in
  a single slot). Item delivery split every reward into stacks of 64 regardless of the item. It now uses the
  item's own max stack size (1, 16, 64, or a custom `max_stack_size` on 1.20.5+) for:
  - inventory delivery (`ItemCalculatorUtil.putItemsIntoInventory`);
  - overflow drops (`ItemCalculatorUtil.dropNaturally`: an oversized dropped stack was picked up as one stack);
  - `PlayerUtil.giveItemOrDrop`.

  Items that `Inventory#addItem` could not place were also silently discarded; they are now returned as
  leftover and go to claims or the ground like any other overflow.
- With claims enabled, an interrupted legacy animation stored the **entire** pre-generated reward list
  (`numberOfPrizes + 1` rewards, about 20) as claims for one key. It now stores the single prize.
- Claim storage operations ran concurrently on the common ForkJoin pool against one unsynchronised YAML
  object, with no ordering between them. They now run in order on a single `CrateReloaded-claims` thread, which
  is flushed to disk on plugin disable.
- `PotionUtil.toItemStack` swapped the "extended" and "upgraded" flags, so a level II potion became a
  long-duration potion and vice versa.
- `ItemSerialization` wrote base-potion durations in ticks while the parser reads seconds, so a re-parsed
  potion lasted 20× longer than intended. It also threw a `NullPointerException` on potions with no effect
  (water, awkward, mundane).
- The `multishot` enchantment alias never resolved because of the misspelling `MULTSHOT`. `sweeping_edge` now
  also resolves on pre-1.20.5 servers, where its key is `sweeping`.
- `onDisable` no longer throws when startup stopped early.

### Documentation
- The bundled `crate.yml` now has an example for every animation: CSGO_REVERSE, RECTANGLE, RECTANGLE_REVERSE and
  HEART, CSGO with the RANDOM end animation, and an animated mystery crate (`FoodBox`). Existing installs only get
  them by copying the new crates in. All of them were tested in game on 1.20.4, 1.21.11 and 26.1.2.
- Added the wiki (installation, crates, rewards, item format, variables, effects, claims, compatibility, API).

### Included from the Fruit-Servers fork
- Java 25 / Paper API 26.1.2, MockBukkit 26.x + JUnit 6, EffectLib 11.x vendored, DecentHolograms replaces
  HolographicDisplays, ProGuard removed, 26.x version parsing, player-head textures via `PlayerProfile` (#612),
  concurrent-open guard and no key consumption on rejected opens.
