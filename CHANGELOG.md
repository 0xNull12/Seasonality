# Changelog
I'll use this to keep a brief record of my updates these aren't final changes.

My list of goals is located in todo.md

## [Unreleased]

## [0.1.4-beta] - 14/12/2026
> Due to issues with the project, I wasn't able to document all the changes sorry :(

I'm testing it; I'm not releasing it right away, even though there's a crash report on the server side, because of the problems I had with Git and the fact that I haven't touched the project in almost two months, and I don't know what I did with most of it

### Added
- 2 settings have been added: `disablesSeasonalSnow` (by biome) and `disableSeasonalSnow` (global) to disable snow:
 - `disablesSeasonalSnow`: can only be edited in `biome_profiles.json` and applies per biome
 - `disableSeasonalSnow`: completely disables snow globally, regardless of whether you have configured `disablesSeasonalSnow`
- An option has been added to the `sereneseasonsclock` configuration. This is in case you want to revert to the Serene Seasons seasonal clock by default, but it requires restarting the game
- Calendar has been added to the API (`SeasonalityItems`)
- `isSeasonalSnowDisabled` method to check per-biome snow disabling
- Backward compatibility with the old JSON format for `disablesSeasonalSnow`
- `Weather2Config.bake()` to refresh Weather2 compatibility settings on config change
- Almost all existing settings are now synced, not just time settings
- `broadcastConfigToClients` method to notify connected players of configuration changes
- `getTropicalPalette` method for the tropical palette cache
- `getCalendar()` method to cache `TemporalCalendar` instances, plus `cachedCalendar` and `cachedCalendarTicks` fields
- `apply` and `flushPendingSyncs` methods to handle client sync packets reliably
- `ASM_LOGGER` for logging in `SeasonalityClassTransformer`
- `parseCsv`, `arrayToString`, and `newCache.isEmpty()` check for config parsing robustness
- Improvements to `isDimensionWhitelisted` and `getDefaultDurationSettings`

### Changed
- `seasonality_weather2` config category renamed to `Weather2RemasteredCompat`
- `seasonality_climate` config category renamed to `Climate`
- `ItemTemporalChronometer` renamed to `ItemCalendar` for better logic
- Migrated from the old system to the `Config` notation
- `ConfigLoader` replaced with `TemporalConfig` throughout the codebase
- Long fully-qualified names shortened (e.g. `com.oxnull.seasonality.compat.weather2.Weather2Compat.isLoaded()` → `Weather2Compat.isLoaded()`)
- `SeasonalOrbitalCalculator` now uses configurable `dayDuration` instead of a hardcoded value
- `SereneSeasonsAliasInstaller.install()` moved from `preInit` to `construct` for earlier registration
- `ClimateRecalculationHandler.processChunk` now pre-filters warm biomes to skip unnecessary block checks
- `enumCache` changed from `HashMap` to `ConcurrentHashMap`
- `BYTECODE_CACHE` changed from `HashMap` to `ConcurrentHashMap`
- `SyncedConfigEntry.value` marked as `volatile`
- Client cache fields marked as `volatile` (`TemporalManager`, `EventBusRegistrar`, `SeasonalityCompatAdapter`)
- `onClientTick` simplified to remove a redundant reset
- `getServerTemporalState` now uses the cached calendar
- `Gradle` updated from `9.9.1` to `9.9.4`; `CoroUtils` dependency now via `curse.maven` instead of local files

### Fixed
- Fixed a bug where `timeToRecalculateSnow` didn't actually do anything; it now functions as intended
- Fixed a [server-side crash](https://github.com/0xNull12/Seasonality/issues/1) reported by user `seedling`
- Fixed a bug where chunks would reload every 10 seconds regardless of `timeToRecalculateSnow` configuration
- Fixed `ItemCalendar` phase property returning invalid values in whitelisted dimensions
- Fixed `hasWallGlass` using hardcoded height instead of `greenhouseGlassMaxHeight`
- Fixed `CycleSyncPacket` discarding packets when `player` was `null`, leaving new players desynchronized until relog
- Fixed thread-safety in `recalculationQueue` using `ConcurrentLinkedQueue`
- Fixed color cache fields not marked as `volatile`
- Fixed `getOptimizedPalette` returning `null` on first call
- Fixed client cache fields not marked as `volatile`

### Removed
- The Serene Seasons Seasonal Clock has been removed by default, though it can be re-enabled using the `sereneseasonsclock` setting mentioned above
- By default, you are no longer prompted to download the asset files unless you enable `sereneseasonsclock` to download its corresponding textures
- `guiFactory` removed due to migration to the `Config` notation
- References to `ConfigLoader` removed
- Unnecessary imports removed (`ConfigLoader`, `AgriculturalConfig`, `TemporalConfig` in some files)
- `ChronometerAnimationState` method removed from `ItemCalendar`
- Duplicate ice and snow logic removed from `ClimateRecalculationHandler.processChunk`
- `SeasonStateAdapter` dead code removed from `SeasonalityCompatAdapter`
- Unnecessary line break containing `ResourceLocation` removed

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
