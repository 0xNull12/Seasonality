# Changelog
I'll use this to keep a brief record of my updates these aren't final changes.

My list of goals is located in todo.md

## [Unreleased]

## [0.1.4-beta] - 12/20/2026
> Due to some issues with the project, a few minor changes may have been left out. Sorry about that!

### Added
* **Snow Accumulation Over Time:** Snow now accumulates layer by layer as it falls and melts gradually
* **Full Control Over Snow:** Two settings have been added to disable snow:
  * `disableSeasonalSnow` (global setting): Disables seasonal snow worldwide.
  * `disablesSeasonalSnow` (`biome_profiles.json`): Allows you to disable snow in specific biomes (backward compatible with previous JSON formats).
* **Optional classic clock:** The `sereneseasonsclock` option was added to re-enable the classic *Serene Seasons* clock (requires restarting the game).
* **Full synchronization on servers:** Almost all configuration options now automatically synchronize from the server to connected players

### Bug fixes
* **Server crash fixed:** Fixed the server startup error reported by [seedling](https://github.com/0xNull12/Seasonality/issues/1).
* **Constant chunk reloading fixed:** A bug that forced chunks to reload every 10 seconds, ignoring `timeToRecalculateSnow`, has been fixed, and this option now works correctly.
* **Multiplayer desynchronization fixed:** New players will no longer join with an out-of-sync season cycle until they reconnect.
* **Greenhouse detection:** The maximum height of greenhouse glass now respects `greenhouseGlassMaxHeight` instead of using a fixed limit.
* **Stability and calendar:** Incorrect values in the calendar within whitelisted dimensions were corrected, and multithreaded cache stability was improved.

### Removed
* **Classic Clock Disabled by Default:** You will no longer be prompted to download resource files when launching the game unless you manually enable the `sereneseasonsclock` option.
* Cleanup of obsolete code, old configuration loaders, and duplicate ice/snow checks.

### Internal Improvements and Changes
* **Improved performance:** The mod now ignores warm biomes by default during climate checks and caches the calendar to reduce CPU usage.
* **More organized configuration:** Categories have been renamed to `Seasonality/Weather2` and `Seasonality/Climate`, migrating to Forge’s standard `@Config` system. This breaks old configurations 
* **Support for custom day duration:** Season calculations now use the value set in `dayDuration` instead of a fixed value.
* **Item and API updates:** `ItemTemporalChronometer` was renamed to `ItemCalendar` and added to the API (`SeasonalityItems`) to facilitate integration with other mods.
* **Earlier compatibility loading:** *Serene Seasons* alias registration now occurs in the `construct` phase to avoid conflicts with other mods.

---

### [0.1.3-beta] - November 22, 2026

### What's New
- The greenhouse glass texture is now transparent (so it no longer looks like a blue concrete block)
- This feature [SereneSeasons/#545](https://github.com/Glitchfiend/SereneSeasons/issues/545) has been implemented with new /sduration commands to configure it
- A paper calendar has been added to replace the seasonal clock to avoid copyright issues
- .cfg options can now be edited from the game settings

### Changes
- Compatibility with mods that rely heavily on Serene Seasons has been improved to prevent crashes

### Fixes
- Fixed a crash caused by mods that required Serene Seasons to run in a specific order (FutureMC, Farmer’s Delight Legacy, and others)

### [0.1.2-beta] - 11/20/2026

### Fixed
- Fixed a crash caused by `incompatible:sereneseasons` when loading Serene Seasons compatibility

### [0.1.1-beta] - 11/19/2026

#### What's New

- Added a dynamic, generic ASM ClassTransformer for the Serene Seasons API domains to enable deep compatibility with external mods without rigid dependencies.
- Added RAM configuration merging in postInit to integrate external mods

#### Fixes

- Fixed a bug where, upon changing seasons, fragments would not update until the player performed an action within them.
- Fixed the recipes for greenhouse glass and sensors.
- Fixed a fatal loop of NoClassDefFoundError and NoSuchFieldError errors upon game startup, caused by a conflict in mod classification and the lack of hard-coded configuration values in the Serene Seasons simulation stubs.

#### Performance

- Snow calculations when loading new chunks have been optimized.
- The melting process has been optimized: previously, layers 0 through 255 were evaluated; now, the system only checks for snow on the surface, making it more efficient.

### [0.1.0-beta] - 11/15/2026
- The assets.json list has been reduced to include only the seasonal clock
- The final Seasonality logo has been created
- Custom textures for the blocks have been created
- In `gradle.properties`, RAM usage has been reduced to 1 GB (for my PC), and `mod_url` has been updated from GitHub to Codeberg
- Support for Weather2 Remastered has been added, but it is still in the very early stages
- A new section dedicated to Weather2 Remastered has been added to the mod’s settings
- Unnecessary logs (from the sensor and enabled when `DEBUG_SENSORS` is set to `true`) have been removed from the console.

Everything is almost ready to release the first beta version on CurseForge
