package org.skysongdev.skysongwardrobe.baseskin;

import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.skysongdev.skysongwardrobe.api.event.ProfileSkinChangeEvent;
import org.skysongdev.skysongwardrobe.scheduling.TaskRunner;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * The one way base skins change, for the command, the API and deleted profiles alike: saves
 * the change, then on the main thread fires {@link ProfileSkinChangeEvent} and renders the player
 * if they are online and playing that character. An offline player's base skins are only cached
 * while they change, so changing many offline players' keeps none of them in memory. A new base
 * skin is also signed on its own, for other plugins' player heads.
 */
public final class BaseSkinEditor {
    private final BaseSkinRepository baseSkins;
    private final Supplier<ActiveCharacters> characters;
    private final Server server;
    private final TaskRunner tasks;
    private final Consumer<Player> render;
    private final Supplier<Optional<BaseSkinTextures>> textures;

    /** @param textures signs new base skins for player heads; empty until rendering has started */
    public BaseSkinEditor(BaseSkinRepository baseSkins, Supplier<ActiveCharacters> characters, Server server,
                          TaskRunner tasks, Consumer<Player> render, Supplier<Optional<BaseSkinTextures>> textures) {
        this.baseSkins = baseSkins;
        this.characters = characters;
        this.server = server;
        this.tasks = tasks;
        this.render = render;
        this.textures = textures;
    }

    /** The character's base skin, empty when it wears the player's own skin. */
    public Optional<ProfileBaseSkin> find(CharacterKey character) {
        return baseSkins.find(character);
    }

    /** Sets the character's base skin. The future completes once it is saved, and fails if the save did. */
    public CompletableFuture<Void> set(CharacterKey character, ProfileBaseSkin skin) {
        CompletableFuture<Void> saved = changed(character, false, baseSkins.set(character, skin));
        // Signed at once, so a player head can show it before anyone asks. A failure needs no word
        // here: the queue logs refused uploads, and a missing API key is warned about at start.
        textures.get().ifPresent(signer -> saved.thenRun(() -> signer.sign(character, skin)
                .exceptionally(failed -> null)));
        return saved;
    }

    /** Takes the character back to the player's own skin. */
    public CompletableFuture<Void> clear(CharacterKey character) {
        textures.get().ifPresent(signer -> signer.cancel(character));
        return changed(character, true, baseSkins.clear(character));
    }

    private CompletableFuture<Void> changed(CharacterKey character, boolean cleared, CompletableFuture<Void> save) {
        return save.thenRun(() -> tasks.sync(() -> {
            server.getPluginManager().callEvent(new ProfileSkinChangeEvent(character.player(), character.profile(), cleared));
            Player online = server.getPlayer(character.player());
            if (online == null) {
                baseSkins.unload(character.player());
            } else if (characters.get().active(online).equals(character)) {
                render.accept(online);
            }
        }));
    }
}
