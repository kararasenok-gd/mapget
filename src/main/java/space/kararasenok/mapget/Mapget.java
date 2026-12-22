package space.kararasenok.mapget;

import org.bstats.bukkit.Metrics;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import net.kyori.adventure.text.logger.slf4j.ComponentLogger;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.persistence.PersistentDataType;
import space.kararasenok.mapget.commands.handlers.MapHandler;
import space.kararasenok.mapget.technical.DatabaseColumn;
import space.kararasenok.mapget.utils.Database;
import space.kararasenok.mapget.utils.Maps;
import space.kararasenok.mapget.utils.Messages;
import space.kararasenok.mapget.utils.MiniMessage;
import space.kararasenok.mapget.utils.Updates;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import javax.imageio.ImageIO;
import javax.imageio.spi.IIORegistry;

public final class Mapget extends JavaPlugin implements Listener {
    private Connection conn;
    private Messages messages;
    private Metrics metrics;
    public final ComponentLogger logger = getComponentLogger();

    public Messages messages() {
        return messages;
    }

    public boolean joinUpdateNotificationsEnabled(Player player) {
        NamespacedKey key = new NamespacedKey(this, "mg_join_update_notifications");
        return player.getPersistentDataContainer().getOrDefault(key, PersistentDataType.BYTE, (byte) 1) != 0;
    }

    public boolean toggleJoinUpdateNotifications(Player player) {
        boolean enabled = !joinUpdateNotificationsEnabled(player);
        NamespacedKey key = new NamespacedKey(this, "mg_join_update_notifications");
        player.getPersistentDataContainer().set(key, PersistentDataType.BYTE, (byte) (enabled ? 1 : 0));
        return enabled;
    }

    @Override
    public void onLoad() {
        try {
            IIORegistry registry = IIORegistry.getDefaultInstance();
            registry.registerServiceProvider(
                    new com.twelvemonkeys.imageio.plugins.webp.WebPImageReaderSpi());
            ImageIO.setUseCache(false);
        } catch (Throwable t) {
            getLogger().warning("WebP support unavailable: " + t.getMessage());
        }
    }

    @Override
    public void onEnable() {
        // logger.info("Loading plugin...");
        long startTime = Instant.now().toEpochMilli();
        List<Integer> supportedDataVersions = IntStream.rangeClosed(4786, 5141).boxed().toList();

        Bukkit.getPluginManager().registerEvents(this, this);

        saveDefaultConfig();
        messages = new Messages(this);

        try {
            File db = new File(getDataFolder(), "maps.db");
            boolean databaseExisted = db.isFile();
            this.conn = DriverManager.getConnection("jdbc:sqlite:" + db.getAbsolutePath());
            Database database = new Database(this, conn);
            Map<String, List<DatabaseColumn>> schema = Map.of(
                    "maps", List.of(
                            new DatabaseColumn("creator", "TEXT", "NOT NULL"),
                            new DatabaseColumn("map_id", "INTEGER", "PRIMARY KEY"),
                            new DatabaseColumn("local_path", "TEXT", "NOT NULL"),
                            new DatabaseColumn("url", "TEXT", "NOT NULL"),
                            new DatabaseColumn("hash", "TEXT"),
                            new DatabaseColumn("params", "TEXT") // format: "<param>:<value> <param>:<value> ...".
                                                                 // Identical to "/map get" args
                    ));

            if (databaseExisted && database.requiresSynchronization(schema) && !backupDatabase(db)) {
                logger.error("Database schema migration cancelled because the backup could not be created.");
                conn.close();
                return;
            }

            if (!database.synchronizeSchema(schema)) {
                logger.error("Database schema migration failed.");
                conn.close();
                return;
            }
        } catch (SQLException e) {
            logger.error("Failed to connect to database! Error: {}", e.getMessage());
            return;
        }

        if (getConfig().getBoolean("metrics.enabled", true)) {
            metrics = new Metrics(this, 36027);
        }

        getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event -> {
            final Commands commands = event.registrar();

            commands.register(
                    "map",
                    messages.raw("commands.map.description"),
                    new MapHandler(this, conn));
        });

        File fld = new File(getDataFolder(), "images");
        if (!fld.exists()) {
            logger.info("'images' folder does not exist, creating it...");
            if (fld.mkdirs()) {
                logger.info("Folder created!");
            } else {
                logger.warn("Failed to create folder!");
            }
        }

