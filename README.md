# Quick Command Manager

**Minecraft:** 1.21.1  
**Mod loader:** NeoForge 21.1.172  
**Java:** 21  
**Side:** Client-only

Press **N** in-game to open the manager. Click a saved command to run it. Commands are sent through the normal client command connection, so the server still enforces its usual permissions.

## Build with GitHub Actions

This project includes `.github/workflows/build.yml`.

1. Push the project to GitHub (or open **Actions** and run **Build NeoForge mod** manually).
2. Open the completed workflow run and download the `QuickCommandManager-1.0.0` artifact.
3. Extract the artifact ZIP. It contains `quickcommandmanager-1.0.0.jar`.

The workflow uses Java 21 and Gradle 8.10.2, then runs `gradle build` and uploads the resulting JAR.

## Build locally

Install JDK 21 and Gradle 8.10.2 or newer compatible Gradle 8.x, then run:

```bash
gradle build
```

The mod JAR is written to `build/libs/`.

## Install

Put `quickcommandmanager-1.0.0.jar` in the `mods/` folder of a Minecraft 1.21.1 installation using NeoForge 21.1.x.

Saved commands are stored in `config/quickcommandmanager.json`.
