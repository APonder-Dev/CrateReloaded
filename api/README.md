# CrateReloaded API

The public API for the CrateReloaded plugin: crates, block and NPC crates, rewards, claims, effects and events (`CrateGiveEvent`,
`CrateRewardEvent`, `ClaimGiveEvent` and others), reached through `CrateAPI`. Licensed MIT (© 2019 Hazebyte), see
[LICENSE](LICENSE).

- Plugin and build instructions: [../README.md](../README.md)
- Javadoc for the original API: [hazebyte.github.io/CrateReloadedAPI](https://hazebyte.github.io/CrateReloadedAPI/)

## Using it in your plugin

The API is published through [JitPack](https://jitpack.io/#APonder-Dev/CrateReloaded) (`jitpack.yml` builds only
this module). Depend on it with `provided` scope; the CrateReloaded plugin supplies the classes at runtime:

```xml
<repository>
    <id>jitpack.io</id>
    <url>https://jitpack.io</url>
</repository>

<dependency>
    <groupId>com.github.APonder-Dev</groupId>
    <artifactId>CrateReloaded</artifactId>
    <version>main-SNAPSHOT</version>
    <scope>provided</scope>
</dependency>
```

Gradle: `compileOnly("com.github.APonder-Dev:CrateReloaded:main-SNAPSHOT")` with `maven("https://jitpack.io")`.
`main-SNAPSHOT` is the latest `main`; a release tag (from `v2.4.1` on) or a commit hash pins a version. To build it yourself, run
`mvn -f api/pom.xml install` and use `com.hazebyte:CrateReloadedAPI:2.4.1`.

Add `softdepend: [CrateReloaded]` (or `depend`) to your `plugin.yml`.

```java
Crate crate = CrateAPI.getCrateRegistrar().getCrate("FoodKey");
```

## Notes for 2.4.0

- New: NPC crates. `CrateAPI.getNpcCrateRegistrar()` sets, removes and lists crates on NPCs by NPC unique id, and
  `CrateNpcInteractEvent` (cancellable) fires when a player clicks an NPC that has crates.
- The API no longer pulls Spigot API or EffectLib into your project (Spigot API is `provided`; EffectLib was
  unused), and its sources and javadoc are published.

- The API is compiled for Java 8 bytecode, against an older Spigot API, so it works with every build family.
  Code that runs inside the plugin is now checked against the 1.20.1 and 26.3 APIs. `ItemBuilder.hideAll` was the
  one method that referenced a member 26.x removed. It is fixed, and `hideAll(false)` no longer hides flags.
- Behaviour that API users may notice:
  - with `/cr give all … offline`, `CrateGiveEvent` fires once per player, and cancelling it for one player
    no longer skips the rest;
  - an interrupted animation fires `ClaimGiveEvent` once, for the single prize.
