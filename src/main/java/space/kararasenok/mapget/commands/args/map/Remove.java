package space.kararasenok.mapget.commands.args.map;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import space.kararasenok.mapget.Mapget;
import space.kararasenok.mapget.technical.Argument;
import space.kararasenok.mapget.utils.Maps;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class Remove implements Argument {
    public static final String NAME = "remove";

    private static final long CONFIRM_WINDOW_MS = 3000;

    private final Mapget plugin;
    private final Maps mapsClass;
    private final ConcurrentHashMap<UUID, String> pendingDeletes = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<UUID, Long> pendingDeleteTimestamps = new ConcurrentHashMap<>();

    public Remove(Mapget plugin, Connection conn) {
        this.plugin = plugin;
        this.mapsClass = new Maps(plugin, conn, plugin.logger, plugin.getDataFolder());
    }

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public String description(boolean showLong) {
        return plugin.messages().raw(showLong ? "commands.remove.long-desc" : "commands.remove.desc");
    }

    @Override
    public void handler(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            plugin.messages().send(sender, "global.player-only");
            return;
        }

        if (args.length != 2) {
            plugin.messages().send(player, "commands.remove.no-args");
            return;
        }

        ArrayList<Integer> mapIds = new ArrayList<>();

        for (String part : args[1].split(",")) {
            part = part.trim();

            if (part.matches("\\d+")) {
                mapIds.add(Integer.parseInt(part));
            } else if (part.matches("\\d+-\\d+")) {
                String[] range = part.split("-");
                int from = Integer.parseInt(range[0]);
                int to = Integer.parseInt(range[1]);

                if (from > to) {
                    plugin.messages().send(player, "commands.remove.invalid-range");
                    return;
                }

                for (int i = from; i <= to; i++) {
                    mapIds.add(i);
                }
            } else {
                plugin.messages().send(player, "commands.remove.invalid-id");
                return;
            }
        }

        ArrayList<Integer> ownedMapIds = new ArrayList<>(new LinkedHashSet<>(mapIds));
        ownedMapIds.removeIf(mapId -> !mapsClass.checkIfPlayerOwnsMap(player, mapId));
        if (ownedMapIds.isEmpty()) {
            plugin.messages().send(player, "commands.remove.none-owned");
            return;
        }

        UUID uuid = player.getUniqueId();
        String removeArgs = args[1];
        String pendingArguments = pendingDeletes.get(uuid);
        Long pendingTimestamp = pendingDeleteTimestamps.get(uuid);
        boolean confirmed = removeArgs.equals(pendingArguments)
                && pendingTimestamp != null
                && System.currentTimeMillis() - pendingTimestamp <= CONFIRM_WINDOW_MS;

        if (!confirmed) {
            pendingDeletes.put(uuid, removeArgs);
            pendingDeleteTimestamps.put(uuid, System.currentTimeMillis());
            plugin.messages().send(player, "commands.remove.confirm",
                    "args", removeArgs,
                    "count", ownedMapIds.size());
            return;
        }

        pendingDeletes.remove(uuid);
        pendingDeleteTimestamps.remove(uuid);

        int succ = 0;
        int failed = 0;

        for (int mapId : ownedMapIds) {
            if (!mapsClass.checkIfPlayerOwnsMap(player, mapId)) {
                failed++;
                continue;
            }
            mapsClass.deleteMap(mapId);
            succ++;
        }

        plugin.messages().send(player, "commands.remove.result",
                "removed", succ,
                "failed", failed);
    }
}
