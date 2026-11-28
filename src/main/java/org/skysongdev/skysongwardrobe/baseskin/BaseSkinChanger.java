package org.skysongdev.skysongwardrobe.baseskin;

import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.skysongdev.skysongwardrobe.config.PluginConfiguration;
import org.skysongdev.skysongwardrobe.download.DownloadResult;
import org.skysongdev.skysongwardrobe.download.SkinSource;
import org.skysongdev.skysongwardrobe.prompt.ConfirmationPrompt;
import org.skysongdev.skysongwardrobe.prompt.PromptText;
import org.skysongdev.skysongwardrobe.render.ArmModel;
import org.skysongdev.skysongwardrobe.scheduling.TaskRunner;

import java.net.URI;
import java.time.Clock;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Setting, clearing and showing a character's base skin, for {@code /sw skin}. A player asking
 * agrees first; then the image is downloaded off the main thread with the same checks as gallery
 * uploads and saved. A change to the character the player is playing renders them at once; any
 * other character renders when they switch to it. Every outcome is a message from messages.yml.
 */
public final class BaseSkinChanger {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd").withZone(ZoneOffset.UTC);

    /** What the changer works with besides the base skins. */
    public record Parts(Supplier<ActiveCharacters> characters, Supplier<SkinSource> source, ConfirmationPrompt prompt,
                        TaskRunner tasks, Clock clock, Consumer<Player> render, Logger logger) {
    }

    private final BaseSkinRepository baseSkins;
    private final PluginConfiguration configuration;
    private final Parts parts;

    public BaseSkinChanger(BaseSkinRepository baseSkins, PluginConfiguration configuration, Parts parts) {
        this.baseSkins = baseSkins;
        this.configuration = configuration;
        this.parts = parts;
    }

    /** The character {@code target} is playing now. Main thread only. */
    public CharacterKey active(Player target) {
        return parts.characters().get().active(target);
    }

    /** The target's character called {@code profile}, if they have one. Main thread only. */
    public Optional<CharacterKey> named(Player target, String profile) {
        return parts.characters().get().named(target, profile);
    }

    /** Downloads the image at {@code link} and makes it the character's base skin, once the asker agrees. */
    public void set(CommandSender asker, Player target, CharacterKey character, URI link, ArmModel arms) {
        Map<String, String> placeholders = placeholders(target, character);
        placeholders.put("link", link.toString());
        placeholders.put("arms", arms.name().toLowerCase(Locale.ROOT));
        Runnable download = () -> download(asker, target, character, link, arms, placeholders);
        if (asker instanceof Player player) {
            parts.prompt().ask(player, PromptText.from(configuration.messages(), "skin.prompt", placeholders),
                    download, () -> send(asker, "skin.declined", placeholders));
        } else {
            download.run();
        }
    }

    /** Takes the character back to the player's own skin. */
    public void clear(CommandSender asker, Player target, CharacterKey character) {
        Map<String, String> placeholders = placeholders(target, character);
        if (baseSkins.find(character).isEmpty()) {
            send(asker, "skin.nothing-to-clear", placeholders);
            return;
        }
        saved(asker, target, character, baseSkins.clear(character), "skin.cleared", placeholders);
    }

    /** Tells the asker what the character wears under its outfit. */
    public void describe(CommandSender asker, Player target, CharacterKey character) {
        Map<String, String> placeholders = placeholders(target, character);
        Optional<ProfileBaseSkin> skin = baseSkins.find(character);
        if (skin.isEmpty()) {
            send(asker, "skin.shows-own", placeholders);
            return;
        }
        placeholders.put("arms", skin.get().armModel().name().toLowerCase(Locale.ROOT));
        placeholders.put("date", DATE.format(skin.get().setAt()));
        send(asker, "skin.shows-base", placeholders);
    }

    private void download(CommandSender asker, Player target, CharacterKey character, URI link, ArmModel arms,
                          Map<String, String> placeholders) {
        send(asker, "skin.downloading", placeholders);
        SkinSource source = parts.source().get();
        parts.tasks().async(() -> {
            DownloadResult result = source.download(link.toString());
            if (result instanceof DownloadResult.Failure failure) {
                String key = "upload.failed." + failure.reason().name().toLowerCase(Locale.ROOT).replace('_', '-');
                parts.tasks().sync(() -> send(asker, key, placeholders));
                return;
            }
            ProfileBaseSkin skin = new ProfileBaseSkin(((DownloadResult.Success) result).png(), arms,
                    parts.clock().instant());
            parts.tasks().sync(() -> saved(asker, target, character, baseSkins.set(character, skin), "skin.set",
                    placeholders));
        });
    }

    /** Main thread. Tells the asker how the save went, and renders the target if they play that character. */
    private void saved(CommandSender asker, Player target, CharacterKey character, CompletableFuture<Void> save,
                       String doneKey, Map<String, String> placeholders) {
        save.whenComplete((ignored, failed) -> parts.tasks().sync(() -> {
            if (failed != null) {
                parts.logger().log(Level.WARNING, "Could not save the base skin of " + character, failed);
                send(asker, "skin.error", placeholders);
                return;
            }
            send(asker, doneKey, placeholders);
            if (target.isOnline() && active(target).equals(character)) {
                parts.render().accept(target);
            }
        }));
    }

    private void send(CommandSender asker, String key, Map<String, String> placeholders) {
        configuration.messages().send(asker, key, placeholders);
    }

    private Map<String, String> placeholders(Player target, CharacterKey character) {
        Map<String, String> placeholders = new HashMap<>();
        placeholders.put("player", target.getName());
        placeholders.put("profile", character.isPersonal()
                ? PlainTextComponentSerializer.plainText().serialize(configuration.messages().get("skin.personal-profile")) : character.profile());
        return placeholders;
    }
}
