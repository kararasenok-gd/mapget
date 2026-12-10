package space.kararasenok.mapget.commands.args.map;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import space.kararasenok.mapget.Mapget;
import space.kararasenok.mapget.technical.Argument;
import space.kararasenok.mapget.utils.MiniMessage;
import space.kararasenok.mapget.utils.Updates;

public class Update implements Argument {
    public static final String NAME = "update";
    public static final String DESC = "Check for plugin updates";
    public static final String LONGDESC = "Check whether a newer version of the plugin is available.\nIf an update exists, direct download links to GitHub and Modrinth are shown.\n\n<gold><b>Permissions:</b></gold>\nmapget.update - Allows checking for updates. Granted to ops only by default";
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
        return showLong ? LONGDESC : DESC;
    }

    @Override
    public void handler(CommandSender sender, String[] args) {
        if (!sender.hasPermission(PERMS)) {
            sender.sendMessage(MiniMessage.deserialize("<red>You do not have permission to use this command!"));
            return;
        }

        boolean isConsole = !(sender instanceof Player);

        sender.sendMessage(MiniMessage.deserialize("<yellow>Checking for updates...</yellow>"));

        Updates.checkUpdates(plugin, plugin.getConfig().getBoolean("updates.beta", false)).thenAccept(out -> {
           if (out.hasUpdates()) {
               String updateUrlGH = "https://github.com/kararasenok-gd/mapget/releases/tag/v" + out.tag();
               String updateUrlMR = "https://modrinth.com/plugin/mapget/version/" + out.tag();
               sender.sendMessage(MiniMessage.deserialize(
                       String.format(
                               "<green>Updates available!</green>\n" +
                               "You can download it here: <aqua>" + (!isConsole ? "<click:open_url:'%s'>[<white>Git</white><gray>Hub</gray>]</click></aqua> | <aqua><click:open_url:'%s'>[<green>Mod</green><white>rinth</white>]</click>" : "GitHub: %s | Modrinth: %s") + "</aqua>",
                               updateUrlGH, updateUrlMR
                       )
               ));
           } else {
               sender.sendMessage(MiniMessage.deserialize("<blue>You already use latest version!</blue>"));
           }
        });
    }
}
