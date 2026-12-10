package space.kararasenok.mapget.commands.args.map;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.map.MapView;

import space.kararasenok.mapget.Mapget;
import space.kararasenok.mapget.technical.Argument;
import space.kararasenok.mapget.technical.MapEntry;
import space.kararasenok.mapget.technical.StaticImageRenderer;
import space.kararasenok.mapget.utils.Maps;
import space.kararasenok.mapget.utils.Messages;
import space.kararasenok.mapget.utils.MiniMessage;

public class Info implements Argument {
    public static final String NAME = "info";

    private final Mapget plugin;
    private final Maps mapsClass;
    public Info(Mapget plugin, java.sql.Connection conn) {
        this.plugin = plugin;
        this.mapsClass = new Maps(plugin, conn, plugin.logger, plugin.getDataFolder());
    }

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public String description(boolean showLong) {
        return plugin.messages().raw(showLong ? "commands.info.long-desc" : "commands.info.desc");
    }

    @Override
    public void handler(CommandSender sender, String[] args) {
        Messages messages = plugin.messages();

        if (!(sender instanceof Player player)) {
            messages.send(sender, "global.player-only");
            return;
        }

        if (args.length == 1) {
            messages.send(sender, "commands.info.no-id");
            return;
        }

        int mapId;
        try {
            mapId = Integer.parseInt(args[1]);
        } catch (NumberFormatException e) {
            messages.send(sender, "commands.info.not-a-number");
            return;
        }

        MapEntry map = mapsClass.getMapData(mapId);
        if (map == null) {
            messages.send(sender, "global.map-not-found");
            return;
        }

        if (!mapsClass.checkIfPlayerOwnsMap(player, mapId)) {
            messages.send(sender, "commands.info.not-owned");
            return;
        }

        String creatorName = Bukkit.getOfflinePlayer(java.util.UUID.fromString(map.creator())).getName();
        if (creatorName == null) creatorName = map.creator();

        boolean canSeeUuid = player.hasPermission("mapget.info.uuid");
        String creator = canSeeUuid
                ? messages.raw("commands.info.creator",
                        "name", creatorName,
                        "uuid", map.creator(),
                        "short-uuid", shortUuid(map.creator()))
                : messages.raw("commands.info.creator-short", "name", creatorName);

        // Status
        String status;
        File imgFile = new File(plugin.getDataFolder(), map.localPath());
        boolean fileExists = imgFile.exists();
        MapView view = Bukkit.getMap(mapId);
        boolean rendererApplied = view != null && view.getRenderers().stream()
                .anyMatch(r -> r instanceof StaticImageRenderer);

        if (!fileExists) {
            status = messages.raw("commands.info.status-missing-file");
        } else if (!rendererApplied) {
            status = messages.raw("commands.info.status-no-renderer");
        } else {
            status = messages.raw("commands.info.status-ok");
        }

        // Created: taken from the local image file's last modified time
        String created = messages.raw("commands.info.created-unknown");
        if (fileExists) {
            try {
                Path path = imgFile.toPath();
                created = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
                        .withZone(ZoneId.systemDefault())
                        .format(Files.getLastModifiedTime(path).toInstant());
            } catch (Exception ignored) {
            }
        }

        String info = messages.raw("commands.info.format",
                "id", map.mapId(),
                "creator", creator,
                "url", map.url(),
                "file", map.localPath(),
                "size", sizeText(map.params()),
                "cropped", croppedText(map.params()),
                "hash", map.hash() == null ? "" : map.hash(),
                "hash-short", shortHash(map.hash()),
                "status", status,
                "created", created);

        sender.sendMessage(MiniMessage.deserialize(info));
    }

    private static String shortUuid(String uuid) {
        if (uuid == null || uuid.length() < 12) return uuid == null ? "" : uuid;
        return uuid.substring(0, 8) + "-...";
    }

    private String shortHash(String hash) {
        if (hash == null || hash.isBlank()) return plugin.messages().raw("commands.info.hash-none");
        if (hash.length() < 12) return hash;
        return hash.substring(0, 4) + "..." + hash.substring(hash.length() - 4);
    }

    private String sizeText(String params) {
        int[] size = parseSize(params);
        int tile = parseTile(params);
        return plugin.messages().raw("commands.info.size",
                "width", size[0],
                "height", size[1],
                "tile", tile + 1,
                "total", size[0] * size[1]);
    }

    private String croppedText(String params) {
        return plugin.messages().raw(params != null && params.contains("crop:true")
                ? "global.boolean-true"
                : "global.boolean-false");
    }

    private static int[] parseSize(String params) {
        if (params != null) {
            for (String param : params.split(" ")) {
                if (!param.startsWith("size:")) continue;
                String[] dimensions = param.substring(5).split("x", -1);
                if (dimensions.length == 2) {
                    try {
                        return new int[]{Integer.parseInt(dimensions[0]), Integer.parseInt(dimensions[1])};
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
        }
        return new int[]{1, 1};
    }

    private static int parseTile(String params) {
        if (params != null) {
            for (String param : params.split(" ")) {
                if (!param.startsWith("tile:")) continue;
                try {
                    return Integer.parseInt(param.substring(5));
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return 0;
    }
}
