---
title: Releasing
description: What pushing a version tag publishes, what each part needs outside the repository, how to prove the release path locally first, and what to check afterwards.
kind: contributing
related: [contributing/documentation.md, reference/scala-api.md, reference/device-package.md]
---

# Releasing

A release is a tag. Pushing `v1.2.3` to the repository publishes everything a version of
ankka-surface consists of, and nothing else ever publishes: not a merge, not a commit to `main`.
The workflow is
[`.github/workflows/release.yml`](https://github.com/ankka-cloud/ankka-surface/blob/main/.github/workflows/release.yml).

## What a tag publishes

| Job | Publishes | To |
|---|---|---|
| `release-page` | the release page, with generated notes | GitHub releases |
| `library` | `ankka-surface_3`, signed, with sources and documentation | `https://maven.ankka.cloud`, group `cloud.ankka` |
| `device` | the device package `ankka-surface` | npm |
| `marketplace` | the documentation as a Claude Code plugin, at this version | the repository `ankka-cloud/ankka-marketplace` |

Both halves carry the tag's version, because they speak one contract: `device` waits for `library`,
so a version whose Scala half was not published is not on npm either.

The documentation site is not part of this workflow. `docs.yml` publishes it, at the same
tag, so the site and the plugin both describe the release a reader can install.

A tag with a hyphen, such as `v1.3.0-rc.1`, is a pre-release. It gets the release page, marked as a
pre-release, and nothing reaches a registry.

## The version is the tag

The version comes from git and from nowhere else. sbt-dynver reads the nearest tag: on the commit
tagged `v1.2.3` the build's version is `1.2.3`, and a commit past it or a tree with a changed file
is a `-SNAPSHOT`. Two rules follow.

- `version` is never set in the build. Setting it overrides the tag without saying so.
- No tracked file holds the version. `device/package.json` and the plugin's manifest say `0.0.0` in
  the tree, and each job writes the version into its own checkout.

The `library` job refuses a build whose version is not the tag's, so a dirty checkout fails by name
and does not publish a snapshot.

## What nothing can undo

A published version is never replaced, and the two names are permanent once
published. So:

- never move or re-push a tag that has published;
- never publish by hand;
- a mistake in a release is fixed by the next version.

A re-run of the workflow for a tag is safe: the `library` job asks `maven.ankka.cloud` whether the
version is there and publishes nothing a second time, the `device` job asks npm the same, and the
`marketplace` job finds nothing to commit.

## When a release fails part-way

Once `access` has passed, `library`, `marketplace` and `release-page` are independent, so a release can publish some things
and not others. A re-run of a failed job runs the workflow as it was at the tag, which is enough
when the cause was outside the repository, such as a secret that was missing: fix that and re-run
the job.

When the cause is in the workflow or the build, the tag cannot be mended, because a tag is not moved.
Fix it on `main` and release the next version. The version that failed keeps whatever it did
publish, and the notes on its release page should say what it lacks.

## What has to exist outside the repository

| Needed | For | What it is |
|---|---|---|
| `PGP_SECRET` | `library` | the family's signing key: `gpg --armor --export-secret-keys <id> \| base64` |
| `PGP_PASSPHRASE` | `library` | that key's passphrase |
| `RELEASE_APP_PRIVATE_KEY`, and the variable `RELEASE_APP_CLIENT_ID` | `library`, `marketplace` | the `ankka-release` GitHub App, which pushes to `ankka-cloud/maven` and `ankka-cloud/ankka-marketplace` |
| the environment `npm` | `device` | a GitHub environment of that name on the repository; a required reviewer goes here if one is wanted |
| the trusted publisher on npm | `device` | on the package `ankka-surface`: owner `ankka-cloud`, repository `ankka-surface`, workflow `release.yml`, environment `npm`, with `npm publish` allowed |

The secrets and the variable are the organisation's, given to this repository. The `access` job runs first
and fails the tag before anything is published when one is missing or the app may not write to one of
the two repositories. Run the same check by hand with `gh workflow run release-access`. The `device` job
holds no token: npm trusts the workflow itself.

Maven Central is a second destination for the library, off until the repository variable
`PUBLISH_TO_CENTRAL` is `true`. It takes the same files, with `SONATYPE_USERNAME` and
`SONATYPE_PASSWORD` from the Central Portal.

## Prove the path before the tag

Everything a release does except the upload can be run on a laptop.

What the `library` job would publish, into a directory in place of `maven.ankka.cloud`:

```bash
sbt -Dsurface.release.local=/tmp/surface-release publish
find /tmp/surface-release -name '*.pom'
```

```text
/tmp/surface-release/cloud/ankka/ankka-surface_3/<version>/ankka-surface_3-<version>.pom
```

One module and no second: the job checks the same of what it publishes. The tarball the `device`
job would publish, with the files it carries listed:

```bash
cd device && npm ci && npm run build && npm pack --dry-run
```

And the plugin the `marketplace` job would copy is current when the documentation check passes:

```bash
just docs
```

## Cut a release

From `main`, with the pull request that leads to it merged and green:

```bash
git switch main && git pull
git tag v1.2.3
git push origin v1.2.3
```

Then check each thing it published:

- the workflow run for the tag, every job green;
- the release page;
- `https://maven.ankka.cloud/cloud/ankka/ankka-surface_3/1.2.3/ankka-surface_3-1.2.3.pom`;
- `npm view ankka-surface version`, which answers the tag's version;
- the `ankka-surface` entry in ankka-marketplace's manifest, at the version.
