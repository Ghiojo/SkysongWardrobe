package org.skysongdev.skysongwardrobe.commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import org.bukkit.Server;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.skysongdev.skysongwardrobe.baseskin.BaseSkinChanger;
import org.skysongdev.skysongwardrobe.baseskin.CharacterKey;
import org.skysongdev.skysongwardrobe.config.PluginConfiguration;
import org.skysongdev.skysongwardrobe.download.SkinDownloader;
import org.skysongdev.skysongwardrobe.render.ArmModel;

import java.net.URI;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * {@code /sw skin}: the base skin a character wears under its outfit.
 * <ul>
 *     <li>{@code /sw skin}: what the profile you are playing wears.</li>
 *     <li>{@code /sw skin set <link> <classic|slim> [player] [profile]}: a new base skin.</li>
 *     <li>{@code /sw skin clear [player] [profile]}: back to the player's own skin.</li>
 *     <li>{@code /sw skin show [player] [profile]}: what a profile wears.</li>
 * </ul>
 * The player is online; the profile defaults to the one they are playing. Everyone may change
 * their own profiles; another player's need {@link #OTHER}.
 */
public final class BaseSkinCommand implements SubCommand {
    /** Changing or showing another player's base skins. */
    public static final String OTHER = "skysongwardrobe.baseskin.other";

    private static final String SET_ARGUMENTS = "link classic|slim [player] [profile]";
    private static final String PLAYER = "player";
    private static final String PROFILE = "profile";

    private final BaseSkinChanger changer;
    private final PluginConfiguration configuration;
    private final Server server;

    public BaseSkinCommand(BaseSkinChanger changer, PluginConfiguration configuration, Server server) {
        this.changer = changer;
        this.configuration = configuration;
        this.server = server;
    }

    /** What to do once the target and their character are known. */
    @FunctionalInterface
    private interface Action {
        void run(CommandSender sender, Player target, CharacterKey character);
    }

    @Override
    public LiteralArgumentBuilder<CommandSourceStack> node() {
        return LiteralArgumentBuilder.<CommandSourceStack>literal("skin")
                .requires(source -> source.getSender() instanceof Player || source.getSender().hasPermission(OTHER))
                .executes(context -> run(context, changer::describe))
                .then(targeted(LiteralArgumentBuilder.<CommandSourceStack>literal("show"), changer::describe))
                .then(targeted(LiteralArgumentBuilder.<CommandSourceStack>literal("clear"), changer::clear))
                .then(LiteralArgumentBuilder.<CommandSourceStack>literal("set")
                        .then(RequiredArgumentBuilder.<CommandSourceStack, String>argument(SET_ARGUMENTS,
                                        StringArgumentType.greedyString())
                                .suggests(this::suggestSet)
                                .executes(this::set)));
    }

    /** Adds {@code [player] [profile]} to {@code node}, each form running the action. */
    private <T extends ArgumentBuilder<CommandSourceStack, T>> T targeted(
            T node, Action action) {
        return node.executes(context -> run(context, action))
                .then(RequiredArgumentBuilder.<CommandSourceStack, String>argument(PLAYER, StringArgumentType.word())
                        .suggests(OnlinePlayers.suggestions(server))
                        .executes(context -> run(context, action))
                        .then(RequiredArgumentBuilder.<CommandSourceStack, String>argument(PROFILE, StringArgumentType.word())
                                .executes(context -> run(context, action))));
    }

    /** A link holds characters Brigadier's words can't, so the set arguments are split by hand. */
    private int set(CommandContext<CommandSourceStack> context) {
        CommandSender sender = context.getSource().getSender();
        String[] words = StringArgumentType.getString(context, SET_ARGUMENTS).trim().split("\\s+");
        Optional<URI> link = SkinDownloader.httpLink(words[0]);
        if (link.isEmpty()) {
            configuration.messages().send(sender, "upload.invalid-link", Map.of("link", words[0]));
            return 0;
        }
        String typedArms = words.length > 1 ? words[1].toLowerCase(Locale.ROOT) : "";
        if (!typedArms.equals("classic") && !typedArms.equals("slim")) {
            configuration.messages().send(sender, "skin.invalid-arms", Map.of("arms", typedArms));
            return 0;
        }
        ArmModel arms = ArmModel.valueOf(typedArms.toUpperCase(Locale.ROOT));
        return run(sender, word(words, 2), word(words, 3),
                (asker, target, character) -> changer.set(asker, target, character, link.get(), arms));
    }

    /** Suggests the arm models after the link, then online players. */
    private CompletableFuture<Suggestions> suggestSet(CommandContext<CommandSourceStack> context,
                                                     SuggestionsBuilder builder) {
        String typed = builder.getRemaining();
        int lastSpace = typed.lastIndexOf(' ');
        int word = typed.isBlank() ? 0 : typed.trim().split("\\s+").length - (typed.endsWith(" ") ? 0 : 1);
        SuggestionsBuilder last = builder.createOffset(builder.getStart() + lastSpace + 1);
        String start = typed.substring(lastSpace + 1).toLowerCase(Locale.ROOT);
        if (word == 1) {
            List.of("classic", "slim").stream().filter(arms -> arms.startsWith(start)).forEach(last::suggest);
        } else if (word == 2) {
            server.getOnlinePlayers().stream().map(Player::getName)
                    .filter(name -> name.toLowerCase(Locale.ROOT).startsWith(start)).forEach(last::suggest);
        }
        return last.buildFuture();
    }

    private static Optional<String> word(String[] words, int index) {
        return words.length > index ? Optional.of(words[index]) : Optional.empty();
    }

    private int run(CommandContext<CommandSourceStack> context, Action action) {
        return run(context.getSource().getSender(), argument(context, PLAYER), argument(context, PROFILE), action);
    }

    private int run(CommandSender sender, Optional<String> name, Optional<String> profile, Action action) {
        Optional<Player> target = name
                .map(typed -> OnlinePlayers.find(server, typed, sender, configuration))
                .orElseGet(() -> OnlinePlayers.self(sender, configuration));
        if (target.isEmpty()) {
            return 0;
        }
        if (!target.get().equals(sender) && !sender.hasPermission(OTHER)) {
            configuration.messages().send(sender, "skin.no-permission-other");
            return 0;
        }
        Optional<CharacterKey> character = profile.isPresent()
                ? changer.named(target.get(), profile.get())
                : Optional.of(changer.active(target.get()));
        if (character.isEmpty()) {
            configuration.messages().send(sender, "skin.unknown-profile",
                    Map.of("player", target.get().getName(), "profile", profile.get()));
            return 0;
        }
        action.run(sender, target.get(), character.get());
        return Command.SINGLE_SUCCESS;
    }

    private static Optional<String> argument(CommandContext<CommandSourceStack> context, String name) {
        try {
            return Optional.of(StringArgumentType.getString(context, name));
        } catch (IllegalArgumentException absent) {
            return Optional.empty();
        }
    }
}
