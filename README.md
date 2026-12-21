# mapget

[![wakatime](https://wakatime.com/badge/user/d0f907bb-6f68-432d-b241-cfa014b3ae15/project/ae13d3cf-89ac-4454-a7bf-d3b4b140288d.svg)](https://wakatime.com/badge/user/d0f907bb-6f68-432d-b241-cfa014b3ae15/project/ae13d3cf-89ac-4454-a7bf-d3b4b140288d)
[![Modrinth](https://img.shields.io/modrinth/dt/mapget?logo=modrinth&label=downloads)](https://modrinth.com/plugin/mapget)
[![bStats Servers](https://img.shields.io/badge/dynamic/json?url=https%3A%2F%2Fbstats.org%2Fapi%2Fv1%2Fplugins%2F36027%2Fcharts%2Fservers%2Fdata%2F%3FmaxElements%3D1&query=%24%5B0%5D%5B1%5D&label=servers&color=blue)](https://bstats.org/plugin/bukkit/mapget/36027)

A simple [Paper](https://papermc.io) plugin that turns any image into Minecraft maps — from a single map to a full multi-map grid.

## Features

- Convert an image from a URL into one or more in-game maps
- Create map grids (`size:3x2`) that render a single large image across multiple maps
- Optional image cropping instead of 1:1 resizing
- Temporary maps stored only in RAM, or persistent maps in a local database
- Fine-grained configuration: map name and lore, network timeouts, file size limits, domain whitelist/blacklist, timestamps and more
- Fully customizable messages in [MiniMessage](https://docs.advntr.dev/minimessage/format.html) format

## Requirements

- [Paper](https://papermc.io) (or compatible fork, e.g. Purpur) server
- Java 25 or later

## Supported Minecraft versions

`✅` — supported · `⚠️` — not tested · `❌` — not supported

| Version     | Support        |
| ----------- | -------------- |
| 1.20.X      | ❌             |
| 1.21.X      | ⚠️ since 1.3.0 |
| 26.1–26.4.1 | ✅             |

## Installation

> [!TIP]
> You can also build the plugin yourself — see [Building](#building).

<details open>
<summary><strong>From Modrinth</strong></summary>

1. Go to the [Modrinth page](https://modrinth.com/plugin/mapget)
2. Click **Download** and select your server version
3. Drop the `.jar` file into your server's `plugins` folder

</details>

<details>
<summary>From GitHub Releases</summary>

1. Go to the [Releases](https://github.com/kararasenok-gd/mapget/releases) page
2. Download the `.jar` file from the latest release
3. Drop it into your server's `plugins` folder

</details>

Then restart the server. A `config.yml` and a `messages.yml` file will be generated in `plugins/mapget/`.

## Usage

The plugin provides a single `/map` command with the following subcommands:

| Command                 | Description                               | Permission                         |
| ----------------------- | ----------------------------------------- | ---------------------------------- |
| `/map get <url> [args]` | Download and convert an image into map(s) | `mapget.get` (everyone by default) |
| `/map list [page]`      | List created maps                         | `mapget.get`                       |
| `/map info [id]`        | Information about map                     | —                                  |
| `/map remove`           | Delete maps (with confirmation)           | `mapget.get`                       |
| `/map reload`           | Reload the configuration                  | `mapget.reload`                    |
| `/map update`           | Check for plugin updates                  | `mapget.update`                    |
| `/map help`             | Show help                                 | —                                  |

`/map get` accepts inline arguments in `arg:<value>` form:

```text
/map get https://example.com/image.png size:3x2
/map get https://example.com/image.png crop:true temp:true
/map get https://example.com/image.png sizeX:3 sizeY:2
```

| Argument | Aliases             | Description                                                                            |
| -------- | ------------------- | -------------------------------------------------------------------------------------- |
| `url`    | `link`, `href`, `u` | Image URL                                                                              |
| `crop`   | `trim`, `cut`, `c`  | Crop the image instead of resizing it to 1:1                                           |
| `temp`   | `temporary`, `t`    | Create a temporary map (requires `allowTemporaryMaps` or the `mapget.temp` permission) |
| `size`   | `dimensions`        | Grid size, `<width>x<height>` (limited by `maxGridSize`)                               |
| `sizeX`  | `width`, `x`        | Grid width                                                                             |
| `sizeY`  | `height`, `y`       | Grid height                                                                            |

## Configuration

After the first launch, a `config.yml` and a `messages.yml` are generated in `plugins/mapget/`. Changes can be applied with `/map reload`.

<details>
<summary>Key settings</summary>

| Setting                                         | Default                              | Description                                                            |
| ----------------------------------------------- | ------------------------------------ | ---------------------------------------------------------------------- |
| `map.temp`                                      | `false`                              | Store maps only in RAM (cleared on restart) instead of the database    |
| `map.name`                                      | `<gold>Image #%id%`                  | Default map name (supports `%id%`)                                     |
| `map.lore`                                      | `<gray>Created by <aqua>%player%...` | Default map lore (supports `%id%`, `%player%`, `%url%`, `%timestamp%`) |
| `map.cropDefault`                               | `false`                              | Crop images by default instead of resizing                             |
| `map.maxGridSize`                               | `5`                                  | Maximum width/height accepted by `size:<w>x<h>`                        |
| `map.requestCooldownSeconds`                    | `10`                                 | Minimum time between `/map get` requests per player; `0` disables it   |
| `map.allowTemporaryMaps`                        | `false`                              | Allow temporary maps via `temp:<true/false>`                           |
| `map.tryToRecover`                              | `true`                               | Re-download images missing from local storage                          |
| `connection.timeout` / `connection.readTimeout` | `5000` / `10000`                     | Network timeouts in milliseconds                                       |
| `connection.maxSize`                            | `8`                                  | Maximum downloaded file size in MB                                     |
| `connection.whitelist.domains`                  | `["*"]`                              | Allowed domains (`*` disables the whitelist)                           |
| `connection.whitelist.actAsBlacklist`           | `false`                              | Turn the domain list into a blacklist                                  |
| `timestamp.format` / `timestamp.utcOffset`      | `yyyy-MM-dd HH:mm:ssXXX` / `+00:00`  | `%timestamp%` placeholder formatting                                   |
| `updates.check` / `updates.beta`                | `true` / `false`                     | Update checking and beta channel                                       |

</details>

For the full annotated configuration, see [config.yml](src/main/resources/config.yml).

### Messages

Every player-facing message lives in `messages.yml`: command feedback, errors, help screens and the download failure reasons. The file has two sections: `global` for messages reused by several commands (permission denied, "only players", failed ownership checks, the map creation/loading errors) and `commands`, where messages are grouped by subcommand as `commands.<command name>.<string name>` — the `/map` command itself is `commands.map`.

All of them use the [MiniMessage](https://docs.advntr.dev/minimessage/format.html) format — preview them in the [web UI](https://webui.advntr.dev/). Placeholders are written as `%name%` (for example `%id%`, `%count%`, `%args%`) and are documented next to every message. Removed or empty keys automatically fall back to the defaults bundled with the plugin, so deleting a line is always safe. When an update adds new messages, they are merged into your `messages.yml` on startup and on `/map reload` — the previous file is backed up to `backup/<timestamp>-messages.yml`, and your own texts and the file comments are kept. Messages are applied with `/map reload`, except the `/map` entry in the built-in `/help`, which needs a restart.

For the full annotated message list, see [messages.yml](src/main/resources/messages.yml).

## Permissions

| Permission                | Default  | Description                                          |
| ------------------------- | -------- | ---------------------------------------------------- |
| `mapget.get`              | everyone | Access to `/map get`                                 |
| `mapget.temp`             | op       | Create temporary maps even when disabled in config   |
| `mapget.reload`           | op       | Access to `/map reload`                              |
| `mapget.update`           | op       | Access to `/map update`                              |
| `mapget.bypass.ownership` | —        | Bypass map ownership checks                          |
| `mapget.bypass.size`      | —        | Bypass the `maxGridSize` limit                       |
| `mapget.bypass.ratelimit` | —        | Bypass the `/map get` request cooldown               |
| `mapget.info.uuid`        | op       | Show the map creator's full UUID in `/map info`      |
| `mapget.bypass`           | —        | Bypass all mapget restrictions (parent of the above) |
| `mapget.*`                | —        | All permissions                                      |

## Building

Make sure you have Java 25 installed, then run:

```bash
./gradlew build
```

The compiled `.jar` file will be located in `build/libs/`.

To spin up a test server with the plugin installed:

```bash
./gradlew runServer
```

## Found a bug or want to suggest something?

[Open an issue](https://github.com/kararasenok-gd/mapget/issues) and tell us what to report or what to add!
