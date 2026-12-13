package com.homeassistant.trackers;

import com.homeassistant.HomeassistantConfig;
import com.homeassistant.classes.Utils;
import com.homeassistant.runelite.quest.QuestVarPlayer;
import com.homeassistant.runelite.quest.QuestVarbits;
import com.homeassistant.trackers.events.HomeassistantEvents;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Quest;
import net.runelite.api.QuestState;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.VarbitChanged;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;

import javax.inject.Inject;
import javax.inject.Singleton;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Sends every quest with its state, and the quest points, through runelite.set_quests.
 * On login, and a few ticks after any quest's progress changes.
 */
@Slf4j
@Singleton
public class QuestListTracker {
    private static final int LOGIN_DELAY_TICKS = 10; // let the quest varbits arrive first
    private static final int CHANGE_DELAY_TICKS = 3;

    private final Client client;
    private final EventBus eventBus;
    private final HomeassistantConfig config;

    private final Set<Integer> questVarbits = new HashSet<>();
    private final Set<Integer> questVarps = new HashSet<>();

    private int syncInTicks = -1;
    private Map<String, Object> lastSent = null;

    @Inject
    public QuestListTracker(Client client, EventBus eventBus, HomeassistantConfig config) {
        this.client = client;
        this.eventBus = eventBus;
        this.config = config;

        for (QuestVarbits varbit : QuestVarbits.values()) {
            questVarbits.add(varbit.getId());
        }
        for (QuestVarPlayer varp : QuestVarPlayer.values()) {
            questVarps.add(varp.getId());
        }
        questVarbits.add(VarbitID.QUESTS_COMPLETED_COUNT);
        questVarps.add(VarPlayerID.QP);
    }

    @Subscribe
    public void onGameStateChanged(GameStateChanged event) {
        if (event.getGameState() == GameState.LOGGED_IN) {
            syncInTicks = LOGIN_DELAY_TICKS;
        } else if (event.getGameState() == GameState.LOGIN_SCREEN) {
            syncInTicks = -1;
            lastSent = null;
        }
    }

    @Subscribe
    public void onVarbitChanged(VarbitChanged event) {
        if (!config.sendQuestList()) return;

        boolean questVar = event.getVarbitId() != -1
                ? questVarbits.contains(event.getVarbitId())
                : questVarps.contains(event.getVarpId());
        if (questVar && syncInTicks < 0) {
            syncInTicks = CHANGE_DELAY_TICKS;
        }
    }

    @Subscribe
    public void onConfigChanged(ConfigChanged event) {
        if (!HomeassistantConfig.CONFIG_GROUP.equals(event.getGroup())) return;
        if ("quest_list".equals(event.getKey()) && config.sendQuestList()) {
            lastSent = null;
            syncInTicks = 1;
        }
    }

    @Subscribe
    public void onGameTick(GameTick tick) {
        if (syncInTicks < 0 || --syncInTicks > 0) return;
        syncInTicks = -1;
        sync();
    }

    private void sync() {
        if (!config.sendQuestList() || client.getGameState() != GameState.LOGGED_IN) return;
        String username = Utils.GetUserName(client);
        if (username == null) return;

        List<Map<String, Object>> quests = new ArrayList<>();
        for (Quest quest : Quest.values()) {
            QuestState state = quest.getState(client);
            if (state == null) continue;

            Map<String, Object> entry = new HashMap<>();
            entry.put("name", quest.getName());
            entry.put("state", state.name());
            quests.add(entry);
        }

        Map<String, Object> payload = new HashMap<>();
        payload.put("username", username);
        payload.put("quest_points", client.getVarpValue(VarPlayerID.QP));
        payload.put("quests", quests);
        payload.put("replace", true);

        if (Objects.equals(lastSent, payload)) return;
        lastSent = payload;

        log.debug("Sending {} quests, {} quest points", quests.size(), payload.get("quest_points"));
        eventBus.post(new HomeassistantEvents.SendEvent(payload, "set_quests"));
    }
}
