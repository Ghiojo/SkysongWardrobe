package org.skysongdev.skysongwardrobe.storage.importing;

import org.skysongdev.skysongwardrobe.baseskin.BaseSkinStore;
import org.skysongdev.skysongwardrobe.baseskin.CharacterKey;
import org.skysongdev.skysongwardrobe.baseskin.ProfileBaseSkin;
import org.skysongdev.skysongwardrobe.baseskin.YamlBaseSkinStore;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.logging.Logger;
import java.util.stream.Stream;

/** Copies the {@code base-skins/<uuid>.yml} files into the database; a character it already has is skipped. */
public final class BaseSkinImporter implements DatasetImporter {
    private static final String SUFFIX = ".yml";

    private final Path folder;
    private final BaseSkinStore target;
    private final Logger logger;

    public BaseSkinImporter(Path folder, BaseSkinStore target, Logger logger) {
        this.folder = folder;
        this.target = target;
        this.logger = logger;
    }

    @Override
    public String dataset() {
        return "base skins";
    }

    @Override
    public ImportResult run() throws IOException {
        YamlBaseSkinStore files = new YamlBaseSkinStore(folder, logger);
        int imported = 0;
        int skipped = 0;
        for (UUID player : players()) {
            for (Map.Entry<String, ProfileBaseSkin> skin : files.readAll(player).entrySet()) {
                CharacterKey character = new CharacterKey(player, skin.getKey());
                if (target.read(character).isPresent()) {
                    skipped++;
                } else {
                    target.write(character, skin.getValue());
                    imported++;
                }
            }
        }
        return new ImportResult(dataset(), imported, skipped);
    }

    private List<UUID> players() throws IOException {
        if (!Files.isDirectory(folder)) {
            return List.of();
        }
        try (Stream<Path> paths = Files.list(folder)) {
            return paths.filter(Files::isRegularFile)
                    .map(path -> path.getFileName().toString())
                    .filter(name -> name.endsWith(SUFFIX))
                    .flatMap(name -> parse(name.substring(0, name.length() - SUFFIX.length())).stream())
                    .toList();
        }
    }

    private static Optional<UUID> parse(String name) {
        try {
            return Optional.of(UUID.fromString(name));
        } catch (IllegalArgumentException notAPlayer) {
            return Optional.empty();
        }
    }
}
