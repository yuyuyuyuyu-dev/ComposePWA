# Test web app

A minimal Compose Multiplatform web app that CI builds as a PWA to check that the ComposePWA plugin changes nothing outside the project but the build tools' caches.

No source set contains an `index.html`: the CI job copies [index.html](index.html) into `src/webMain/resources` before it builds.

Dependency versions are pinned on purpose; this app is a test fixture, not a sample to copy (see [example](../../example) for that).
