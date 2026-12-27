package org.skysongdev.skysongwardrobe.render;

import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.skysongdev.skysongwardrobe.baseskin.CharacterBaseSkins;
import org.skysongdev.skysongwardrobe.baseskin.ProfileBaseSkin;
import org.skysongdev.skysongwardrobe.config.PluginConfiguration;
import org.skysongdev.skysongwardrobe.config.WardrobeLayout;
import org.skysongdev.skysongwardrobe.scheduling.TaskRunner;
import org.skysongdev.skysongwardrobe.wardrobe.WardrobeRepository;

import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.logging.Logger;

/**
 * Draws a player's outfit, and the layers of the armour they wear, onto their base skin: the base skin of the character they are playing
 * when it has one, else their own skin. The wardrobe, its items' tags, the character and the
 * current texture are read on the main thread; the base download and the {@link OutfitRenderer}
 * run off it. An outfit signed before is applied from the cache, a new one is queued for
 * MineSkin, and an empty outfit puts the base skin back.
 */
public final class SkinRenderer {
    /** What the renderer needs besides the wardrobes and the base skins. */
    public record Parts(OutfitRenderer outfits, SkinApplier applier, TaskRunner tasks, Server server, Logger logger) {
    }

    private final WardrobeRepository wardrobes;
    private final PluginConfiguration configuration;
    private final BaseSkins bases;
    private final CharacterBaseSkins characters;
    private final OutfitRenderer outfits;
    private final SkinApplier applier;
    private final TaskRunner tasks;
    private final Server server;
    private final Logger logger;

    public SkinRenderer(WardrobeRepository wardrobes, PluginConfiguration configuration, BaseSkins bases,
                        CharacterBaseSkins characters, Parts parts) {
        this.wardrobes = wardrobes;
        this.configuration = configuration;
        this.bases = bases;
        this.characters = characters;
        this.outfits = parts.outfits();
        this.applier = parts.applier();
        this.tasks = parts.tasks();
        this.server = parts.server();
        this.logger = parts.logger();
    }

    /** Renders the player's outfit. Call on the main thread. */
    public void render(Player player) {
        Optional<WardrobeLayout> layout = configuration.layout();
        if (layout.isEmpty()) {
            return;
        }
        UUID owner = player.getUniqueId();
        Optional<SignedTexture> current = PlayerSkins.current(player);
        Optional<ProfileBaseSkin> chosen = characters.select(player).baseSkin();
        List<ItemLayers> worn = outfits.read(wardrobes.load(owner).worn(layout.get(), ArmorItems.of(player)));
        tasks.async(() -> render(owner, current, chosen, worn));
    }

    private void render(UUID owner, Optional<SignedTexture> current, Optional<ProfileBaseSkin> chosen,
                        List<ItemLayers> worn) {
        // Always learnt, so a character without a base skin finds the player's own skin later.
        Optional<BaseSkin> own = bases.resolve(owner, current);
        Optional<BufferedImage> chosenImage = chosen.flatMap(this::decode);
        OutfitRenderer.Outcome outcome;
        if (chosen.isPresent() && chosenImage.isPresent()) {
            outcome = outfits.render(owner, WearerKind.PLAYER, chosenImage.get(), chosen.get().armModel(),
                    Optional.empty(), worn);
        } else if (own.isPresent()) {
            outcome = outfits.render(owner, WearerKind.PLAYER, own.get().image(), own.get().armModel(),
                    Optional.of(own.get().texture()), worn);
        } else {
            return;
        }
        switch (outcome) {
            case OutfitRenderer.Outcome.Ready ready -> tasks.sync(() -> applier.apply(owner, ready.texture()));
            case OutfitRenderer.Outcome.Queued queued -> {
                applier.queued(owner, queued.hash());
                tasks.sync(() -> tellQueued(owner));
            }
            case OutfitRenderer.Outcome.NoApiKey none -> {
                if (configuration.settings().verbose()) {
                    logger.info("Not rendering the outfit of " + owner + ": config.yml has no MineSkin API key.");
                }
            }
        }
    }

    private Optional<BufferedImage> decode(ProfileBaseSkin skin) {
        Optional<BufferedImage> image = skin.image();
        if (image.isEmpty()) {
            logger.warning("A saved base skin can't be read as a skin image; using the player's own skin.");
        }
        return image;
    }

    private void tellQueued(UUID owner) {
        Player online = server.getPlayer(owner);
        if (online != null) {
            configuration.messages().send(online, "render.queued");
        }
    }
}
