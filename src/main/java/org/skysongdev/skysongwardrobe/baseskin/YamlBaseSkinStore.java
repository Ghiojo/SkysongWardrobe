package org.skysongdev.skysongwardrobe.baseskin;

import org.bukkit.configuration.file.YamlConfiguration;
import org.skysongdev.skysongwardrobe.render.ArmModel;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.logging.Logger;

/**
 * Saves each player's base skins to {@code <folder>/<uuid>.yml}, as a list of entries so that
 * profile names with dots or spaces need no escaping. Each entry holds its profile name, arm
 * model, when it was set and the PNG in Base64. An entry that can't be read is logged, skipped
 * and kept in the file when the player's other base skins are saved.
 */
public final class YamlBaseSkinStore implements BaseSkinStore {
    private static final String SKINS = "skins";
    private static final String PROFILE = "profile";
    private static final String ARMS = "arms";
    private static final String SET_AT = "set-at";
    private static final String PNG = "png";

    private final Path folder;
    private final Logger logger;

    public YamlBaseSkinStore(Path folder, Logger logger) {
        this.folder = folder;
        this.logger = logger;
    }

    @Override
    public synchronized Optional<ProfileBaseSkin> read(CharacterKey character) {
        return Optional.ofNullable(readAll(character.player()).get(character.profile()));
    }

    @Override
    public synchronized Map<String, ProfileBaseSkin> readAll(UUID player) {
        Map<String, ProfileBaseSkin> skins = new LinkedHashMap<>();
        for (Map<?, ?> entry : entries(player)) {
            parse(player, entry).ifPresent(skin -> skins.put(String.valueOf(entry.get(PROFILE)), skin));
        }
        return skins;
    }

    @Override
    public synchronized void write(CharacterKey character, ProfileBaseSkin skin) throws IOException {
        List<Map<?, ?>> entries = others(character);
        Map<String, Object> entry = new LinkedHashMap<>();
        entry.put(PROFILE, character.profile());
        entry.put(ARMS, skin.armModel().name().toLowerCase(Locale.ROOT));
        entry.put(SET_AT, skin.setAt().toString());
        entry.put(PNG, Base64.getEncoder().encodeToString(skin.png()));
        entries.add(entry);
        save(character.player(), entries);
    }

    @Override
    public synchronized void delete(CharacterKey character) throws IOException {
        List<Map<?, ?>> entries = entries(character.player());
        List<Map<?, ?>> kept = others(character);
        if (kept.size() != entries.size()) {
            save(character.player(), kept);
        }
    }

    private List<Map<?, ?>> others(CharacterKey character) {
        List<Map<?, ?>> kept = new ArrayList<>();
        for (Map<?, ?> entry : entries(character.player())) {
            if (!character.profile().equals(String.valueOf(entry.get(PROFILE)))) {
                kept.add(entry);
            }
        }
        return kept;
    }

    private void save(UUID player, List<Map<?, ?>> entries) throws IOException {
        Path path = file(player);
        if (entries.isEmpty()) {
            Files.deleteIfExists(path);
            return;
        }
        YamlConfiguration file = new YamlConfiguration();
        file.set("owner", player.toString());
        file.set(SKINS, entries);
        Files.createDirectories(folder);
        file.save(path.toFile());
    }

    private List<Map<?, ?>> entries(UUID player) {
        Path path = file(player);
        if (!Files.isRegularFile(path)) {
            return new ArrayList<>();
        }
        return new ArrayList<>(YamlConfiguration.loadConfiguration(path.toFile()).getMapList(SKINS));
    }

    private Optional<ProfileBaseSkin> parse(UUID player, Map<?, ?> entry) {
        try {
            Object profile = entry.get(PROFILE);
            if (profile == null) {
                throw new IllegalArgumentException("it has no profile");
            }
            ArmModel arms = ArmModel.valueOf(String.valueOf(entry.get(ARMS)).toUpperCase(Locale.ROOT));
            Instant setAt = Instant.parse(String.valueOf(entry.get(SET_AT)));
            byte[] png = Base64.getDecoder().decode(String.valueOf(entry.get(PNG)));
            return Optional.of(new ProfileBaseSkin(png, arms, setAt));
        } catch (IllegalArgumentException | DateTimeParseException broken) {
            logger.warning(file(player) + ": a base skin can't be read (" + broken.getMessage()
                    + "), so it is skipped and kept in the file untouched.");
            return Optional.empty();
        }
    }

    private Path file(UUID player) {
        return folder.resolve(player + ".yml");
    }
}
