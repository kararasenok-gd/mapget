package space.kararasenok.mapget.commands.handlers;

import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import org.bukkit.command.CommandSender;
import space.kararasenok.mapget.Mapget;
import space.kararasenok.mapget.technical.Argument;
import space.kararasenok.mapget.commands.args.map.Get;
import space.kararasenok.mapget.commands.args.map.Help;
import space.kararasenok.mapget.commands.args.map.Reload;
import space.kararasenok.mapget.commands.args.map.Remove;
import space.kararasenok.mapget.commands.args.map.Update;
import space.kararasenok.mapget.utils.MiniMessage;

import java.sql.Connection;
import java.util.*;

public class MapHandler implements BasicCommand {
    private final Mapget plugin;
    private final Connection conn;

    private final Map<String, Argument> argumentMap = new HashMap<>();
    private final List<String> cachedSuggestions;
    private final String usageMessage;

    public final String commandName = "map";

    public MapHandler(Mapget plugin, Connection conn) {
        this.plugin = plugin;
        this.conn = conn;

        List.of(
                new Help(plugin, this),
                new Reload(plugin),
                new Get(plugin, conn),
                new Update(plugin),
                new Remove(plugin, conn),
                new space.kararasenok.mapget.commands.args.map.List(plugin, conn),
                new space.kararasenok.mapget.commands.args.map.Info(plugin, conn)
        ).forEach(arg -> argumentMap.put(arg.name().toLowerCase(), arg));

        this.cachedSuggestions = argumentMap.values().stream()
                .map(Argument::name)
                .sorted()
                .toList();

        String combinedArgs = String.join(" | ", cachedSuggestions);
        this.usageMessage = "<yellow>Usage: /map <" + combinedArgs + ">";
    }

    @Override
    public void execute(CommandSourceStack stack, String[] args) {
        CommandSender sender = stack.getSender();

        if (args.length == 0) {
            sender.sendMessage(MiniMessage.deserialize(usageMessage));
            return;
        }

        String subCommand = args[0].toLowerCase();
        Argument handler = argumentMap.get(subCommand);

        if (handler != null) {
            handler.handler(sender, args);
        } else {
            sender.sendMessage(usageMessage);
        }
    }

    @Override
    public Collection<String> suggest(CommandSourceStack stack, String[] args) {
        if (args.length <= 1) {
            String input = args.length == 1 ? args[0].toLowerCase() : "";
            return cachedSuggestions.stream()
                    .filter(s -> s.startsWith(input))
                    .toList();
        }
        return Collections.emptyList();
    }

    public String getCommandName() {
        return commandName;
    }
    public Map<String, Argument> getArgumentMap() { return argumentMap; }
}
