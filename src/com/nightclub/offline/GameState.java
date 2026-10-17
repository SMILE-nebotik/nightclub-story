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
        data.put("session", new JSONObject());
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
        user.put("cash", 100000);
        user.put("favorAmount", 500);
        user.put("experience", 0);
        user.put("displayExperience", 0);
        user.put("energy", 100);
        user.put("energyLastCheckpoint", now());
        user.put("maxMeter", 100);
        user.put("meterLeft", 100);
        user.put("meterLastCheckpoint", now());
        user.put("clientTime", now());
        user.put("tutorialState", 0);
        user.put("unlockedItemIds", new JSONArray());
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

    /**
     * The thousands digit of an item id encodes its market category, which is
     * how the original catalogue was laid out (1xxx seating, 2xxx ground decor,
     * and so on). Item.ITEM_CATEGORY_* supplies the constants.
     */
    private static int categoryOf(int id) {
        switch (id / 1000) {
            case 1: return 1;   // table / chair
            case 2: return 2;   // ground decoration
            case 3: return 3;   // wall decoration
            case 4: return 4;   // ground & wall tiles
            case 5: return 5;   // dance tile
            case 6: return 6;   // dj set
            case 7: return 7;   // stove / factory
            case 8: return 8;   // counter
            default: return 2;
        }
    }

    private static final int[] TAB_CATEGORIES = { 1, 2, 3, 4, 6, 7, 8 };

    /** Keyed by item id, as GameContext.items is a HashMap. */
    private static JSONObject items() throws Exception {
        JSONObject all = new JSONObject();
        for (int i = 0; i < Catalog.ITEM_IDS.length; i++) {
            int id = Catalog.ITEM_IDS[i];
            int category = categoryOf(id);
            JSONObject item = typed("Item");
            item.put("id", id);
            item.put("name", "Item " + id);
            item.put("namePlural", "Item " + id);
            item.put("helpText", "");
            item.put("imagePath", "item" + id + ".s8i");
            item.put("previewImagePath", "item" + id + ".s8i");
            item.put("category", category);
            item.put("subcategory", 0);
            item.put("width", 1);
            item.put("height", 1);
            item.put("cost", 50 + (id % 40) * 25);
            item.put("sellingPrice", 10 + (id % 40) * 5);
            item.put("income", 5 + (id % 12));
            item.put("experience", 1);
            item.put("minLevel", 1);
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

    private static final int DJ_SET_ID = 6005;

    /**
     * Cell.getDjSet() looks these up by Integer.toString(itemId). The venue
     * needs a live DJ set: UserInfo.readMeter() bails out without one, which
     * leaves the meter unset and crashes getMeter().
     */
    private static JSONObject djSets() throws Exception {
        JSONObject sets = new JSONObject();
        for (int i = 0; i < Catalog.ITEM_IDS.length; i++) {
            int id = Catalog.ITEM_IDS[i];
            if (categoryOf(id) != 6) {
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
        return "10,10," + DJ_SET_ID + ",0";
    }

    /** OnBoardExpansionDriveStar reads these nested keys without null checks. */
    private static JSONObject driveStarData() throws Exception {
        JSONObject expansion = new JSONObject();
        expansion.put("southTexture", "");
        expansion.put("eastTexture", "");
        expansion.put("width", 1);
        expansion.put("height", 1);

        JSONObject star = new JSONObject();
        star.put("onBoardExpansion", expansion);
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

    private static final int BOARD_CELLS = 20;
    private static final int TILE_PIXELS = 120;
    private static final int GROUND_TILE_ID = 4001;
    private static final int WALL_TILE_ID = 4002;

    /**
     * Board.prepare() rebuilds the venue from three serialized strings rather
     * than from a cell list. Ground is "<width_px>;<height_px>;" followed by one
     * "<itemId>,<flags>" entry per tile, walking x-major; each wall is just a
     * ";"-separated run of "<id>,<id>" segments.
     */
    private static String serializedGround() {
        StringBuilder out = new StringBuilder();
        out.append(BOARD_CELLS * TILE_PIXELS).append(';');
        out.append(BOARD_CELLS * TILE_PIXELS).append(';');
        for (int i = 0; i < BOARD_CELLS * BOARD_CELLS; i++) {
            out.append(GROUND_TILE_ID).append(",0;");
        }
        return out.toString();
    }

    private static String serializedWall() {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < BOARD_CELLS; i++) {
            if (i > 0) {
                out.append(';');
            }
            out.append(WALL_TILE_ID).append(',').append(WALL_TILE_ID);
        }
        return out.toString();
    }

    private static JSONObject board() throws Exception {
        JSONObject b = typed("Board");
        b.put("width", BOARD_CELLS);
        b.put("height", BOARD_CELLS);
        b.put("musicGenre", 0);
        b.put("hasLoaded", true);
        b.put("serializedGroundTiles", serializedGround());
        b.put("serializedWallx", serializedWall());
        b.put("serializedWallz", serializedWall());
        b.put("serializedCells", serializedCells());
        return b;
    }
}
