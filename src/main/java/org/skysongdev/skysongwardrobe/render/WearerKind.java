package org.skysongdev.skysongwardrobe.render;

/**
 * Who a render is for, in the order the render queue serves them: players first, then Citizens
 * NPCs, then mannequins, then base skins signed on their own for other plugins' player heads.
 * Only the name is saved in the queue file, so the order can change.
 */
public enum WearerKind {
    PLAYER,
    NPC,
    MANNEQUIN,
    /** A profile's base skin on its own, keyed by {@code BaseSkinTextures.jobId}; nothing wears it. */
    BASE_SKIN
}
