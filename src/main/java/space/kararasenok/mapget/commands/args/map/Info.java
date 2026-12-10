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
import space.kararasenok.mapget.utils.MiniMessage;

public class Info implements Argument {
    public static final String NAME = "info";
    public static final String DESC = "Show information about map";
    public static final String LONGDESC = "Show detailed information about a map.\nThe creator's UUID is only visible with the mapget.info.uuid permission (operators have it by default).\n\n<gold><b>Usage:</b></gold>\n<aqua>/map info <id></aqua> - Show information about a map";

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
    public String description(boolean showLong) { return showLong ?  LONGDESC : DESC; }

    @Override
    public void handler(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(MiniMessage.deserialize("<red>Only players can execute this command!"));
            return;
        }

        if (args.length == 1) {
            sender.sendMessage(MiniMessage.deserialize("<red>Map ID required."));
            return;
        }

        int mapId;
        try {
            mapId = Integer.parseInt(args[1]);
        } catch (NumberFormatException e) {
            sender.sendMessage(MiniMessage.deserialize("<red>This isn't a number"));
            return;
        }

        MapEntry map = mapsClass.getMapData(mapId);
        if (map == null) {
            sender.sendMessage(MiniMessage.deserialize("<red>Map not found."));
            return;
        }

        if (!mapsClass.checkIfPlayerOwnsMap(player, mapId)) {
            sender.sendMessage(MiniMessage.deserialize("<red>You need to own this map to get information about it"));
            return;
        }

        String creatorName = Bukkit.getOfflinePlayer(java.util.UUID.fromString(map.creator())).getName();
        if (creatorName == null) creatorName = map.creator();

        boolean canSeeUuid = player.hasPermission("mapget.info.uuid");
        String creator = canSeeUuid
                ? String.format(
                        "<hover:show_text:'%s'><aqua>%s</aqua></hover> <dark_gray>(<hover:show_text:'%s'><gray>%s</gray></hover>)</dark_gray>",
                        creatorName, creatorName, map.creator(), shortUuid(map.creator()))
                : String.format("<aqua>%s</aqua>", creatorName);

        // Status
        String status;
        File imgFile = new File(plugin.getDataFolder(), map.localPath());
        boolean fileExists = imgFile.exists();
        MapView view = Bukkit.getMap(mapId);
        boolean rendererApplied = view != null && view.getRenderers().stream()
                .anyMatch(r -> r instanceof StaticImageRenderer);

        if (!fileExists) {
            status = "<red>file missing";
        } else if (!rendererApplied) {
            status = "<yellow>renderer not applied";
        } else {
            status = "<green>OK";
        }

        // Created: taken from the local image file's last modified time
        String created = "unknown";
        if (fileExists) {
            try {
                Path path = imgFile.toPath();
                created = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
                        .withZone(ZoneId.systemDefault())
                        .format(Files.getLastModifiedTime(path).toInstant());
            } catch (Exception ignored) {
            }
        }

        String sb = String.format(
                "<gold>Map ##id% — Info\n".replace("#id%", String.valueOf(mapId))
                + "<gray>ID: <white>%d\n"
                + "<gray>Creator: %s\n"
                + "<gray>URL: <white><click:open_url:'%s'>%s</click>\n"
                + "<gray>Local file: <white>%s\n"
                + "<gray>Size: <white>%s\n"
                + "<gray>Cropped: <white>%s\n"
                + "<gray>Hash: <white><hover:show_text:'%s'><gray>%s</gray></hover>\n"
                + "<gray>Status: %s\n"
                + "<gray>Created: <white>%s",
                map.mapId(),
                creator,
                map.url(),
                map.url(),
                map.localPath(),
                sizeText(map.params()),
                croppedText(map.params()),
                map.hash() == null ? "" : map.hash(),
                shortHash(map.hash()),
                status,
                created
        );

        sender.sendMessage(MiniMessage.deserialize(sb));
    }

    private static String shortUuid(String uuid) {
        if (uuid == null || uuid.length() < 12) return uuid == null ? "" : uuid;
        return uuid.substring(0, 8) + "-...";
    }

    private static String shortHash(String hash) {
        if (hash == null || hash.isBlank()) return "none";
        if (hash.length() < 12) return hash;
        return hash.substring(0, 4) + "..." + hash.substring(hash.length() - 4);
    }

    private static String sizeText(String params) {
        int[] size = parseSize(params);
        int tile = parseTile(params);
        return String.format("%dx%d grid, tile %d (of %d)", size[0], size[1], tile + 1, size[0] * size[1]);
    }

    private static String croppedText(String params) {
        if (params == null) return "false";
        return params.contains("crop:true") ? "true" : "false";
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
