package com.martelstudios.opensettings.storage.jdbc;

import com.hypixel.hytale.logger.HytaleLogger;
import com.martelstudios.opensettings.storage.SettingsStorage;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;

/**
 * Keeps values in two tables of a database several servers may share, so a player's choices
 * follow them across a network: {@code <prefix>server} by namespace and {@code <prefix>player}.
 */
public final class JdbcSettingsStorage implements SettingsStorage {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();

    private final JdbcDriverLoader driverLoader;
    private final JdbcConnectionPool pool;
    private final String serverTable;
    private final String playerTable;

    public JdbcSettingsStorage(@Nonnull String url, @Nullable String user, @Nullable String password, @Nullable String driverClass, @Nullable String driverPath,
                               @Nonnull String tablePrefix, int poolSize, int connectionTimeoutSeconds, boolean createSchema, @Nonnull SqlDialect dialect) {
        this.serverTable = tablePrefix + "server";
        this.playerTable = tablePrefix + "player";

        driverLoader = JdbcDriverLoader.load(url, driverPath, driverClass);

        Properties properties = new Properties();
        if (user != null) properties.setProperty("user", user);
        if (password != null) properties.setProperty("password", password);
        pool = new JdbcConnectionPool(driverLoader.getDriver(), url, properties, poolSize, connectionTimeoutSeconds);

        if (createSchema) prepareSchema(dialect.getTextType());
        LOGGER.atInfo().log("Settings storage: %s as %s", url, dialect);
    }

    @Nonnull
    @Override
    public Map<String, String> loadServer(@Nonnull String namespace) {
        return load("SELECT setting_id, setting_value FROM " + serverTable + " WHERE namespace = ?", namespace);
    }

    @Nonnull
    @Override
    public Map<String, String> loadPlayer(@Nonnull UUID player) {
        return load("SELECT setting_id, setting_value FROM " + playerTable + " WHERE player_id = ?", player.toString());
    }

    @Override
    public void putServer(@Nonnull String namespace, @Nonnull String settingId, @Nullable String json) {
        put(serverTable, "namespace", namespace, settingId, json);
    }

    @Override
    public void putPlayer(@Nonnull UUID player, @Nonnull String settingId, @Nullable String json) {
        put(playerTable, "player_id", player.toString(), settingId, json);
    }

    @Override
    public void close() {
        pool.close();
        driverLoader.close();
    }

    @Nonnull
    private Map<String, String> load(@Nonnull String sql, @Nonnull String owner) {
        return pool.with(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, owner);
                Map<String, String> values = new HashMap<>();
                try (ResultSet rows = statement.executeQuery()) {
                    while (rows.next()) values.put(rows.getString(1), rows.getString(2));
                }
                return values;
            }
        });
    }

    private void put(@Nonnull String table, @Nonnull String ownerColumn, @Nonnull String owner, @Nonnull String settingId, @Nullable String json) {
        pool.inTransaction(connection -> {
            try (PreparedStatement delete = connection.prepareStatement("DELETE FROM " + table + " WHERE " + ownerColumn + " = ? AND setting_id = ?")) {
                delete.setString(1, owner);
                delete.setString(2, settingId);
                delete.executeUpdate();
            }
            if (json != null) {
                try (PreparedStatement insert = connection.prepareStatement("INSERT INTO " + table + " (" + ownerColumn + ", setting_id, setting_value) VALUES (?, ?, ?)")) {
                    insert.setString(1, owner);
                    insert.setString(2, settingId);
                    insert.setString(3, json);
                    insert.executeUpdate();
                }
            }
            return null;
        });
    }

    private void prepareSchema(@Nonnull String text) {
        pool.with(connection -> {
            createTables(connection, text);
            return null;
        });
    }

    private void createTables(@Nonnull Connection connection, @Nonnull String text) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute("CREATE TABLE IF NOT EXISTS " + serverTable + " ("
                + "namespace VARCHAR(190) NOT NULL, "
                + "setting_id VARCHAR(190) NOT NULL, "
                + "setting_value " + text + " NOT NULL, "
                + "PRIMARY KEY (namespace, setting_id))");

            statement.execute("CREATE TABLE IF NOT EXISTS " + playerTable + " ("
                + "player_id VARCHAR(36) NOT NULL, "
                + "setting_id VARCHAR(190) NOT NULL, "
                + "setting_value " + text + " NOT NULL, "
                + "PRIMARY KEY (player_id, setting_id))");
        }
    }
}
