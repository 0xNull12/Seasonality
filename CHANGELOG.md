# Changelog
I'll use this to keep a brief record of my updates these aren't final changes.

My list of goals is located in todo.md

### [0.1.4-beta] - In development

#### What's New
I'm implementing an idea from Serene Seasons [SereneSeasons/#545](https://github.com/Glitchfiend/SereneSeasons/issues/545) that I think is a great idea, even though it hasn't been implemented yet

### [0.1.3-beta] - 11/22/226

### What's New
- The greenhouse glass texture is now transparent (so it no longer looks like a blue concrete block)

### Fixes
- Fixed a bug that caused the program to crash unexpectedly due to outdated dependencies (FutureMC, Farmer's Delight Legacy, and others)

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
