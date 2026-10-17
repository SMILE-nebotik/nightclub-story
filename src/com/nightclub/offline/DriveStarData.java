package com.nightclub.offline;

/**
 * Keys the renderer reads out of GameContext.driveStarData.
 *
 * Every one of these is dereferenced without a null check somewhere in the
 * *DriveStar views, so a missing entry is a crash rather than a missing
 * icon -- e.g. MultiItemDriveStar.updatePrimaryStatus() goes straight for
 * driveStarData.factoryReady.texture the moment a counter is on the board.
 *
 * Listed here (Android-free) so the unit tests can assert none go missing.
 */
public class DriveStarData {

    /** Entries that are read as dictionaries with a "texture" string. */
    public static final String[] TEXTURE_ENTRIES = {
        "factoryReady", "contractReady", "contractExpired", "statusHarvest",
        "statusPrepare", "statusIndicator", "ready"
    };

    /** Entries read as dictionaries, but for other fields. */
    public static final String[] OTHER_ENTRIES = {
        "watered", "constructableScaffolds", "avatarTextures", "avatarActions",
        "onBoardExpansion"
    };

    public static String[] allEntries() {
        String[] all = new String[TEXTURE_ENTRIES.length + OTHER_ENTRIES.length];
        System.arraycopy(TEXTURE_ENTRIES, 0, all, 0, TEXTURE_ENTRIES.length);
        System.arraycopy(OTHER_ENTRIES, 0, all, TEXTURE_ENTRIES.length, OTHER_ENTRIES.length);
        return all;
    }
}
