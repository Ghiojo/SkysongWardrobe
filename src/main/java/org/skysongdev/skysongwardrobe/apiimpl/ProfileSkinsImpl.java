package org.skysongdev.skysongwardrobe.apiimpl;

import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.skysongdev.skysongwardrobe.api.ProfileSkin;
import org.skysongdev.skysongwardrobe.api.ProfileSkins;
import org.skysongdev.skysongwardrobe.api.SignedSkin;
import org.skysongdev.skysongwardrobe.api.SkinChangeResult;
import org.skysongdev.skysongwardrobe.baseskin.ActiveCharacters;
import org.skysongdev.skysongwardrobe.baseskin.BaseSkinEditor;
import org.skysongdev.skysongwardrobe.baseskin.BaseSkinTextures;
import org.skysongdev.skysongwardrobe.baseskin.CharacterKey;
import org.skysongdev.skysongwardrobe.baseskin.ProfileBaseSkin;
import org.skysongdev.skysongwardrobe.render.ArmModel;
import org.skysongdev.skysongwardrobe.render.SignedTexture;
import org.skysongdev.skysongwardrobe.render.TextureInfo;

import java.time.Clock;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;

/** {@link ProfileSkins} on the {@link BaseSkinEditor}, the same path {@code /sw skin} takes. */
final class ProfileSkinsImpl implements ProfileSkins {
    private final MainThread mainThread;
    private final BaseSkinEditor editor;
    private final BaseSkinTextures textures;
    private final Supplier<ActiveCharacters> characters;
    private final Server server;
    private final Clock clock;
    private final Logger logger;

    ProfileSkinsImpl(MainThread mainThread, BaseSkinEditor editor, BaseSkinTextures textures,
                     Supplier<ActiveCharacters> characters, Server server, Clock clock, Logger logger) {
        this.mainThread = mainThread;
        this.editor = editor;
        this.textures = textures;
        this.characters = characters;
        this.server = server;
        this.clock = clock;
        this.logger = logger;
    }

    @Override
    public Optional<String> activeProfile(UUID player) {
        mainThread.check();
        Objects.requireNonNull(player, "player");
        return Optional.ofNullable(server.getPlayer(player)).map(online -> characters.get().active(online).profile());
    }

    @Override
    public Optional<ProfileSkin> get(UUID player, String profile) {
        mainThread.check();
        return editor.find(character(player, profile))
                .map(skin -> new ProfileSkin(skin.png(), skin.armModel() == ArmModel.SLIM, skin.setAt()));
    }

    @Override
    public Optional<SignedSkin> signedTexture(UUID player, String profile) {
        mainThread.check();
        return editor.find(character(player, profile)).flatMap(textures::known).flatMap(ProfileSkinsImpl::signedSkin);
    }

    @Override
    public CompletableFuture<SignedSkin> requestSignedTexture(UUID player, String profile) {
        mainThread.check();
        CharacterKey character = character(player, profile);
        Optional<ProfileBaseSkin> skin = editor.find(character);
        if (skin.isEmpty()) {
            return CompletableFuture.failedFuture(new IllegalStateException(character + " has no base skin"));
        }
        return textures.sign(character, skin.get()).thenApply(texture -> signedSkin(texture).orElseThrow(
                () -> new IllegalStateException("MineSkin returned a texture without a skin for " + character)));
    }

    /** The API's view of a signed texture; empty for a value that names no skin. */
    static Optional<SignedSkin> signedSkin(SignedTexture texture) {
        return TextureInfo.parse(texture.value()).map(info -> new SignedSkin(texture.value(), texture.signature(),
                info.skinUrl(), info.armModel() == ArmModel.SLIM));
    }

    @Override
    public SkinChangeResult set(UUID player, String profile, byte[] png, boolean slim) {
        mainThread.check();
        CharacterKey character = character(player, profile);
        ProfileBaseSkin skin = new ProfileBaseSkin(Objects.requireNonNull(png, "png"),
                slim ? ArmModel.SLIM : ArmModel.CLASSIC, clock.instant());
        if (skin.image().isEmpty()) {
            return SkinChangeResult.NOT_A_SKIN;
        }
        editor.set(character, skin).exceptionally(failed -> failed(character, failed));
        return SkinChangeResult.CHANGED;
    }

    @Override
    public SkinChangeResult clear(UUID player, String profile) {
        mainThread.check();
        CharacterKey character = character(player, profile);
        if (editor.find(character).isEmpty()) {
            return SkinChangeResult.NOTHING_TO_CLEAR;
        }
        editor.clear(character).exceptionally(failed -> failed(character, failed));
        return SkinChangeResult.CHANGED;
    }

    private static CharacterKey character(UUID player, String profile) {
        return new CharacterKey(Objects.requireNonNull(player, "player"), Objects.requireNonNull(profile, "profile"));
    }

    /** The change already shows, so callers don't wait on the save; a failed one is logged. */
    private Void failed(CharacterKey character, Throwable failed) {
        logger.log(Level.WARNING, "Could not save the base skin of " + character, failed);
        return null;
    }
}
