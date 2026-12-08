# Security policy

This is a fork of [FossWallet](https://github.com/SeineEloquenz/fosswallet). It has no releases yet.

## Where to report
- A problem that is also in upstream FossWallet: report it to upstream privately
  ([security advisories](https://github.com/SeineEloquenz/fosswallet/security/advisories/new)), so that every
  user gets the fix.
- A problem only in this fork's code: report it privately through
  [GitHub private vulnerability reporting](https://github.com/CubergDev/fosswallet/security/advisories/new).
  Please do not open a public issue.

Include the version or commit, the steps to reproduce and, if it involves a pass, a sample pass with the personal
data removed.

## Scope
Of interest: a pass or a pass update that can replace or read another pass, leaks of pass authentication tokens
(exports, backups, other apps), barcodes or pass contents shown where they should not be, and anything that lets
another app read the wallet.

Out of scope: problems that need a rooted or already compromised device, and versions other than the latest.

There is no bug bounty. Reporters are credited in the release notes if they wish.