        if (!getConfig().getBoolean("map.temp", false)) {
            Bukkit.getScheduler().runTaskLater(this, () -> {
                logger.info("Restoring images...");
                long restoreStart = Instant.now().toEpochMilli();
                Maps maps = new Maps(this, conn, logger, getDataFolder());
                int loaded = maps.loadSaved();
                logger.info("Successfully loaded {} images in {} ms!", loaded,
                        Instant.now().toEpochMilli() - restoreStart);

                if (getConfig().getBoolean("map.cleanupUnusedFiles", true)) {
                    Maps.CleanupResult cleanup = maps.cleanupUnusedFiles();
                    if (cleanup.deletedFiles() > 0) {
                        logger.info("Cleaned up {} unused file(s), freed {} KB",
                                cleanup.deletedFiles(),
                                Math.round((double) cleanup.freedBytes() / 1024.0 * 10.0) / 10.0);
                    } else {
                        logger.info("No unused files found.");
                    }
                }
            }, 20L);
        }

        logger.info("Validating config.yml...");
        Updates.validateAndFixConfig(this);

        if (getConfig().getBoolean("updates.check", true)) {
            logger.info("Checking for updates...");
            Updates.checkUpdates(this, getConfig().getBoolean("updates.beta", false)).thenAccept(out -> {
                if (out.hasUpdates()) {
                    logger.info("New update is available!");
                    logger.info("Download it here: https://github.com/kararasenok-gd/mapget/releases/tag/v{}",
                            out.tag());
                    logger.info("Or here: https://modrinth.com/plugin/mapget/version/{}", out.tag());
                } else {
                    logger.info("Everything is fine. mapget is running on latest version. Yippee :3");
                }
                ;
            });
        }

        int serverVersion = Bukkit.getUnsafe().getDataVersion();
        if (!supportedDataVersions.contains(serverVersion)) {
            String serverVersionToDisplay = getServer().getMinecraftVersion();

            logger.warn(
                    "Version {} has not been tested. You can continue using the plugin, but be prepared for it to have bugs or not work at all.",
                    serverVersionToDisplay);
            logger.warn(
                    "In most cases, everything will be fine, but if any issues arise, please report it here: https://github.com/kararasenok-gd/mapget/issues/");
        }

        long enableTime = Instant.now().toEpochMilli() - startTime;
        logger.info("Plugin enabled successfully in {} ms!", enableTime);
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player plr = event.getPlayer();
        
        if (plr.hasPermission("mapget.update") && getConfig().getBoolean("updates.checkOnJoin", true)
                && joinUpdateNotificationsEnabled(plr)) {
            Updates.checkUpdates(this, getConfig().getBoolean("updates.beta", false)).thenAccept(out -> {
                if (out.hasUpdates()) {
                    String updateUrlGH = "https://github.com/kararasenok-gd/mapget/releases/tag/v" + out.tag();
                    String updateUrlMR = "https://modrinth.com/plugin/mapget/version/" + out.tag();
                    messages().send(plr,
                            "commands.update.available-join",
                            "github", updateUrlGH,
                            "modrinth", updateUrlMR);
                };
            });
        }
    }

    private boolean backupDatabase(File database) {
        File backupFolder = new File(getDataFolder(), "backup");
        if (!backupFolder.exists() && !backupFolder.mkdirs()) {
            logger.warn("Failed to create folder for backups. Saving the database backup in the plugin folder.");
            backupFolder = getDataFolder();
        }

        String timestamp = new SimpleDateFormat("dd-MM-yyyy-HH-mm-ss").format(new Date());
        File backup = new File(backupFolder, timestamp + "-maps.db");
        try {
            Files.copy(database.toPath(), backup.toPath(), StandardCopyOption.REPLACE_EXISTING);
            logger.info("Created database backup at {}", backup.getAbsolutePath());
            return true;
        } catch (IOException e) {
            logger.warn("Could not back up database to {}: {}", backup.getAbsolutePath(), e.getMessage());
            return false;
        }
    }

    @Override
    public void onDisable() {
        // logger.info("Disabling...");
        long start = Instant.now().toEpochMilli();
        if (metrics != null) {
            metrics.shutdown();
        }

        try {
            if (conn != null && !conn.isClosed()) {
                conn.close();
                logger.info("Connection to database closed");
            }
        } catch (SQLException e) {
            logger.error("Failed to close connection to database! Error: {}", e.getMessage());
        }

        logger.info("Plugin disabled in {} ms!", Instant.now().toEpochMilli() - start);
    }
}
