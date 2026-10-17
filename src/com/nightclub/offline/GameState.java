package com.nightclub.offline;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Builds the JSON the client expects. Field names map 1:1 onto the model
 * classes: ModelObjectManager walks the JSON keys, resolves each one with
 * Class.getField() and swallows NoSuchFieldException, so unknown keys are
 * ignored and absent keys keep their Java defaults.
 */
public class GameState {

    public static JSONObject respond(String method, String parameterJson) throws Exception {
        JSONObject root = new JSONObject();
        root.put("requestErrorCode", 0);
        root.put("success", true);

        JSONObject callResult = new JSONObject();
        callResult.put("success", true);
        root.put("callResult", callResult);

        if ("login".equals(method)) {
            root.put("gameData", initialGameData());
        } else {
            // The client is authoritative for its own stats (see
            // ARCHITECTURE.md) and already holds the current cash/
            // experience/etc in memory after a purchase or action. Echoing
            // our own userInfo back -- even gated to only "real" changes --
            // still corrupted the client's live totals to zero and left
            // them that way until the next login. ChangeEvents.apply()
            // already persists whatever the client reports via its "user"
            // tag, which is all the durability we need; nothing needs to
            // be sent back down outside of login.
            ChangeEvents.apply(parameterJson);
        }
        return root;
    }


    /** ModelObjectManager.parseTree() resolves a dict's class from its "type" key. */
    private static JSONObject typed(String type) throws Exception {
        JSONObject o = new JSONObject();
        o.put("type", type);
        return o;
    }

    private static int now() {
        return (int) (System.currentTimeMillis() / 1000L);
    }

    private static JSONObject initialGameData() throws Exception {
        JSONObject data = new JSONObject();
        data.put("userInfo", userInfo());
        data.put("appConstants", appConstants());
        data.put("board", board());
        data.put("loginInfo", loginInfo());
        data.put("items", items());
        data.put("categorySlots", new JSONObject());
        data.put("levelSchedule", levelSchedule());
        data.put("marketTabs", marketTabs());
        data.put("tutorialData", new JSONArray());
        data.put("quests", new JSONObject());
        data.put("storedItems", new JSONObject());
        data.put("receivedGifts", new JSONArray());
        data.put("serverReferenceTime", String.valueOf(now()));
        data.put("systemDataVersion", "1");
        data.put("lastSimulationTime", now());
        String[] maps = {
            "androidPointPackages", "appResources", "breedingSlotsSchedule",
            "energySchedule", "factorySchedule", "hotTip",
            "islandOverviews", "offerItems", "selectSpriteGroupTypeIds",
            "spriteGroupTypes", "visitedIslandOverviews", "catalogs",
            "itemMastery", "userAttractions", "userItemMastery",
            "cachedItems", "cachedCategorySlots"
        };
        for (int i = 0; i < maps.length; i++) {
            data.put(maps[i], new JSONObject());
        }
        String[] lists = {
            "giftCategories", "contractCategories", "saleItems",
            "mandatoryNotices", "optionalNotices", "groupInvites",
            "groupMembers", "karmaList", "avatarMarketTabs",
            "availableGameApps", "suggestedGroupInvites",
            "androidMarketProductInfos", "appleStoreProductIds"
        };
        for (int i = 0; i < lists.length; i++) {
            data.put(lists[i], new JSONArray());
        }
        data.put("groupMarker", "");
        // Texture.use() compares this against AppConfig.CLIENT_CONTENT_CDN_VERSION;
        // matching it keeps the renderer on the sprites bundled in the APK.
        data.put("contentCdnVersion", "1020");
        data.put("cdnVersion", "1020");
        data.put("news", new JSONObject());
        // The client reads session.token from the response (see
        // StormApiBase: "&st=" + sessionToken built from GameContext.session.
        // Leaving this empty appears to make the client treat every screen
        // as an invalid session and re-run login() on every single Activity
        // recreation -- which is what kept resetting the cash count-up
        // animation and the dj meter checkpoint display before they settled.
        JSONObject session = new JSONObject();
        session.put("token", "offline-session");
        data.put("session", session);
        data.put("driveStarData", driveStarData());
        data.put("djSets", djSets());
        return data;
    }

