package space.kararasenok.mapget.commands.args.map;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.map.MapView;
import space.kararasenok.mapget.Mapget;
import space.kararasenok.mapget.technical.Argument;
import space.kararasenok.mapget.technical.MapEntry;
import space.kararasenok.mapget.utils.Maps;
import space.kararasenok.mapget.utils.MiniMessage;

import java.sql.Connection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

public class List implements Argument {
    public static final String NAME = "list";
    public static final String DESC = "List your maps";
    public static final String LONGDESC = "Show a paginated list of maps created by you.\nEach entry has clickable actions to view the image, receive the map item back, or delete it — handy if you lost the map.\n\n<gold><b>Usage:</b></gold>\n<aqua>/map list</aqua> - Show the first page of your maps\n<aqua>/map list <page></aqua> - Show a specific page";

    private static final long CONFIRM_WINDOW_MS = 3000;
    private static final int MAPS_PER_PAGE = 10;
    private static final int GRIDS_PER_PAGE = 10;
    private static final int MAX_TILES_SHOWN = 6;

    private final Mapget plugin;
    private final Connection conn;
    private final Maps mapsClass;

    private final ConcurrentHashMap<UUID, Integer> pendingDeletes = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<UUID, Long> pendingDeleteTimestamps = new ConcurrentHashMap<>();

    public List(Mapget plugin, Connection conn) {
        this.plugin = plugin;
        this.conn = conn;
        this.mapsClass = new Maps(plugin, conn, plugin.logger, plugin.getDataFolder());
    }

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public String description(boolean showLong) { return showLong ?  LONGDESC : DESC; }


    private boolean giveMap(Player player, int mapId) {
        if (!mapsClass.checkIfPlayerOwnsMap(player, mapId)) {
            player.sendMessage(MiniMessage.deserialize("<red>Failed to check map ownership! Maybe you don't own this map or something went wrong (maybe map doesn't exist or database error)."));
            return false;
        }

        MapView mapView = Bukkit.getMap(mapId);
        MapEntry data = mapsClass.getMapData(mapId);

        ItemStack mapItem = mapsClass.getMapItem(mapView, player, mapId, data.url());
        if (mapItem == null) return false;
        player.getInventory().addItem(mapItem);

        return true;
    }

    private boolean deleteMap (Player player, int mapId) {
        if (!mapsClass.checkIfPlayerOwnsMap(player, mapId)) {
            player.sendMessage(MiniMessage.deserialize("<red>Failed to check map ownership! Maybe you don't own this map or something went wrong (maybe map doesn't exist or database error)."));
            return false;
        }

        mapsClass.deleteMap(mapId);
        return true;
    }

    /**
     * Groups maps into grids. Maps belong to the same grid when they were created
     * from the same url with the same size and crop settings (i.e. identical params key).
     * Single 1x1 maps become their own group.
     */
    private java.util.List<java.util.List<MapEntry>> groupIntoGrids(java.util.List<MapEntry> entries) {
        LinkedHashMap<String, java.util.List<MapEntry>> groups = new LinkedHashMap<>();

        for (MapEntry entry : entries) {
            java.util.List<String> params = Maps.parseParams(entry.params());
            int[] size = Maps.parseGridSize(params);
            String key = entry.url() + "|" + size[0] + "x" + size[1] + "|" + Maps.isCrop(params);

            groups.computeIfAbsent(key, k -> new java.util.ArrayList<>()).add(entry);
        }

        for (java.util.List<MapEntry> group : groups.values()) {
            group.sort(Comparator.comparingInt(e -> Maps.parseTileIndex(Maps.parseParams(e.params()))));
        }

        return new java.util.ArrayList<>(groups.values());
    }

    private static String actionButtons(MapEntry entry) {
        return String.format(
                "<click:run_command:'/map info %d'><aqua>Info</aqua></click> <dark_gray>•</dark_gray> <click:run_command:'/map list get_%d'><green>Give</green></click> <dark_gray>•</dark_gray> <click:run_command:'/map list rmv_%d'><red>Delete</red></click>",
                entry.mapId(),
                entry.mapId(),
                entry.mapId()
        );
    }

    private String buildGroupedList(java.util.List<java.util.List<MapEntry>> pageGroups) {
        return buildGroupedList(pageGroups, false);
    }

    private String buildGroupedList(java.util.List<java.util.List<MapEntry>> pageGroups, boolean expanded) {
        StringBuilder sb = new StringBuilder();

        for (int i = 0; i < pageGroups.size(); i++) {
            java.util.List<MapEntry> group = pageGroups.get(i);

            if (i > 0) {
                sb.append("\n");
            }

            if (group.size() == 1) {
                MapEntry entry = group.get(0);
                sb.append(String.format(
                        "<dark_gray>[<aqua>#%d</aqua>]</dark_gray> <gray>1x1</gray> %s",
                        entry.mapId(),
                        actionButtons(entry)
                ));
                continue;
            }

            MapEntry first = group.get(0);
            java.util.List<String> params = Maps.parseParams(first.params());
            int[] size = Maps.parseGridSize(params);

            sb.append(String.format(
                    "<yellow><hover:show_text:'<gray>From <white>%s</white></gray>'>Grid %dx%d</hover></yellow> <dark_gray>(%d maps)</dark_gray>",
                    first.url(),
                    size[0],
                    size[1],
                    group.size()
            ));

            int shown = expanded ? group.size() : Math.min(group.size(), MAX_TILES_SHOWN);
            for (int t = 0; t < shown; t++) {
                MapEntry entry = group.get(t);
                String branch = t == shown - 1 && group.size() <= MAX_TILES_SHOWN ? "└" : "├";

                sb.append(String.format(
                        "\n  <dark_gray>%s</dark_gray> <dark_gray>[<aqua>#%d</aqua>]</dark_gray> <gray>tile %d/%d</gray> %s",
                        branch,
                        entry.mapId(),
                        Maps.parseTileIndex(Maps.parseParams(entry.params())) + 1,
                        group.size(),
                        actionButtons(entry)
                ));
            }

            if (!expanded && group.size() > shown) {
                sb.append(String.format(
                        "\n  <dark_gray>└</dark_gray> <dark_gray><hover:show_text:'%s'>…and %d more</hover></dark_gray> <dark_gray>•</dark_gray> <click:run_command:'/map list_all %d'><gray>show all</gray></click>",
                        group.stream()
                                .skip(shown)
                                .map(e -> "<aqua>#" + e.mapId() + "</aqua> <gray>tile " + Maps.parseTileIndex(Maps.parseParams(e.params())) + "</gray>")
                                .collect(Collectors.joining("\n")),
                        group.size() - shown,
                        first.mapId()
                ));
            }
        }

        return sb.toString();
    }

