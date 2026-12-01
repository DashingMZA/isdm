# Contributing to ISDM

Thanks for stopping by. ISDM is a Java/Kotlin desktop app (Maven, JDK 25)
with a gold + black FlatLaf theme. Desktop only: Windows, macOS, Linux.

## Build & test

```bash
# Point Maven at JDK 25 (edit jdkHome)
cp source/packaging/toolchains.sample.xml ~/.m2/toolchains.xml

# Full suite (never leak JVM flags via JDK_JAVA_OPTIONS into child JVMs)
MAVEN_OPTS="-XX:+UseSerialGC -Xmx1024m" mvn -f source/pom.xml test -B

# Fast jar only
mvn -q -pl source/isdm-app -am package -f source/pom.xml -DskipTests
```

Packaging lives in `source/packaging/` and is documented in
`PACKAGING.md`. Read `guide/app-build.md` before touching builds, and
append to it when you do.

## Rules

- Keep the gold theme keys (`ISDM.*`) intact; see `docs/GOLD-UI-PLAN.md`.
- Fix failures at their cause — never weaken assertions or swallow errors
  to turn a suite green.
- Releases are installers only (exe/msi/dmg/deb/rpm/Arch/tar.gz/flatpak).
  The portable `isdm-app.jar` ships on each release as an *advanced*
  artifact for JDK-25 owners; it is never the download the docs point at.
- Version of record: `currentVersion` in
  `source/isdm-app/src/main/resources/app-version.json`. Run
  `bash scripts/release-check.sh <tag>` before tagging.
- Bug reports: use the GitHub issue templates; security issues follow
  `SECURITY.md`. Lawful use only — ISDM is for content you own or are
  authorized to download.