    private static JSONObject userInfo() throws Exception {
        JSONObject user = typed("UserInfo");
        user.put("id", 1);
        user.put("name", "Player");
        user.put("accountName", "player");
        user.put("avatar", "");
        user.put("helpUrl", "");
        user.put("cash", State.get().cash);
        user.put("favorAmount", State.get().favorAmount);
        user.put("experience", State.get().experience);
        user.put("displayExperience", State.get().experience);
        user.put("energy", State.get().energy);
        user.put("energyLastCheckpoint", State.get().energyLastCheckpoint);
        user.put("maxMeter", State.MAX_METER);
        user.put("meterLeft", State.get().meterLeft);
        user.put("meterLastCheckpoint", State.get().meterLastCheckpoint);
        user.put("clientTime", now());
        user.put("tutorialState", State.get().tutorialState);
        JSONArray unlocked = new JSONArray();
        for (Integer id : State.get().unlockedItemIds) {
            unlocked.put(id.intValue());
        }
        user.put("unlockedItemIds", unlocked);
        user.put("isSoundEnabled", true);
        user.put("isMusicSoundEnabled", true);
        user.put("isEffectsSoundEnabled", true);
        user.put("population", 0);
        user.put("happiness", 0);
        user.put("food", 0);
        user.put("slotsUnlocked", 1);
        user.put("savedState", new JSONObject());
        return user;
    }


    private static final int[] TAB_CATEGORIES = { 1, 2, 3, 4, 5, 6, 7, 8 };


    /** Keyed by item id, as GameContext.items is a HashMap. */
    static final int DANCE_TILE_BASE_ID = 59000;
    private static final String[] DANCE_TILE_CANDIDATES = { "item4503", "item4514", "item4513" };

    private static JSONObject items() throws Exception {
        JSONObject all = new JSONObject();
        for (int t = 0; t < DANCE_TILE_CANDIDATES.length; t++) {
            int id = DANCE_TILE_BASE_ID + t;
            JSONObject item = typed("Item");
            item.put("id", id);
            item.put("name", "Dance Tile (" + DANCE_TILE_CANDIDATES[t] + ")");
            item.put("namePlural", "Dance Tiles (" + DANCE_TILE_CANDIDATES[t] + ")");
            item.put("helpText", "");
            item.put("imagePath", DANCE_TILE_CANDIDATES[t] + ".s8i");
            item.put("previewImagePath", DANCE_TILE_CANDIDATES[t] + ".s8i");
            item.put("category", Taxonomy.CAT_DANCE_TILE);
            item.put("subcategory", Taxonomy.SUB_NONE);
            item.put("width", 1);
            item.put("height", 1);
            item.put("cost", 100);
            item.put("sellingPrice", 10);
            item.put("income", 0);
            item.put("experience", 1);
            item.put("minLevel", 1);
            item.put("displayOrder", 0);
            item.put("flags", 0);
            item.put("maxAllowed", 0);
            item.put("favorCost", 0);
            JSONArray dtex = new JSONArray();
            for (int k = 0; k < 4; k++) {
                dtex.put(DANCE_TILE_CANDIDATES[t] + ".s8i");
            }
            JSONObject dview = new JSONObject();
            dview.put("textures", dtex);
            item.put("itemView", dview);
            item.put("croppedImageInfo", new JSONObject());
            item.put("parts", new JSONObject());
            item.put("animationTimings", new JSONArray());
            item.put("preparationStages", new JSONArray());
            all.put(String.valueOf(id), item);
        }
        for (int i = 0; i < Catalog.ITEM_IDS.length; i++) {
            int id = Catalog.ITEM_IDS[i];
            int category = Taxonomy.categoryOf(id);
            JSONObject item = typed("Item");
            item.put("id", id);
            String name = Names.of(id, category);
            item.put("name", name);
            item.put("namePlural", name);
            item.put("helpText", "");
            item.put("imagePath", "item" + id + ".s8i");
            item.put("previewImagePath", "item" + id + ".s8i");
            item.put("category", category);
            item.put("subcategory", Taxonomy.subcategoryOf(id, category));
            item.put("width", 1);
            item.put("height", 1);
            // Tier is the item's position inside its own category, so later
            // entries in a range cost more and earn more -- the shape the
            // original catalogue had, since ids were handed out in order.
            int tier = (id % 1000) / 10;
            long cost = 100L + (long) tier * tier * 35L;
            item.put("cost", cost);
            item.put("sellingPrice", cost / 4);
            item.put("income", Taxonomy.isEarning(category) ? 5 + tier * 3 : 0);
            item.put("experience", 1 + tier / 4);
            item.put("minLevel", 1 + Math.min(tier / 3, 40));
            item.put("displayOrder", i);
            item.put("flags", 0);
            item.put("maxAllowed", 0);
            item.put("favorCost", 0);
            // wall pieces index textures[1] and beyond, so one entry is not enough
            JSONArray textures = new JSONArray();
            for (int t = 0; t < 4; t++) {
                textures.put("item" + id + ".s8i");
            }
            JSONObject view = new JSONObject();
            view.put("textures", textures);
            item.put("itemView", view);
            item.put("croppedImageInfo", new JSONObject());
            item.put("parts", new JSONObject());
            item.put("animationTimings", new JSONArray());
            item.put("preparationStages", new JSONArray());
            all.put(String.valueOf(id), item);
        }
        return all;
    }