    @Override
    public void handler(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(MiniMessage.deserialize("<red>Only players can execute this command!"));
            return;
        }
        String act = "";
        int mapId = -1;
        if (args.length >= 2 && args[1].matches("(get|rmv|grid)_\\d+")) {
            act = args[1].toLowerCase();
            if (act.split("_").length > 1) {
                mapId = Integer.parseInt(act.split("_")[1]);
                act = act.split("_")[0];
            }
        }

        if (args.length < 2 || !java.util.List.of("get", "rmv", "grid").contains(act)) {
            int currentPage = 1;
            if (args.length >= 2) {
                try {
                    currentPage = Integer.parseInt(args[1]);
                } catch (NumberFormatException e) {
                    player.sendMessage(MiniMessage.deserialize("<red>Invalid page number!"));
                    return;
                }
            }

            java.util.List<MapEntry> allMaps = mapsClass.getAllMapsForPlayer(player);
            if (allMaps.isEmpty()) {
                player.sendMessage(MiniMessage.deserialize("<yellow>You have no maps."));
                return;
            }

            java.util.List<java.util.List<MapEntry>> groups = groupIntoGrids(allMaps);

            int pages = (groups.size() + GRIDS_PER_PAGE - 1) / GRIDS_PER_PAGE;
            if (currentPage > pages || currentPage < 1) {
                player.sendMessage(MiniMessage.deserialize("<red>Invalid page number!"));
                return;
            }

            String listText = buildGroupedList(groups.subList((currentPage - 1) * GRIDS_PER_PAGE, Math.min(currentPage * GRIDS_PER_PAGE, groups.size())));

            String navigation = "";
            if (pages > 1) {
                String previous = currentPage > 1
                        ? String.format("<click:run_command:'/map list %d'><aqua><< Previous</aqua></click>", currentPage - 1)
                        : "<dark_gray><< Previous</dark_gray>";
                String next = currentPage < pages
                        ? String.format("<click:run_command:'/map list %d'><aqua>Next >></aqua></click>", currentPage + 1)
                        : "<dark_gray>Next >></dark_gray>";
                navigation = String.format("\n%s <dark_gray>|</dark_gray> <gold>Page %d/%d</gold> <dark_gray>|</dark_gray> %s", previous, currentPage, pages, next);
            }

            player.sendMessage(MiniMessage.deserialize("<gold>Your maps:</gold>\n" + listText + navigation));
        } else {
            if (Objects.equals(act, "grid")) {
                final int targetMapId = mapId;
                java.util.List<java.util.List<MapEntry>> groups = groupIntoGrids(mapsClass.getAllMapsForPlayer(player));
                java.util.List<MapEntry> target = groups.stream()
                        .filter(g -> g.stream().anyMatch(e -> e.mapId() == targetMapId))
                        .findFirst()
                        .orElse(null);

                if (target == null || target.size() <= 1) {
                    player.sendMessage(MiniMessage.deserialize("<red>Grid not found!"));
                    return;
                }

                player.sendMessage(MiniMessage.deserialize(
                        "<gold>Grid details:</gold>\n" + buildGroupedList(java.util.List.of(target), true)
                ));
                return;
            }

            if (Objects.equals(act, "get")) {
                boolean status = giveMap(player, mapId);

                if (status) {
                    player.sendMessage(MiniMessage.deserialize("<green>Successfully gave you the map!"));
                } else {
                    player.sendMessage(MiniMessage.deserialize("<red>Failed to give you the map!"));
                }
            } else if (Objects.equals(act, "rmv")) {
                UUID uuid = player.getUniqueId();
                Integer pendingMapId = pendingDeletes.get(uuid);
                Long pendingTimestamp = pendingDeleteTimestamps.get(uuid);

                boolean confirmed = pendingMapId != null && pendingMapId == mapId
                        && pendingTimestamp != null
                        && System.currentTimeMillis() - pendingTimestamp <= CONFIRM_WINDOW_MS;

                if (!confirmed) {
                    pendingDeletes.put(uuid, mapId);
                    pendingDeleteTimestamps.put(uuid, System.currentTimeMillis());
                    player.sendMessage(MiniMessage.deserialize(String.format(
                            "<yellow>Click <red><click:run_command:'/map list rmv_%d'>Delete</click></red> again to confirm removing map #%d.",
                            mapId, mapId
                    )));
                    return;
                }

                pendingDeletes.remove(uuid);
                pendingDeleteTimestamps.remove(uuid);

                boolean status = deleteMap(player, mapId);

                if (status) {
                    player.sendMessage(MiniMessage.deserialize("<green>Successfully deleted the map!"));
                } else {
                    player.sendMessage(MiniMessage.deserialize("<red>Failed to delete the map!"));
                }
            }
        }
    }
}
