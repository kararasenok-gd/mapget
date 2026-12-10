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
import space.kararasenok.mapget.utils.Messages;

import java.sql.Connection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

public class List implements Argument {
    public static final String NAME = "list";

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
    public String description(boolean showLong) {
        return plugin.messages().raw(showLong ? "commands.list.long-desc" : "commands.list.desc");
    }


    private boolean giveMap(Player player, int mapId) {
        if (!mapsClass.checkIfPlayerOwnsMap(player, mapId)) {
            plugin.messages().send(player, "global.map-ownership-check-failed");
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
            plugin.messages().send(player, "global.map-ownership-check-failed");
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

    private String actionButtons(MapEntry entry) {
        return plugin.messages().raw("commands.list.actions", "id", entry.mapId());
    }

    private String buildGroupedList(java.util.List<java.util.List<MapEntry>> pageGroups) {
        return buildGroupedList(pageGroups, false);
    }

    private String buildGroupedList(java.util.List<java.util.List<MapEntry>> pageGroups, boolean expanded) {
        Messages messages = plugin.messages();
        StringBuilder sb = new StringBuilder();

        for (int i = 0; i < pageGroups.size(); i++) {
            java.util.List<MapEntry> group = pageGroups.get(i);

            if (i > 0) {
                sb.append("\n");
            }

            if (group.size() == 1) {
                MapEntry entry = group.get(0);
                int[] size = Maps.parseGridSize(Maps.parseParams(entry.params()));

                sb.append(messages.raw("commands.list.entry",
                        "id", entry.mapId(),
                        "size", size[0] + "x" + size[1],
                        "actions", actionButtons(entry)));
                continue;
            }

            MapEntry first = group.get(0);
            java.util.List<String> params = Maps.parseParams(first.params());
            int[] size = Maps.parseGridSize(params);

            sb.append(messages.raw("commands.list.grid-header",
                    "url", first.url(),
                    "width", size[0],
                    "height", size[1],
                    "count", group.size()));

            int shown = expanded ? group.size() : Math.min(group.size(), MAX_TILES_SHOWN);
            for (int t = 0; t < shown; t++) {
                MapEntry entry = group.get(t);
                String branch = t == shown - 1 && group.size() <= MAX_TILES_SHOWN ? "└" : "├";

                sb.append(messages.raw("commands.list.grid-tile",
                        "branch", branch,
                        "id", entry.mapId(),
                        "tile", Maps.parseTileIndex(Maps.parseParams(entry.params())) + 1,
                        "total", group.size(),
                        "actions", actionButtons(entry)));
            }

            if (!expanded && group.size() > shown) {
                sb.append(messages.raw("commands.list.grid-more",
                        "tiles", group.stream()
                                .skip(shown)
                                .map(e -> messages.raw("commands.list.grid-tile-hover",
                                        "id", e.mapId(),
                                        "tile", Maps.parseTileIndex(Maps.parseParams(e.params()))))
                                .collect(Collectors.joining("\n")),
                        "count", group.size() - shown,
                        "id", first.mapId()));
            }
        }

        return sb.toString();
    }

    @Override
    public void handler(CommandSender sender, String[] args) {
        Messages messages = plugin.messages();

        if (!(sender instanceof Player player)) {
            messages.send(sender, "global.player-only");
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
                    messages.send(player, "commands.list.invalid-page");
                    return;
                }
            }

            java.util.List<MapEntry> allMaps = mapsClass.getAllMapsForPlayer(player);
            if (allMaps.isEmpty()) {
                messages.send(player, "commands.list.empty");
                return;
            }

            java.util.List<java.util.List<MapEntry>> groups = groupIntoGrids(allMaps);

            int pages = (groups.size() + GRIDS_PER_PAGE - 1) / GRIDS_PER_PAGE;
            if (currentPage > pages || currentPage < 1) {
                messages.send(player, "commands.list.invalid-page");
                return;
            }

            String listText = buildGroupedList(groups.subList((currentPage - 1) * GRIDS_PER_PAGE, Math.min(currentPage * GRIDS_PER_PAGE, groups.size())));

            String navigation = "";
            if (pages > 1) {
                String previous = currentPage > 1
                        ? messages.raw("commands.list.previous", "page", currentPage - 1)
                        : messages.raw("commands.list.previous-disabled");
                String next = currentPage < pages
                        ? messages.raw("commands.list.next", "page", currentPage + 1)
                        : messages.raw("commands.list.next-disabled");
                navigation = messages.raw("commands.list.navigation",
                        "previous", previous,
                        "page", currentPage,
                        "pages", pages,
                        "next", next);
            }

            messages.send(player, "commands.list.page", "entries", listText, "navigation", navigation);
        } else {
            if (Objects.equals(act, "grid")) {
                final int targetMapId = mapId;
                java.util.List<java.util.List<MapEntry>> groups = groupIntoGrids(mapsClass.getAllMapsForPlayer(player));
                java.util.List<MapEntry> target = groups.stream()
                        .filter(g -> g.stream().anyMatch(e -> e.mapId() == targetMapId))
                        .findFirst()
                        .orElse(null);

                if (target == null || target.size() <= 1) {
                    messages.send(player, "commands.list.grid-not-found");
                    return;
                }

                messages.send(player, "commands.list.grid-details", "grid", buildGroupedList(java.util.List.of(target), true));
                return;
            }

            if (Objects.equals(act, "get")) {
                boolean status = giveMap(player, mapId);

                if (status) {
                    messages.send(player, "commands.list.give-success");
                } else {
                    messages.send(player, "commands.list.give-failed");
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
                    messages.send(player, "commands.list.remove-confirm", "id", mapId);
                    return;
                }

                pendingDeletes.remove(uuid);
                pendingDeleteTimestamps.remove(uuid);

                boolean status = deleteMap(player, mapId);

                if (status) {
                    messages.send(player, "commands.list.remove-success");
                } else {
                    messages.send(player, "commands.list.remove-failed");
                }
            }
        }
    }
}
