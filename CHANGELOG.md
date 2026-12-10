# Changelog

All notable changes to the `mapget` project are documented in this file.

## [1.4.2] - 2026-12-10

### Added
- Support for `26.3` and `26.4`

### Changed
- `mapget` is now lowercased everywhere

## [1.4.1] — 2026-08-19

### Added
- Image size limit bypass.
- Support for Minecraft 26.3 and 26.4.

### Changed
- Added `purpur` loader to the release workflow.
- Plugin name lowercased (`mapget`).

## [1.4.0] — 2026-08-16

### Added
- Multi-deletion (delete several maps at once with `/map remove`).
- Multi-map grid output.
- Pages in `/map list`.
- `params` column (map parameters).

### Changed
- Whitelist config refactored.

## [1.3.0] — 2026-08-11

### Added
- Domain whitelist/blacklist.
- Ownership check bypass.
- MiniMessage format support.
- Image hash checking.
- Database utility and database schema sync.
- Image recovery.
- `/map remove` command with deletion confirmation.
- `/map list` command.

### Fixed
- Server freezing when creating a map.
- Local file removal.
- `processResources` task failure.
- Validate ownership before delete confirmation.
- Description: `/map get` acted like `/map reload`.

### Changed
- Updated API version and information in `plugin.yml`.
- Reworked `/map description`.
- Simplified supported data version initialization.
- Rewritten config descriptions.
- Fixed compiler warnings, removed unused imports.
- Moved the `Argument` interface to `technical`.
- Updated JDK to 25 in the workflow.

## [1.2.1] — 2026-05-23

### Added
- Better `/map update` for console.

### Changed
- Minor optimization.
- Beta builds removed from the workflow.

## [1.2.0] — 2026-05-11

### Added
- Update checking (including beta versions).
- Option to disable update checking.
- Forced update check.
- Build number added to the version.

### Fixed
- Opening a link from console.
- Always used the latest endpoint.

### Changed
- Beta builds excluded from version comparison.

## [1.1.0] — 2026-05-10

### Added
- New `/map help` with descriptions and a long description.
- Map lore (description) and timestamps.
- Creating temp maps when the `map.temp` setting is disabled.
- `/map get <arg>:<val>` syntax.
- `getArgumentMap()` method.
- Running `/map help get` on click.

### Fixed
- Link was always `null`.
- `UnsupportedTemporalTypeException`.

### Changed
- Old configs are now stored in the `backup` folder.
- Using `Mapget` instead of `JavaPlugin`.
- Removed unused imports.
- Added beta release builds to the workflow.

## [1.0.2] — 2026-05-05

### Fixed
- `/map reload` ignored missing permissions.

### Changed
- Updated the list of supported (tested) versions, added 26.1.2.
- Added a supported Minecraft versions table to the README.

## [1.0.1] — 2026-04-30

### Added
- Server version check with a warning if it is not supported.
- Tag check in the workflow (trigger only if code is updated).

## [1.0.0] — 2026-04-04

### Added
- Initial release of the mapget plugin.
