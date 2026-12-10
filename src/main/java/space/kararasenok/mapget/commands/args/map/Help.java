package space.kararasenok.mapget.commands.args.map;

import org.bukkit.command.CommandSender;
import space.kararasenok.mapget.Mapget;
import space.kararasenok.mapget.technical.Argument;
import space.kararasenok.mapget.commands.handlers.MapHandler;
import space.kararasenok.mapget.utils.MiniMessage;

import java.util.Map;

public class Help implements Argument {
    public static final String NAME = "help";

    private final Mapget plugin;
    private final MapHandler mapHandler;
    public Help(Mapget plugin, MapHandler mapHandler) {
        this.plugin = plugin;
        this.mapHandler = mapHandler;
    }

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public String description(boolean showLong) {
        return plugin.messages().raw(showLong ? "commands.help.long-desc" : "commands.help.desc");
    }

    @Override
    public void handler(CommandSender sender, String[] args) {
        Map<String, Argument> argmap = mapHandler.getArgumentMap();
        StringBuilder sb = new StringBuilder();

        if (args.length == 1) {
            sb.append(plugin.messages().raw("commands.help.header"));
            sb.append(plugin.messages().raw("commands.help.hint"));

            for (Map.Entry<String, Argument> entry : argmap.entrySet()) {
                String name = entry.getKey().toLowerCase();
                Argument arg = entry.getValue();

                sb.append(plugin.messages().raw("commands.help.entry",
                        "command", name,
                        "description", arg.description(false)));
            }
        } else {
            String name = args[1];
            Argument cmdArg = argmap.get(name);

            if (cmdArg == null) {
                plugin.messages().send(sender, "commands.help.unknown", "command", name);
                return;
            }

            sb.append(plugin.messages().raw("commands.help.entry-header", "command", name));
            sb.append(cmdArg.description(true));

            if (!sb.toString().endsWith("\n")) { sb.append("\n"); }
        }

        sender.sendMessage(MiniMessage.deserialize(sb.toString()));
    }
}