    static final int DJ_SET_ID = 6005;
    // starter furniture: ids must satisfy Taxonomy's subcategory rules --
    // even seating id is a table, odd is a chair
    static final int STARTER_TABLE_ID = 1002;
    static final int STARTER_CHAIR_ID = 1003;
    static final int STARTER_BAR_ID = 7003;
    static final int STARTER_DECOR_ID = 2001;

    /**
     * Cell.getDjSet() looks these up by Integer.toString(itemId). The venue
     * needs a live DJ set: UserInfo.readMeter() bails out without one, which
     * leaves the meter unset and crashes getMeter().
     */
    private static JSONObject djSets() throws Exception {
        JSONObject sets = new JSONObject();
        for (int i = 0; i < Catalog.ITEM_IDS.length; i++) {
            int id = Catalog.ITEM_IDS[i];
            if (Taxonomy.categoryOf(id) != Taxonomy.CAT_DJ_SET) {
                continue;
            }
            JSONObject set = typed("DjSet");
            set.put("itemId", id);
            set.put("meterPeriod", 60);
            set.put("meterConsumptionRate", 1);
            set.put("earningPerPeriod", 10);
            sets.put(String.valueOf(id), set);
        }
        return sets;
    }

    /** Cells are serialized as "x,z,itemId,flags" groups separated by ";". */
    private static String serializedCells() {
        return BoardFormat.cells(State.get().cells);
    }

    /**
     * Every entry the renderer may dereference. Missing ones crash the draw
     * loop rather than just dropping an icon -- see DriveStarData.
     */
    private static JSONObject driveStarData() throws Exception {
        JSONObject star = new JSONObject();

        for (int i = 0; i < DriveStarData.TEXTURE_ENTRIES.length; i++) {
            JSONObject entry = new JSONObject();
            entry.put("texture", "");
            entry.put("offsetX", 0);
            entry.put("offsetY", 0);
            star.put(DriveStarData.TEXTURE_ENTRIES[i], entry);
        }
        for (int i = 0; i < DriveStarData.OTHER_ENTRIES.length; i++) {
            JSONObject entry = new JSONObject();
            entry.put("texture", "");
            entry.put("offsetX", 0);
            entry.put("offsetY", 0);
            star.put(DriveStarData.OTHER_ENTRIES[i], entry);
        }

        JSONObject expansion = star.getJSONObject("onBoardExpansion");
        expansion.put("southTexture", "");
        expansion.put("eastTexture", "");
        expansion.put("width", 1);
        expansion.put("height", 1);

        return star;
    }

    /** Cumulative experience needed per level; the client reads plain Integers. */
    private static JSONArray levelSchedule() throws Exception {
        JSONArray schedule = new JSONArray();
        int threshold = 0;
        for (int level = 0; level < 100; level++) {
            schedule.put(threshold);
            threshold += 50 + level * 75;
        }
        return schedule;
    }

