# Ping Offset Miner for Minecraft 26.3

A Fabric port of [xevalia’s Ping Offset Miner](https://github.com/Revvilon/PingOffsetMiner) for Minecraft Java Edition 26.3.

## Install

Use Java 25, Fabric Loader 0.20.1 or later, and Fabric API 0.161.0+26.3 or a newer build compatible with Minecraft 26.3. Download the mod JAR from [Releases](https://github.com/miningsick/ping-offset-miner/releases) and place it in your instance’s `mods` folder. Open the settings with `/pom`.

## Build from source

Use JDK 25. On Windows, run `./gradlew.bat build` in PowerShell. On Linux or macOS, run `./gradlew build`. The mod JAR is written to `build/libs`.

Gradle verifies the SHA-256 checksum of the [Minecraft 26.3 build of NoFrills 0.4.16](https://modrinth.com/mod/nofrills/version/gerF3bJn) and extracts its MIT-licensed owo-lib dependency. If you already have that exact archive, pass `-PowoArchiveFile="path/to/archive.jar"` to Gradle. The mod bundles owo-lib and Orbit as nested dependencies.

To test the port, open `/pom`, change and save a setting, then check block highlighting, break progress, and mining sounds in a supported area of Hypixel SkyBlock.
