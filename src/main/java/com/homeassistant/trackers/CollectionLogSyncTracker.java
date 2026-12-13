package com.homeassistant.trackers;

import com.homeassistant.HomeassistantConfig;
import com.homeassistant.classes.Utils;
import com.homeassistant.trackers.events.HomeassistantEvents;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.EnumComposition;
import net.runelite.api.GameState;
import net.runelite.api.MenuAction;
import net.runelite.api.StructComposition;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.ScriptPreFired;
import net.runelite.api.events.VarbitChanged;
import net.runelite.api.events.WidgetClosed;
import net.runelite.api.events.WidgetLoaded;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.util.Text;

import javax.inject.Inject;
import javax.inject.Singleton;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Syncs the collection log through runelite.set_collection_log.
 *
 * RuneLite can only read the collection log while it is open. When it is opened, this tracker
 * opens the log's search, which draws every item: script 4100 then fires once per obtained item
 * with its id and quantity. The pages and their item lists come from the game cache.
 *
 * The totals at the top of the log are varps, so they are also sent when they change.
 */
@Slf4j
@Singleton
public class CollectionLogSyncTracker {
    private static final int SCRIPT_DRAW_ITEM = 4100;
    private static final int SCRIPT_SEARCH = 2240;
    private static final int TICKS_BEFORE_SEARCH = 2;
    private static final int QUIET_TICKS_BEFORE_SEND = 2;
    // The search draws all items at once; without any item by then, the search didn't run.
    private static final int MAX_TICKS_WITHOUT_ITEMS = 5;
    private static final int TOTALS_DELAY_TICKS = 3;
    private static final int REMINDER_DELAY_TICKS = 5;

    // Top-level tab -> enum of its page structs
    private static final Map<String, Integer> TAB_PAGE_ENUMS = new LinkedHashMap<>();
    static {
        TAB_PAGE_ENUMS.put("Bosses", 2103);
        TAB_PAGE_ENUMS.put("Raids", 2104);
        TAB_PAGE_ENUMS.put("Clues", 2105);
        TAB_PAGE_ENUMS.put("Minigames", 2106);
        TAB_PAGE_ENUMS.put("Other", 2107);
    }
    private static final int PARAM_PAGE_NAME = 689;
    private static final int PARAM_PAGE_ITEMS = 690;
    private static final int ENUM_ITEM_REPLACEMENTS = 3721;

    private static final String STORAGE_GROUP = "homeassistant_collectionlog";
    private static final String SYNCED_KEY = "synced";
    private static final String NEW_ITEM_PREFIX = "New item added to your collection log:";

    private final Client client;
    private final ClientThread clientThread;
    private final EventBus eventBus;
    private final HomeassistantConfig config;
    private final ConfigManager configManager;

    private final Map<Integer, Integer> obtained = new HashMap<>();
    private boolean capturing = false;
    private int lastItemTick = -1;
    private int captureStartTick = -1;
    private int searchInTicks = -1;
    private int totalsInTicks = -1;
    private int reminderInTicks = -1;
    private boolean syncedThisSession = false;
    private boolean newItemSinceSync = false;
    private Map<String, Object> lastTotals = null;

    @Inject
    public CollectionLogSyncTracker(Client client, ClientThread clientThread, EventBus eventBus,
                                    HomeassistantConfig config, ConfigManager configManager) {
        this.client = client;
        this.clientThread = clientThread;
        this.eventBus = eventBus;
        this.config = config;
        this.configManager = configManager;
    }

    @Subscribe
    public void onGameStateChanged(GameStateChanged event) {
        if (event.getGameState() == GameState.LOGGED_IN) {
            if (reminderInTicks < 0 && !syncedThisSession) {
                reminderInTicks = REMINDER_DELAY_TICKS;
            }
        } else if (event.getGameState() == GameState.LOGIN_SCREEN) {
            syncedThisSession = false;
            newItemSinceSync = false;
            lastTotals = null;
            searchInTicks = -1;
            reminderInTicks = -1;
            stopCapture();
        }
    }

