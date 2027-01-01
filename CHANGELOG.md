# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Fixed

- Fixed some Forge mods crashing the game on startup when their mixins ship without a refmap

## [1.1.13] - 2026-12-29

### Changed

- Fabric Language Kotlin is now required
- Stopped logging warnings about mods that aren't installed
- Reduced memory usage with Forge mods installed

### Fixed

- Fixed Antimations crashing the game when joining a world
- Fixed HitSpan's config and HUDs not loading
- Fixed many Forge mods made for OneConfig 0 crashing or losing their config, HUDs, keybinds, or events
- Fixed HUDs of OneConfig 0 mods not staying in place when the window is resized
- Fixed Voxyl, and the Chat and Environmental mods by ChromaticForge, being blocked
- Fixed the game crashing when a Forge mod lists a mixin config that doesn't exist
- Fixed Forge mods not being told when a player dies in singleplayer
- Fixed Forge mods not being told when an entity's name tag, or your own player seen from another camera, has finished rendering
- Fixed Forge mods not being told when magma cubes and ridden horses jump
- Fixed Forge mod configs saved as UTF-16 being reset to defaults the next time they were loaded
- Fixed Forge mods made for OneConfig 0 forgetting saved data that isn't shown in their settings menu
- Fixed cached Forge mods from older versions of Forge Compat never being deleted and filling up disk space
- Fixed Forge coremods without a regular mod class (e.g. Gui Scale Mod) not starting
- Fixed Forge mods that bundle an early Hypixel Mod API, such as BetterNickname, failing to start
- Fixed Forge mods that hook into the server connection breaking replays
- Fixed chat messages of OneConfig 0 mods showing & color codes as text

## [1.1.12] - 2026-12-24

### Changed

- Improved event performance

### Fixed

- Fixed Rescale breaking other mods that change the game renderer
- Fixed F11 when Essential's borderless window setting is on
- Fixed Forge sound events not firing with SoundFix

## [1.1.11] - 2026-12-13

### Fixed

- Fixed Xaero's World Map stuck on "Preparing World Map..." and waypoints crashing on servers
- Fixed Xaero's Minimap not rendering
- Fixed Essential 1.5.3 mixins not loading
- Fixed dark block icons in JEI

## [1.1.10] - 2026-12-11

### Fixed

- Fixed Forge mods that inject into GuiIngameForge.renderGameOverlay (e.g. Myau HUD) not rendering

## [1.1.9] - 2026-11-30

### Fixed

- Fixed crash on launch on macOS when launcher is on an external drive
- Fixed compatibility with Slinky

## [1.1.8] - 2026-11-29

### Fixed

- Posted LivingHurtEvent when entities take damage

## [1.1.7] - 2026-11-26

### Added

- Added slider and button options to the legacy OneConfig API
- Added theoretical LabyMod 3 support

### Changed

- Deferred legacy config registration

### Fixed

- Fixed coremods that patch HttpTexture/ImageBufferDownload (fixes Ears)
- Fixed a crash on launch with Argentum when a coremod rewrites WorldRenderer

## [1.1.5] - 2026-11-17

### Fixed

- Ignored broken tweakers, coremods and class references

## [1.1.4] - 2026-11-15

### Added

- Added even more Forge APIs

### Changed

- Optimized the event bus

### Fixed

- Fixed VisBarriers

## [1.1.3] - 2026-11-14

### Changed

- Blacklisted more obsolete mods

## [1.1.2] - 2026-11-14

### Changed

- Optimized per-frame calls and improved mod compatibility

## [1.1.1] - 2026-11-14

### Fixed

- Fixed compatibility with PolyZoom and possibly other FOV/zoom mods

## [1.1.0] - 2026-11-14

### Added

- Added CreamyKeys support (#3)

### Changed

- Supported generally all Forge mods instead of a whitelist

## [1.0.2] - 2026-11-10

### Added

- Added a mod list screen
- Added MumbleLink support
- Added AbuseNW support

### Fixed

- Fixed compatibility with more mods

## [1.0.1] - 2026-11-07

### Added

- Added Keystrokes compatibility

### Fixed

- Fixed Essential compatibility
- Fixed compatibility with more mods
