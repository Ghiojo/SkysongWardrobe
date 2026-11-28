package org.skysongdev.skysongwardrobe.storage.sql;

import org.skysongdev.skysongwardrobe.baseskin.BaseSkinStore;
import org.skysongdev.skysongwardrobe.baseskin.CharacterKey;
import org.skysongdev.skysongwardrobe.baseskin.ProfileBaseSkin;
import org.skysongdev.skysongwardrobe.render.ArmModel;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Base skins in the {@code base_skins} table, one row per character. The profile name is kept as
 * its UTF-8 bytes, so profiles told apart only by case ({@code Mage} and {@code mage}) stay apart
 * on MySQL too, whose text columns ignore case.
 */
public final class SqlBaseSkinStore implements BaseSkinStore {
    private static final List<String> KEY = List.of("player", "profile");
    private static final List<String> COLUMNS = List.of("arms", "set_at", "png");

    private final SqlDatabase database;
    private final String table;

    public SqlBaseSkinStore(SqlDatabase database) {
        this.database = database;
        this.table = database.table("base_skins");
    }

    /** Schema step 6. */
    static List<String> createTables(SqlDatabase database) {
        return List.of("CREATE TABLE " + database.table("base_skins") + " (player VARCHAR(36) NOT NULL,"
                + " profile VARBINARY(80) NOT NULL, arms VARCHAR(16) NOT NULL, set_at BIGINT NOT NULL,"
                + " png " + database.dialect().largeBlobType() + " NOT NULL, PRIMARY KEY (player, profile))");
    }

    @Override
    public Optional<ProfileBaseSkin> read(CharacterKey character) throws IOException {
        try (Connection connection = database.dataSource().getConnection();
             PreparedStatement select = connection.prepareStatement(
                     "SELECT arms, set_at, png FROM " + table + " WHERE player = ? AND profile = ?")) {
            select.setString(1, character.player().toString());
            select.setBytes(2, bytes(character.profile()));
            try (ResultSet result = select.executeQuery()) {
                return result.next() ? Optional.of(skin(result, 1)) : Optional.empty();
            }
        } catch (SQLException failed) {
            throw new IOException("Could not read the base skin of " + character, failed);
        }
    }

    @Override
    public Map<String, ProfileBaseSkin> readAll(UUID player) throws IOException {
        Map<String, ProfileBaseSkin> skins = new LinkedHashMap<>();
        try (Connection connection = database.dataSource().getConnection();
             PreparedStatement select = connection.prepareStatement(
                     "SELECT profile, arms, set_at, png FROM " + table + " WHERE player = ?")) {
            select.setString(1, player.toString());
            try (ResultSet result = select.executeQuery()) {
                while (result.next()) {
                    skins.put(new String(result.getBytes(1), StandardCharsets.UTF_8), skin(result, 2));
                }
            }
            return skins;
        } catch (SQLException failed) {
            throw new IOException("Could not read the base skins of " + player, failed);
        }
    }

    @Override
    public void write(CharacterKey character, ProfileBaseSkin skin) throws IOException {
        try (Connection connection = database.dataSource().getConnection();
             PreparedStatement upsert = connection.prepareStatement(database.dialect().upsert(table, KEY, COLUMNS))) {
            upsert.setString(1, character.player().toString());
            upsert.setBytes(2, bytes(character.profile()));
            upsert.setString(3, skin.armModel().name().toLowerCase(Locale.ROOT));
            upsert.setLong(4, skin.setAt().toEpochMilli());
            upsert.setBytes(5, skin.png());
            upsert.executeUpdate();
        } catch (SQLException failed) {
            throw new IOException("Could not save the base skin of " + character, failed);
        }
    }

    @Override
    public void delete(CharacterKey character) throws IOException {
        try (Connection connection = database.dataSource().getConnection();
             PreparedStatement delete = connection.prepareStatement(
                     "DELETE FROM " + table + " WHERE player = ? AND profile = ?")) {
            delete.setString(1, character.player().toString());
            delete.setBytes(2, bytes(character.profile()));
            delete.executeUpdate();
        } catch (SQLException failed) {
            throw new IOException("Could not delete the base skin of " + character, failed);
        }
    }

    private static ProfileBaseSkin skin(ResultSet result, int first) throws SQLException {
        ArmModel arms = ArmModel.valueOf(result.getString(first).toUpperCase(Locale.ROOT));
        return new ProfileBaseSkin(result.getBytes(first + 2), arms, Instant.ofEpochMilli(result.getLong(first + 1)));
    }

    private static byte[] bytes(String profile) {
        return profile.getBytes(StandardCharsets.UTF_8);
    }
}
