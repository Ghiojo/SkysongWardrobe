package org.skysongdev.skysongwardrobe.render;

import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.skysongdev.skysongwardrobe.scheduling.TaskRunner;

import java.util.Optional;
import java.util.UUID;

/**
 * Puts finished skins on players, on the main thread. A skin from the render queue is applied
 * only if it is still the player's newest look (see {@link LatestLooks}), so a switch of profile
 * or outfit while it was being signed is never undone. A player who left before their skin was
 * signed gets it on their next join: the join re-renders the outfit and finds it in the cache.
 */
public final class SkinApplier implements RenderListener {
    private final Server server;
    private final TaskRunner tasks;
    private final LatestLooks looks;

    public SkinApplier(Server server, TaskRunner tasks, TextureCache cache) {
        this.server = server;
        this.tasks = tasks;
        this.looks = new LatestLooks(cache);
    }

    @Override
    public void signed(UUID player, WearerKind kind, SignedTexture texture) {
        if (looks.takeIfLatest(player, texture)) {
            tasks.sync(() -> putOn(player, texture));
        }
    }

    @Override
    public void failed(UUID player, WearerKind kind, String reason) {
        // The queue logged it; the player keeps the skin they have.
    }

    /** The player's newest look waits in the render queue under this hash. */
    public void queued(UUID player, String hash) {
        looks.queued(player, hash);
    }

    /** Puts the texture on the player now, as their newest look, if online and not already wearing it. Main thread only. */
    public void apply(UUID player, SignedTexture texture) {
        looks.shown(player);
        putOn(player, texture);
    }

    /** Forgets the player's newest look, for one who left. */
    public void forget(UUID player) {
        looks.forget(player);
    }

    private void putOn(UUID player, SignedTexture texture) {
        Player online = server.getPlayer(player);
        if (online != null && !PlayerSkins.current(online).equals(Optional.of(texture))) {
            PlayerSkins.apply(online, texture);
        }
    }
}
