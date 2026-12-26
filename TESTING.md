# Project Null SMP — Verification notes

## Automated build

Build command: `gradle build` (requires network access on the first run to resolve Paper API).

The current build environment has Java 21 but does not have Gradle installed and cannot resolve external hosts. Therefore a compiled JAR could not be produced or runtime-tested in this environment. This package contains the complete Gradle source project; it is not represented as a tested binary.

## Manual acceptance checks

Use the checklist in README.md on a disposable Paper 1.20.6 server. In particular verify permission denial, configured NPC cap, follow/stop, group deletion, global clear, and startup cleanup.
