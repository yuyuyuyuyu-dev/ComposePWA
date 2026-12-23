# ComposePWA

[![Gradle Plugin Portal](https://img.shields.io/gradle-plugin-portal/v/dev.yuyuyuyuyu.composepwa?label=Gradle%20Plugin%20Portal)](https://plugins.gradle.org/plugin/dev.yuyuyuyuyu.composepwa)
[![License](https://img.shields.io/github/license/yuyuyuyuyu-dev/ComposePWA)](LICENSE)
[![Publish](https://github.com/yuyuyuyuyu-dev/ComposePWA/actions/workflows/publish.yml/badge.svg)](https://github.com/yuyuyuyuyu-dev/ComposePWA/actions/workflows/publish.yml)
[![CI](https://github.com/yuyuyuyuyu-dev/ComposePWA/actions/workflows/ci.yml/badge.svg)](https://github.com/yuyuyuyuyu-dev/ComposePWA/actions/workflows/ci.yml)
[![Deploy to GitHub Pages as PWA](https://github.com/yuyuyuyuyu-dev/ComposePWA/actions/workflows/deploy-to-github-pages-as-pwa.yml/badge.svg)](https://github.com/yuyuyuyuyu-dev/ComposePWA/actions/workflows/deploy-to-github-pages-as-pwa.yml)
[![Last commit](https://img.shields.io/github/last-commit/yuyuyuyuyu-dev/ComposePWA)](https://github.com/yuyuyuyuyu-dev/ComposePWA/commits/main)
[![Renovate](https://img.shields.io/badge/Renovate-enabled-brightgreen?logo=renovate)](renovate.json)
[![Checked with detekt](https://img.shields.io/badge/checked_with-detekt-7F52FF?logo=kotlin&logoColor=white)](https://detekt.dev)
[![Checked with ktlint](https://img.shields.io/badge/checked_with-ktlint-7F52FF?logo=kotlin&logoColor=white)](https://ktlint.github.io/)
[![Checked with Biome](https://img.shields.io/badge/checked_with-Biome-60A5FA?logo=biome&logoColor=white)](https://biomejs.dev)
[![Checked with Prettier](https://img.shields.io/badge/checked_with-Prettier-F7B93E?logo=prettier&logoColor=white)](https://prettier.io)
[![Checked with ESLint](https://img.shields.io/badge/checked_with-ESLint-4B32C3?logo=eslint&logoColor=white)](https://eslint.org)
<a href="https://jetc.dev/issues/273.html"><img src="https://img.shields.io/badge/As_Seen_In-jetc.dev_Newsletter_Issue_%23273-blue?logo=Jetpack+Compose&amp;logoColor=white" alt="As Seen In - jetc.dev Newsletter Issue #273"></a>

A Gradle plugin that builds your Compose Multiplatform web app as a progressive web app (PWA).

## Table of Contents

- [Why it was built](#why-it-was-built)
- [What it does](#what-it-does)
- [How to use](#how-to-use)
- [Dependencies & Acknowledgments](#dependencies--acknowledgments)
- [License](#license)

## Why it was built

When I turned my first Compose Multiplatform web app into a PWA, I didn't want to run the `workbox` command after every build, so I wrote a Gradle task to automate it.
But when I made my second app, I didn't want to copy and paste that task into every new web app and maintain each copy separately.
So, I built this plugin.

## What it does

When you run the `wasmJsBrowserDistribution`, `jsBrowserDistribution`, or `composeCompatibilityBrowserDistribution` task, this plugin does everything needed to turn your web app into a PWA.
Before the first build, it adds what a PWA needs but your project is missing: the web app manifest, the icons, the script that registers the service worker, and the Workbox config file.
It also adds the tags that load the manifest and the script to your `index.html`.
After the build, it creates the service worker in the build output.

## How to use

### Prerequisites

- Node.js (The author uses [Volta](https://volta.sh/) to install Node.js)

### Installation

gradle/libs.versions.toml

```toml
[versions]
composePwa = "x.x.x" # Please replace with the latest version.

[plugins]
composePwa = { id = "dev.yuyuyuyuyu.composepwa", version.ref = "composePwa" }
```

webApp/build.gradle.kts

```kotlin
plugins {
    alias(libs.plugins.composePwa)
}
```

### How to run

Just apply the plugin and run the `wasmJsBrowserDistribution`, `jsBrowserDistribution`, or `composeCompatibilityBrowserDistribution` task as usual.

```bash
./gradlew :webApp:wasmJsBrowserDistribution
```

or

```bash
./gradlew :webApp:jsBrowserDistribution
```

or

```bash
./gradlew :webApp:composeCompatibilityBrowserDistribution
```

Your PWA will be generated in `webApp/build/dist/wasmJs/productionExecutable`, `webApp/build/dist/js/productionExecutable`, or `webApp/build/dist/composeWebCompatibility/productionExecutable`.

### How to customize

On the first build, the plugin creates these files when your project is missing them:

- `manifest.json`, `register-service-worker.js`, and `icons/*`, next to your `index.html` by default
- `compose-pwa/workbox-config.cjs`, in the project directory

To customize your PWA, edit `compose-pwa/workbox-config.cjs`, `manifest.json`, `register-service-worker.js`, or `icons/*`.

To use the service worker that the plugin outputs, the JavaScript that runs in `index.html` must register `service-worker.js`, which is next to `index.html` in the build output.
By default, `register-service-worker.js` does this.
A relative path to `service-worker.js` starts from `index.html`, not from the script.

To start over, delete `compose-pwa`, `manifest.json`, `register-service-worker.js`, and `icons`, remove the tags that load them from `index.html`, and build again.

To build the service worker with Workbox's `injectManifest` mode instead of `generateSW`, add this to `build.gradle.kts`:

```kotlin
import dev.yuyuyuyuyu.composepwa.ExperimentalInjectManifest
import dev.yuyuyuyuyu.composepwa.WorkboxMode

@OptIn(ExperimentalInjectManifest::class)
composePwa {
    workboxMode = WorkboxMode.InjectManifest
}
```

The plugin then creates `compose-pwa/base-service-worker.js` and `compose-pwa/workbox-inject-manifest-config.cjs` in the project directory.
The service worker is built from `compose-pwa/base-service-worker.js`, with `self.__WB_MANIFEST` replaced by the list of files to precache.

### Tips

#### Deploy to GitHub Pages

You can find a sample GitHub Actions workflow for deploying your PWA to GitHub Pages here:

[.github/workflows/deploy-to-github-pages-as-pwa.yml](.github/workflows/deploy-to-github-pages-as-pwa.yml)

And you can check out a live example here:

<https://compose-pwa-example.yuyuyuyuyu.dev>

#### Custom icon

If you want to generate PWA icons from your own icon, you can use [ngx-pwa-icons](https://github.com/pverhaert/ngx-pwa-icons) like this.

```bash
npx ngx-pwa-icons
```

## Dependencies & Acknowledgments

This plugin depends on the following open-source projects.<br />
Thanks to these projects!

- [Jsoup](https://jsoup.org/) (MIT License) - Used to modify HTML files.
- [Node Gradle Plugin](https://github.com/node-gradle/gradle-node-plugin) (Apache License 2.0) - Used to call the `npx` command.
- [Workbox](https://developer.chrome.com/docs/workbox) / `workbox-cli` (MIT License) - Used via `npx` to generate the Service Worker for the PWA.

## License

Apache License 2.0

```text
Copyright 2025 yu

Licensed under the Apache License, Version 2.0 (the "License");
you may not use this file except in compliance with the License.
You may obtain a copy of the License at

http://www.apache.org/licenses/LICENSE-2.0

Unless required by applicable law or agreed to in writing, software
distributed under the License is distributed on an "AS IS" BASIS,
WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
See the License for the specific language governing permissions and
limitations under the License.
```