    @Subscribe
    public void onConfigChanged(ConfigChanged event) {
        if (!HomeassistantConfig.CONFIG_GROUP.equals(event.getGroup())) return;
        if ("collection_log".equals(event.getKey()) && config.sendCollectionLog()
                && client.getGameState() == GameState.LOGGED_IN) {
            reminderInTicks = 1;
            totalsInTicks = 1;
        }
    }

    @Subscribe
    public void onWidgetLoaded(WidgetLoaded event) {
        if (event.getGroupId() != InterfaceID.COLLECTION || !config.sendCollectionLog()) return;
        if (!syncedThisSession || newItemSinceSync) {
            searchInTicks = TICKS_BEFORE_SEARCH;
        }
    }

    @Subscribe
    public void onWidgetClosed(WidgetClosed event) {
        if (event.getGroupId() != InterfaceID.COLLECTION) return;
        searchInTicks = -1;
        stopCapture();
    }

    @Subscribe
    public void onScriptPreFired(ScriptPreFired event) {
        if (!capturing || event.getScriptId() != SCRIPT_DRAW_ITEM || event.getScriptEvent() == null) return;

        Object[] args = event.getScriptEvent().getArguments();
        if (args == null || args.length < 3 || !(args[1] instanceof Integer) || !(args[2] instanceof Integer)) return;

        int itemId = (Integer) args[1];
        int quantity = (Integer) args[2];
        lastItemTick = client.getTickCount();
        if (itemId > 0 && quantity > 0) {
            obtained.put(itemId, quantity);
        }
    }

    @Subscribe
    public void onChatMessage(ChatMessage event) {
        if (event.getType() != ChatMessageType.GAMEMESSAGE) return;
        if (Text.removeTags(event.getMessage()).startsWith(NEW_ITEM_PREFIX)) {
            newItemSinceSync = true;
        }
    }

    @Subscribe
    public void onVarbitChanged(VarbitChanged event) {
        if (!config.sendCollectionLog() || event.getVarbitId() != -1) return;
        if ((event.getVarpId() == VarPlayerID.COLLECTION_COUNT || event.getVarpId() == VarPlayerID.COLLECTION_COUNT_MAX)
                && totalsInTicks < 0) {
            totalsInTicks = TOTALS_DELAY_TICKS;
        }
    }

    @Subscribe
    public void onGameTick(GameTick tick) {
        if (searchInTicks > 0 && --searchInTicks == 0) {
            searchInTicks = -1;
            clientThread.invokeLater(this::startSearch);
        }

        if (capturing && lastItemTick != -1 && client.getTickCount() >= lastItemTick + QUIET_TICKS_BEFORE_SEND) {
            finishSync();
        } else if (capturing && lastItemTick == -1 && client.getTickCount() >= captureStartTick + MAX_TICKS_WITHOUT_ITEMS) {
            log.debug("Collection log search drew no items, not syncing");
            stopCapture();
        }

        if (totalsInTicks > 0 && --totalsInTicks == 0) {
            totalsInTicks = -1;
            sendTotals();
        }

        if (reminderInTicks > 0 && --reminderInTicks == 0) {
            reminderInTicks = -1;
            remindIfNeverSynced();
        }
    }

    private void startSearch() {
        if (!config.sendCollectionLog() || client.getWidget(InterfaceID.Collection.INFINITY) == null) return;

        obtained.clear();
        lastItemTick = -1;
        captureStartTick = client.getTickCount();
        capturing = true;

        // Open the log's search, which draws every item and fires script 4100 for each obtained one.
        client.menuAction(-1, InterfaceID.Collection.SEARCH_TOGGLE, MenuAction.CC_OP, 1, -1, "Search", null);
        client.runScript(SCRIPT_SEARCH);
    }

    private void stopCapture() {
        capturing = false;
        lastItemTick = -1;
        obtained.clear();
    }

