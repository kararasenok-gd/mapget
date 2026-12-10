package space.kararasenok.mapget.utils;

import net.kyori.adventure.text.Component;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.Configuration;
import org.bukkit.configuration.file.YamlConfiguration;
import space.kararasenok.mapget.Mapget;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * Every player-facing message of the plugin lives in messages.yml and is read through this class.
 * <p>
 * The file is split into the shared global section and the commands section, where messages are
 * grouped by subcommand as commands.&lt;command name&gt;.&lt;string name&gt;.
 * Messages use MiniMessage formatting and named placeholders written as %name%, which are replaced
 * with the values passed as "name", value pairs. Keys missing from the file fall back to the
 * defaults bundled inside the jar, so deleting a line is always safe.
 */
public final class Messages {
    private static final String FILE_NAME = "messages.yml";
    private static final String BACKUP_FOLDER = "backup";

    private final Mapget plugin;
    private volatile YamlConfiguration messages;

    public Messages(Mapget plugin) {
        this.plugin = plugin;
        reload();
    }

    /**
     * Writes out messages.yml if it is not there yet, copies new keys from the bundled file into it
     * (the old file is backed up first) and (re)loads it from disk.
     */
    public void reload() {
        File file = new File(plugin.getDataFolder(), FILE_NAME);
        if (!file.exists()) {
            plugin.saveResource(FILE_NAME, false);
        } else {
            validateAndFix(file);
        }

        YamlConfiguration loaded = YamlConfiguration.loadConfiguration(file);

        try (InputStream defaults = plugin.getResource(FILE_NAME)) {
            if (defaults != null) {
                loaded.setDefaults(YamlConfiguration.loadConfiguration(
                        new InputStreamReader(defaults, StandardCharsets.UTF_8)));
            }
        } catch (Exception e) {
            plugin.logger.warn("Could not read the bundled {}, only the file in the plugin folder is used: {}",
                    FILE_NAME, e.getMessage());
        }

        this.messages = loaded;
    }

    /**
     * Same mechanism as {@code Updates.validateAndFixConfig}: when the bundled messages.yml knows keys
     * the file in the plugin folder does not, the file is backed up, rewritten from the bundle and the
     * user's values are copied over. Comments are preserved thanks to parseComments.
     */
    private void validateAndFix(File file) {
        YamlConfiguration current;
        YamlConfiguration bundled;

        try (InputStream stream = plugin.getResource(FILE_NAME)) {
            if (stream == null) {
                return;
            }
            bundled = YamlConfiguration.loadConfiguration(
                    new InputStreamReader(stream, StandardCharsets.UTF_8));
        } catch (Exception e) {
            plugin.logger.warn("Could not read the bundled {}: {}", FILE_NAME, e.getMessage());
            return;
        }

        current = YamlConfiguration.loadConfiguration(file);
        current.options().parseComments(true);

        boolean needUpdate = false;
        for (String key : bundled.getKeys(true)) {
            if (current.get(key) == null) {
                needUpdate = true;
                break;
            }
        }

        if (!needUpdate) {
            return;
        }

        File backupFolder = new File(plugin.getDataFolder(), BACKUP_FOLDER);
        if (!backupFolder.exists() && !backupFolder.mkdirs()) {
            plugin.logger.warn("Failed to create folder for {} backups!", FILE_NAME);
            backupFolder = plugin.getDataFolder();
        }

        String timestamp = new SimpleDateFormat("dd-MM-yyyy-HH-mm-ss").format(new Date());
        File backup = new File(backupFolder, timestamp + "-messages.yml");

        try {
            current.save(backup);
        } catch (IOException e) {
            plugin.logger.warn("Could not back up {} to {}. Update it manually", FILE_NAME, backup.getAbsolutePath());
            return;
        }

        plugin.saveResource(FILE_NAME, true);
        YamlConfiguration updated = YamlConfiguration.loadConfiguration(file);
        updated.options().parseComments(true);

        for (String key : current.getKeys(true)) {
            if (current.get(key) instanceof Configuration) {
                continue;
            }
            updated.set(key, current.get(key));
        }

        try {
            updated.save(file);
        } catch (IOException e) {
            plugin.logger.warn("Could not save updated {} to {}. Update it manually", FILE_NAME, file.getAbsolutePath());
            return;
        }

        plugin.logger.info("{} has been updated. The old file is saved at {}", FILE_NAME, backup.getAbsolutePath());
    }

    /**
     * Returns the raw message for a key with its placeholders replaced.
     *
     * @param key          the message key, e.g. "commands.get.created"
     * @param replacements pairs of placeholder name and value, e.g. "count", 4
     */
    public String raw(String key, Object... replacements) {
        String message = messages == null ? null : messages.getString(key);

        // Blank values (missing, deleted or set to "") fall back to the bundled default.
        if (message == null || message.isBlank()) {
            Configuration defaults = messages == null ? null : messages.getDefaults();
            if (defaults != null) {
                message = defaults.getString(key);
            }
        }

        if (message == null || message.isBlank()) {
            plugin.logger.warn("Missing message for key '{}'! Check {}", key, FILE_NAME);
            return "<red>Missing message: " + key;
        }

        for (int i = 0; i + 1 < replacements.length; i += 2) {
            message = message.replace("%" + replacements[i] + "%", String.valueOf(replacements[i + 1]));
        }

        return message;
    }

    /** Same as {@link #raw}, but deserialized into a Component. */
    public Component of(String key, Object... replacements) {
        return MiniMessage.deserialize(raw(key, replacements));
    }

    /** Formats a message and sends it to the given recipient. */
    public void send(CommandSender sender, String key, Object... replacements) {
        sender.sendMessage(of(key, replacements));
    }
}
