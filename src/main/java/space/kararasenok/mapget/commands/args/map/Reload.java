package space.kararasenok.mapget.commands.args.map;

import org.bukkit.command.CommandSender;
import space.kararasenok.mapget.Mapget;
import space.kararasenok.mapget.technical.Argument;

public class Reload implements Argument {
    public static final String NAME = "reload";
    public static final String PERMS = "mapget.reload";

    private final Mapget plugin;
    public Reload(Mapget plugin) {
        this.plugin = plugin;
    }

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public String description(boolean showLong) {
        return plugin.messages().raw(showLong ? "commands.reload.long-desc" : "commands.reload.desc");
    }

    @Override
    public void handler(CommandSender sender, String[] args) {
        if (!sender.hasPermission(PERMS)) {
            plugin.messages().send(sender, "global.no-permission");
            return;
        }

        plugin.messages().send(sender, "commands.reload.start");
        plugin.reloadConfig();
        plugin.messages().reload();
        plugin.messages().send(sender, "commands.reload.success");
    }
}
