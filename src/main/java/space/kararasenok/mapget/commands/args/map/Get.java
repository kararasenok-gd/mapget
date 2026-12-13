package space.kararasenok.mapget.commands.args.map;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import space.kararasenok.mapget.Mapget;
import space.kararasenok.mapget.technical.Argument;
import space.kararasenok.mapget.utils.Maps;
import space.kararasenok.mapget.utils.MapRequestLimiter;

import java.sql.Connection;

public class Get implements Argument {
    public static final String NAME = "get";
    public static final String PERMS = "mapget.get";

    private final Mapget plugin;
    private final Connection conn;
    private final MapRequestLimiter requestLimiter = new MapRequestLimiter();

    public Get(Mapget plugin, Connection conn) {
        this.plugin = plugin;
        this.conn = conn;
    }

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public String description(boolean showLong) {
        return plugin.messages().raw(showLong ? "commands.get.long-desc" : "commands.get.desc");
    }

    @Override
    public void handler(CommandSender sender, String[] args) {
        if (!(sender instanceof Player)) {
            plugin.messages().send(sender, "global.player-only");
            return;
        }

        if (!sender.hasPermission(PERMS)) {
            plugin.messages().send(sender, "global.no-permission");
            return;
        }

        if (args.length < 2) {
            plugin.messages().send(sender, "commands.get.no-args");
            return;
        }

        String link = null;
        boolean crop = plugin.getConfig().getBoolean("map.cropDefault", false);
        boolean temp = false;
        int sizeX = 1;
        int sizeY = 1;
        boolean allowTemp = plugin.getConfig().getBoolean("map.allowTemporaryMaps", false) || sender.hasPermission("mapget.temp");
        int index = 0;

        for (int i = 1; i < args.length; i++) {
            String arg = args[i];

            if (arg.contains(":") && !arg.startsWith("https://") && !arg.startsWith("http://")) {
                int separator = arg.indexOf(':');
                String key = arg.substring(0, separator).toLowerCase();
                String value = arg.substring(separator + 1);

                switch (key) {
                    case "url", "link", "href", "u" -> link = value;
                    case "crop", "trim", "cut", "c" -> crop = value.equalsIgnoreCase("true");
                    case "temp", "temporary", "t" ->  temp = value.equalsIgnoreCase("true") &&  allowTemp;
                    case "size", "dimensions" -> {
                        String[] dimensions = value.toLowerCase().split("x", -1);
                        if (dimensions.length != 2) {
                            plugin.messages().send(sender, "commands.get.size-format");
                            return;
                        }
                        try {
                            sizeX = Integer.parseInt(dimensions[0]);
                            sizeY = Integer.parseInt(dimensions[1]);
                        } catch (NumberFormatException e) {
                            plugin.messages().send(sender, "commands.get.size-numbers");
                            return;
                        }
                    }
                    case "sizex", "width", "x" -> sizeX = parseSize(sender, value);
                    case "sizey", "height", "y" -> sizeY = parseSize(sender, value);
                }
            } else {
                index++;

                switch (index) {
                    case 1: link = arg;
                    case 2: crop = arg.equalsIgnoreCase("true");
                    case 3: temp = arg.equalsIgnoreCase("true") && allowTemp;
                }
            }
        }

        if (link == null) {
            plugin.messages().send(sender, "commands.get.no-url");
            return;
        }

        int maxGridSize = plugin.getConfig().getInt("map.maxGridSize", 5);
        if ((sizeX < 1 || sizeY < 1 || sizeX > maxGridSize || sizeY > maxGridSize) && !sender.hasPermission("mapget.bypass.size")) {
            plugin.messages().send(sender, "commands.get.size-limit", "max", maxGridSize);
            return;
        }

        if (!sender.hasPermission("mapget.bypass.ratelimit")) {
            int cooldownSeconds = Math.max(0, plugin.getConfig().getInt("map.requestCooldownSeconds", 10));
            long remainingSeconds = requestLimiter.tryAcquire(((Player) sender).getUniqueId(), cooldownSeconds);
            if (remainingSeconds > 0) {
                plugin.messages().send(sender, "commands.get.cooldown", "seconds", remainingSeconds);
                return;
            }
        }

        plugin.messages().send(sender, "commands.get.creating");

        plugin.logger.info("Creating map...");
        plugin.logger.info("Data:");
        plugin.logger.info("    Player: {}", sender.getName());
        plugin.logger.info("    URL: {}", link);
        plugin.logger.info("    Must be cropped?: {}", crop);
        plugin.logger.info("    Temporary map?: {}", temp);

        new Maps(plugin, this.conn, plugin.logger, plugin.getDataFolder()).createMap(link, crop, temp, sizeX, sizeY, (Player) sender);
    }

    private int parseSize(CommandSender sender, String value) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            plugin.messages().send(sender, "commands.get.size-numbers");
            return -1;
        }
    }
}
