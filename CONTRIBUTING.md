# Contributing to CrateReloaded

Thanks for helping out. This page covers where to ask, how issues are handled, and how to send a change.

## Where things go

| You want to... | Go to |
|---|---|
| Get help with setup, config or permissions | [Discussions Q&A](https://github.com/APonder-Dev/CrateReloaded/discussions/categories/q-a) |
| Suggest an early idea | [Discussions Ideas](https://github.com/APonder-Dev/CrateReloaded/discussions/categories/ideas) |
| Report a bug | [Bug report](https://github.com/APonder-Dev/CrateReloaded/issues/new?template=bug_report.yml) |
| Report a server version or plugin clash | [Compatibility report](https://github.com/APonder-Dev/CrateReloaded/issues/new?template=compatibility.yml) |
| Request a ready-to-build feature | [Feature request](https://github.com/APonder-Dev/CrateReloaded/issues/new?template=feature_request.yml) |
| Fix a message in another language | [Translation](https://github.com/APonder-Dev/CrateReloaded/issues/new?template=translation.yml), or a pull request |
| Report a security problem | [Private advisory](https://github.com/APonder-Dev/CrateReloaded/security/advisories/new), never a public issue (see [SECURITY.md](SECURITY.md)) |

## How issues are handled

Every new issue gets `needs triage`, plus `area:` and `platform:` labels picked from the form.

| Label | Meaning |
|---|---|
| `needs triage` | Not reviewed yet. |
| `needs info` | Waiting for the reporter. Replying removes it and puts the issue back in triage. With no reply for 14 days the issue is closed; reply any time to reopen the conversation. |
| `confirmed` | Reproduced, or accepted as a feature. |
| `in progress` | Someone is working on it. |
| `awaiting feedback` | A fix is in or released; waiting for the reporter to confirm it works. Never closed automatically: the issue is closed once the fix is confirmed. |
| `blocked` | Waiting on something outside this repository, such as a server release. |
| `priority: high` / `priority: low` | How soon it is likely to be looked at. |
| `good first issue` / `help wanted` | Open for outside pull requests. |

Comment on an issue before starting a large change, so two people don't build the same thing.

## Building

You need JDK 25 and Maven.

```bash
mvn verify                          # build and run every test (mc26 profile)
mvn -Pmc121 verify -Dpaper.api.version=1.21.11-R0.1-SNAPSHOT -Deffectlib.paper.api.version=1.21.11-R0.1-SNAPSHOT
                                    # the same against the 1.21.x API (JDK 21 or newer)
mvn -Pmc120 verify                  # the same against the 1.20.x API (JDK 17 or newer)
mvn -Puniversal install             # the single Java 8 jar for 1.8.8 to 26.x
```

The universal jar ends up in `bukkit/target/`. [Building from Source](https://github.com/APonder-Dev/CrateReloaded/wiki/Building-from-Source)
on the wiki has more detail.

## Sending a pull request

1. Fork the repository and branch off `main`.
2. Keep each pull request to one fix or feature.
3. Add or update tests under `bukkit/src/test` for what you changed.
4. Format the code: `mvn -pl bukkit,common,nms spotless:apply` (Palantir Java Format).
5. Run `mvn verify` and make sure it passes.
6. Add a line under `## [Unreleased]` in `CHANGELOG.md` for anything a server owner would notice.
7. Open the pull request and fill in the template. Link an issue with `Refs #123`, not `Fixes #123` or
   `Closes #123`: issues are only closed once the reporter confirms the fix works.

CI runs lint, the tests on three API versions, and builds the universal jar with an API scan from 1.8.8 to 26.x.
All jobs must pass before a pull request is merged. A job that fails while downloading (`Could not transfer artifact`,
`429 Too Many Requests` or `Could not resolve` for a Maven plugin) is a network hiccup, not your change: re-run it.

### Server compatibility

One jar runs on every supported server, so:

- Compile against the newest API, but don't call anything older servers lack unless it sits behind a runtime
  check. The API scan in CI catches most of these. When a call is safe because of such a check, add it to
  `scripts/api-scan-allow.txt` with the reason.
- Use `compat.Scheduler` for tasks, so they also work on Folia.
- Keep the code Java 8 compatible: the universal build targets Java 8 bytecode.

## Translations

Messages live in `bukkit/src/main/resources/messages/core_<lang>.properties` (UTF-8). To fix or add a message:

- Keep the key and placeholders such as `{p}`, `{player}` and `{crate}` exactly as they are.
- Colour codes use `&`, for example `&a` for green.
- Add a new key to every language file. Use the English text where you can't translate it.

## License

By sending a contribution you agree that it is published under the [GNU GPL v3](LICENSE), the license of this
project. Everyone taking part follows the [code of conduct](CODE_OF_CONDUCT.md).
