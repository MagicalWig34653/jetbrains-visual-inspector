# 0015: GitHub releases with an own plugin repository

- Status: Accepted (owner approved 0.1.0 on 2026-12-24)

## Decision

A pushed tag `v*` runs `.github/workflows/release.yml`: GitHub release with the plugin ZIP and
`updatePlugins.xml`. Users add one fixed address,
`releases/latest/download/updatePlugins.xml`, as custom plugin repository. Nothing is published to
the JetBrains Marketplace.

## Reasons

- No extra server or GitHub Pages; the release itself hosts both files over HTTPS.
- The workflow never runs for pull requests and needs no secrets beyond the run's own token.
- The ZIP is unsigned (signing needs a certificate kept as a secret).

## Consequences

The newest release must always carry `updatePlugins.xml`, so releases are made by the workflow only.
