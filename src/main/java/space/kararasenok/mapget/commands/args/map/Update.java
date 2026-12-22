package space.kararasenok.mapget.commands.args.map;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import space.kararasenok.mapget.Mapget;
import space.kararasenok.mapget.technical.Argument;
import space.kararasenok.mapget.utils.Updates;

public class Update implements Argument {
    public static final String NAME = "update";
    public static final String PERMS = "mapget.update";

    private final Mapget plugin;
    public Update(Mapget plugin) {
        this.plugin = plugin;
    }

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public String description(boolean showLong) {
        return plugin.messages().raw(showLong ? "commands.update.long-desc" : "commands.update.desc");
    }

    @Override
    public void handler(CommandSender sender, String[] args) {
        if (args.length >= 2 && args[1].equalsIgnoreCase("msg")) {
            if (!(sender instanceof Player player)) {
                plugin.messages().send(sender, "global.player-only");
                return;
            }

            boolean enabled = plugin.toggleJoinUpdateNotifications(player);
            plugin.messages().send(sender,
                    enabled ? "commands.update.msg-enabled" : "commands.update.msg-disabled");
            return;
        }

        if (!sender.hasPermission(PERMS)) {
            plugin.messages().send(sender, "global.no-permission");
            return;
        }

        boolean isConsole = !(sender instanceof Player);

        plugin.messages().send(sender, "commands.update.checking");

        Updates.checkUpdates(plugin, plugin.getConfig().getBoolean("updates.beta", false)).thenAccept(out -> {
           if (out.hasUpdates()) {
               String updateUrlGH = "https://github.com/kararasenok-gd/mapget/releases/tag/v" + out.tag();
               String updateUrlMR = "https://modrinth.com/plugin/mapget/version/" + out.tag();
               plugin.messages().send(sender,
                       isConsole ? "commands.update.available-console" : "commands.update.available",
                       "github", updateUrlGH,
                       "modrinth", updateUrlMR);
           } else {
               plugin.messages().send(sender, "commands.update.none");
           }
        });
    }
}
