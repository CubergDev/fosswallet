# FossWallet fork (CubergDev)

A downstream fork of **[FossWallet](https://github.com/SeineEloquenz/fosswallet)** by SeineEloquenz and its
contributors: a free and open-source Android app for Apple Wallet passes (`.pkpass`) and boarding passes.

> [!NOTE]
> Work in progress. There are no releases of this fork yet, and its name and application id are still to be
> chosen. To use FossWallet today, install the
> [upstream app](https://github.com/SeineEloquenz/fosswallet#installation).

## What this fork is
- It follows upstream: upstream releases are merged in, and fixes that help every FossWallet user are sent
  upstream first.
- Plans are in [research/](../research/README.md): the roadmap, the architecture of the fork's own modules, and
  notes on the toolchain, the platform and other forks.
- Upstream's own README, with the full feature list: [README.md](../README.md).

## Building
Android SDK and JDK 17 or newer (upstream builds with 17), then `./gradlew assembleDebug`. For contributors: `mise install && just setup` installs
the pinned tools and git hooks; the rules are in [AGENTS.md](../AGENTS.md).

## Security
See [SECURITY.md](../SECURITY.md).

## License
GPL-3.0, like upstream: see [LICENSE](../LICENSE). Upstream code stays under its authors' copyright; this fork's
changes are under the same licence.
