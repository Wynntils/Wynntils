Wynntils
========
[![Discord](https://discordapp.com/api/guilds/394189072635133952/widget.png)](https://discord.gg/ve49m9J)
[![CurseForge](https://cf.way2muchnoise.eu/short_wynntils.svg)](https://www.curseforge.com/minecraft/mc-mods/wynntils)
[![Modrinth](https://img.shields.io/modrinth/dt/Wynntils?label=modrinth)](https://modrinth.com/mod/wynntils)
[![GitHub](https://img.shields.io/github/downloads/Wynntils/Artemis/total?logo=github)](https://github.com/Wynntils/Artemis/releases)
[![License](https://img.shields.io/badge/license-LGPL%203.0-green.svg)](https://github.com/Wynntils/Wynntils/blob/main/LICENSE)

<div align="center">

<img src="https://cdn.wynntils.com/wynntils%20logo%20-%20w%20paintstroke.png" width=15% alt="Wynntils Logo">

</div>

Wynntils is a Wynncraft mod that seeks to enhance the user's gameplay with a variety of customizable options and additions.

Wynntils is based on Minecraft 26.4 and supports **Fabric**. This repository contains a rewrite (originally codenamed Artemis) of the original Wynntils mod, now known as [Wynntils Legacy](https://github.com/Wynntils/Wynntils-Legacy) .

Downloading a release
========
You can download the latest build from our [releases page](https://github.com/Wynntils/Wynntils/releases). You can also download the latest build from our [Modrinth Page](https://modrinth.com/mod/wynntils) and [CurseForge](https://www.curseforge.com/minecraft/mc-mods/wynntils).

Pull Requests
========
All pull requests are welcome. We'll analyse it and if we determine it should a part of the mod, we'll accept it. Note that the process of a pull request getting merged here is likely more strenuous than legacy. To begin, one pull request could be porting features from legacy.

We welcome all forms of assistance. =)

**Make sure you set the title of your pull request according to the [Conventional Commits](https://www.conventionalcommits.org/en/v1.0.0/#summary) specification. Otherwise, your pull request won't be visible in release logs, and will fail to auto-build.**

Workspace Setup
========

### Initial Setup

First of all, find which Java version the project is currently using. This info is in the file [gradle.properties](gradle.properties).

To set up the workspace, just import the project as a gradle project into your IDE. You might have to run `./gradlew --refresh-dependencies` if your IDE does not automatically do it.

If you're using IntelliJ IDEA (which many do), there are some initial settings you need to make (before running gradlew). First, in the project structure, you need to specify the SDK (Java) used, and use IntelliJ to download it for you if you need (choose JetBrains Runtime as it works best for this project). Set the language level accordingly. Second, in the settings (Build tools, Execution, Deployment -> Build Tools -> Gradle) make sure the Gradle JVM is set to the project SDK.

### Building
To build the mod just run `./gradlew buildDependents` and the artifacts should be generated in `build/libs`. There are a lot of jars there, use the jar which includes the Minecraft version but does not end with "sources" (eg. `wynntils-VERSION-fabric+MC-MCVERSION.jar`).

### Code Formatting
The code format is checked by Spotless using the Palantir engine. When opening a PR, Spotless checks will be run automatically by GitHub Actions. This bot runs the `spotlessApply` which fixes all formatting errors that it can find. If such errors are found, the bot will then push a commit to your branch with these fixes.

However, it can be nice to fix the formatting locally before pushing. There are several ways to do this.

* The most basic is to run the same gradle target as the bot, `spotlessApply`. This can be done from the command line `./gradlew spotlessApply` or as a gradle target from your IDE.

* If you are using IntelliJ IDEA, you can install the [Spotless Gradle plugin](https://plugins.jetbrains.com/plugin/18321-spotless-gradle) to get an easy and quick way of running the Spotless target for the current editor.

* To make sure your commits always pass the Spotless check, you can install a git pre-commit hook. The hook is optional to use. If you want to use it, you must tell git to pick up hooks from the directory containing the hook. To do this, run this from your repo root: `git config core.hooksPath utils/git-hooks`.

* Finally, you can also use the Palantir formatting directly. This will skip the additional non-Palantir rules we have in Spotless, but these are few and unlikely to affect most cases. For IntelliJ, there is the [Palantir plugin](https://plugins.jetbrains.com/plugin/13180-palantir-java-format) that is supposed to do that, but at the moment it unfortunately seems to be broken.

### Hot-swapping
See the [Fabric documentation](https://docs.fabricmc.net/develop/getting-started/intellij-idea/launching-the-game#hotswapping-classes) on how to set up hot-swapping for both regular classes and mixins.

### Run Configurations and Authenticating
See the [Fabric documentation](https://docs.fabricmc.net/develop/getting-started/setting-up) for how to set up your IDE, IntelliJ is recommended but Visual Studio Code is also supported. After running Initial Setup, run configurations should appear automatically (note that you might have to restart your IDE after Initial Setup).

In order to authenticate with a Microsoft account for login, run `./gradlew microsoftLogin` and follow the instructions.

If you want to use multiple accounts, you can run `./gradlew microsoftLogin --profile=<name>` to login with a named account, then configure the run configuration to use the desired profile by using `runClient --profile=<name>`.

License
========

Wynntils is licensed under the license [GNU Lesser General Public License v3.0](https://github.com/Wynntils/Wynntils/blob/main/LICENSE)

Unless specified otherwise, All the assets **are over Wynntils domain © Wynntils**.