    /** MarketTabView indexes into this list, so it must never be empty. */
    private static JSONArray marketTabs() throws Exception {
        JSONArray tabs = new JSONArray();
        for (int i = 0; i < TAB_CATEGORIES.length; i++) {
            JSONObject tab = typed("MarketTab");
            tab.put("category", TAB_CATEGORIES[i]);
            tab.put("imagePath", "category" + TAB_CATEGORIES[i]);
            tabs.put(tab);
        }
        return tabs;
    }

    /** baseUrl is the image CDN; empty keeps the client on its 1770 bundled sprites. */
    private static JSONObject appConstants() throws Exception {
        JSONObject constants = typed("AppConstants");
        // Every String on the AppConstants hierarchy is dereferenced without a
        // null check somewhere in the UI, so none may be left unset.
        String[] strings = {
            "baseUrl", "defaultImagePath", "googleAnalyticsAccountId",
            "googleAnalyticsTrackingPrefix", "iapUrl",
            "appSpecificAppStoreUrlPostfix", "appSpecificAppStoreUrlPrefix",
            "areaImagePath", "characterImagePath", "colorButtonImagePath",
            "defaultAvatar", "defaultQuestPartImage", "fbApiKey",
            "fbConnectProxy", "fbPermissions", "invitationEmailBody",
            "invitationEmailSubject", "invitationTextBody",
            "itemCategoryImagePath", "itemImagePath", "itemPreviewImagePath",
            "itemThumbnailImagePath", "questThumbnailImagePath",
            "serverImagePathRoot", "tutorialProfileId"
        };
        for (int i = 0; i < strings.length; i++) {
            constants.put(strings[i], "");
        }
        // No tutorialData ships offline, and a half-started tutorial clamps
        // the playable area to a couple of tiles, which blocks placement.
        constants.put("isTutorialDisabled", true);
        constants.put("uiImagePaths", new JSONObject());
        constants.put("karmaRatingSchedule", new JSONArray());
        constants.put("mandatoryAvatarItemLocations", new JSONArray());
        return constants;
    }

    private static JSONObject loginInfo() throws Exception {
        JSONObject info = typed("LoginInfo");
        info.put("bonusCash", 0);
        info.put("dailyBonusCount", 0);
        info.put("dailyGiftSuggestion", new JSONObject());
        info.put("suggestsFertilizeAll", false);
        return info;
    }

    static final int BOARD_CELLS = 20;
    private static final int TILE_PIXELS = 120;
    private static final int GROUND_TILE_ID = 4511;   // wood plank floor
    private static final int WALL_TILE_ID = 4016;    // lit panel wall

    /**
     * Board.prepare() rebuilds the venue from three serialized strings rather
     * than from a cell list. Ground is "<width_px>;<height_px>;" followed by one
     * "<itemId>,<flags>" entry per tile, walking x-major; each wall is just a
     * ";"-separated run of "<id>,<id>" segments.
     */
    private static String serializedGround() {
        return BoardFormat.ground(BOARD_CELLS, GROUND_TILE_ID, State.get().groundOverrides);
    }

    private static String serializedWall() {
        return BoardFormat.wall(BOARD_CELLS, WALL_TILE_ID);
    }

    private static JSONObject board() throws Exception {
        JSONObject b = typed("Board");
        // Board.width/height are PIXELS, not cells: fillPathMapAndCellMap()
        // divides them by 120 to size the cell map, and allowedWidth()
        // compares them against pixel constants. Passing a cell count made
        // the board 0 cells wide -- no placement, no camera pan, and a null
        // cell array in setupDanceTileCells().
        b.put("width", BOARD_CELLS * BoardFormat.TILE_PIXELS);
        b.put("height", BOARD_CELLS * BoardFormat.TILE_PIXELS);
        b.put("musicGenre", State.get().musicGenre);
        b.put("hasLoaded", true);
        b.put("serializedGroundTiles", serializedGround());
        b.put("serializedWallx", serializedWall());
        b.put("serializedWallz", serializedWall());
        b.put("serializedCells", serializedCells());
        return b;
    }
}
