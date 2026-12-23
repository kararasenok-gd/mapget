# Changelog

All notable changes to the `mapget` project are documented in this file.

## [1.6.0] - 2026-12-13

### Added
- Configurable per-player cooldown for `/map get` requests, with a bypass permission.
- Notification to everyone with `mapget.update` permission about new updates

### Changed
- `Not tested` message in logs

## [1.5.3] - 2026-12-22

### Added
- Minecraft 26.4.1 support (actually i again changed some numbers in code and build workflow)

## [1.5.2] - 2026-12-13

### Added
- Ability to disable bStats metrics (i forgor 💀)

## [1.5.1] - 2026-12-13

### Added
- bStats (idk why, but why not?)

### Removed
- 1.21.X from supported versions list

## [1.5.0] - 2026-12-11

### Added
- SSRF Protection
- Redirects limitation
- Auto deletion of "dead" files
- WebP support
- Information about map (`/map info`)
- Map grids are now grouped in `/map list`
- `messages.yml` with every player-facing message (command feedback, errors, help screens, failure reasons) in MiniMessage format and `%placeholder%` support; new messages are merged into the file automatically, the previous version is backed up to `backup/`

### Changed
- Commands descriptions (`/map help`)
- `/map list` pagination now counts grids instead of individual maps
- `/map reload` now also reloads `messages.yml`
- `/map list` shows the real grid size of a single map instead of a hardcoded `1x1`

### Fixed
- `org.bukkit.map.MapPalette has been deprecated and marked for removal` when compiling
- Redirects can bypass domain check
- Missing `Content-Length` header can bypass size checks
- `NullPointerException` when running `/map help` with an unknown command

## [1.4.2] - 2026-12-10

### Added
- Support for `26.3` and `26.4`

### Changed
- `mapget` is now lowercased everywhere

## [1.4.1] — 2026-08-19

### Added
- Image size limit bypass.

### Changed
- Added `purpur` loader to the release workflow.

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