    private void finishSync() {
        capturing = false;
        lastItemTick = -1;
        String username = Utils.GetUserName(client);
        if (username == null || obtained.isEmpty()) {
            obtained.clear();
            return;
        }

        Map<Integer, Integer> replacements = itemReplacements();
        int pages = 0;
        for (Map.Entry<String, Integer> tab : TAB_PAGE_ENUMS.entrySet()) {
            List<Map<String, Object>> tabPages = buildPages(tab.getValue(), replacements);
            pages += tabPages.size();

            Map<String, Object> payload = totals();
            payload.put("username", username);
            payload.put("tab", tab.getKey());
            payload.put("pages", tabPages);
            payload.put("replace", true);
            eventBus.post(new HomeassistantEvents.SendEvent(payload, "set_collection_log"));
        }

        log.debug("Synced collection log: {} items obtained, {} pages", obtained.size(), pages);
        syncedThisSession = true;
        newItemSinceSync = false;
        configManager.setRSProfileConfiguration(STORAGE_GROUP, SYNCED_KEY, true);
        client.addChatMessage(ChatMessageType.GAMEMESSAGE, "",
                String.format("Home Assistant: collection log synced (%d items).", obtained.size()), null);
        obtained.clear();
    }

    private List<Map<String, Object>> buildPages(int pageEnumId, Map<Integer, Integer> replacements) {
        List<Map<String, Object>> pages = new ArrayList<>();
        for (int pageStructId : client.getEnum(pageEnumId).getIntVals()) {
            StructComposition pageStruct = client.getStructComposition(pageStructId);
            String name = pageStruct.getStringValue(PARAM_PAGE_NAME);
            if (name == null || name.isEmpty()) continue;

            List<Integer> itemIds = new ArrayList<>();
            List<Map<String, Object>> items = new ArrayList<>();
            for (int itemId : client.getEnum(pageStruct.getIntValue(PARAM_PAGE_ITEMS)).getIntVals()) {
                int id = replacements.getOrDefault(itemId, itemId);
                itemIds.add(id);

                Integer quantity = obtained.get(id);
                if (quantity != null) {
                    Map<String, Object> item = new HashMap<>();
                    item.put("id", id);
                    item.put("name", client.getItemDefinition(id).getName());
                    item.put("quantity", quantity);
                    items.add(item);
                }
            }

            Map<String, Object> page = new HashMap<>();
            page.put("name", name);
            page.put("items", items);
            page.put("item_ids", itemIds);
            pages.add(page);
        }
        return pages;
    }

    /**
     * Some items were given new ids to fix a duplication issue; enum 3721 maps old to new ids.
     */
    private Map<Integer, Integer> itemReplacements() {
        Map<Integer, Integer> replacements = new HashMap<>();
        EnumComposition replacementEnum = client.getEnum(ENUM_ITEM_REPLACEMENTS);
        int[] keys = replacementEnum.getKeys();
        int[] values = replacementEnum.getIntVals();
        for (int i = 0; i < keys.length && i < values.length; i++) {
            replacements.put(keys[i], values[i]);
        }
        return replacements;
    }

    /**
     * The totals at the top of the collection log. Left out until the game has sent them.
     */
    private Map<String, Object> totals() {
        Map<String, Object> totals = new HashMap<>();
        int count = client.getVarpValue(VarPlayerID.COLLECTION_COUNT);
        int max = client.getVarpValue(VarPlayerID.COLLECTION_COUNT_MAX);
        if (max > 0) {
            totals.put("obtained", count);
            totals.put("total", max);
        }
        return totals;
    }

    private void sendTotals() {
        if (!config.sendCollectionLog() || client.getGameState() != GameState.LOGGED_IN) return;
        String username = Utils.GetUserName(client);
        Map<String, Object> totals = totals();
        if (username == null || totals.isEmpty() || Objects.equals(lastTotals, totals)) return;
        lastTotals = totals;

        Map<String, Object> payload = new HashMap<>(totals);
        payload.put("username", username);
        eventBus.post(new HomeassistantEvents.SendEvent(payload, "set_collection_log"));
    }

    private void remindIfNeverSynced() {
        if (!config.sendCollectionLog() || client.getGameState() != GameState.LOGGED_IN) return;
        Boolean synced = configManager.getRSProfileConfiguration(STORAGE_GROUP, SYNCED_KEY, Boolean.class);
        if (Boolean.TRUE.equals(synced)) return;

        client.addChatMessage(ChatMessageType.GAMEMESSAGE, "",
                "Home Assistant: open your collection log once to sync it.", null);
    }
}
