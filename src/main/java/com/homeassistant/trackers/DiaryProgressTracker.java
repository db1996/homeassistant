package com.homeassistant.trackers;

import com.homeassistant.HomeassistantConfig;
import com.homeassistant.classes.Utils;
import com.homeassistant.trackers.events.HomeassistantEvents;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.VarbitChanged;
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
 * Sends which achievement diary tiers are complete through runelite.set_achievement_diaries.
 * On login, and when one of the completion varbits changes.
 */
@Slf4j
@Singleton
public class DiaryProgressTracker {
    private static final int LOGIN_DELAY_TICKS = 10;
    private static final int CHANGE_DELAY_TICKS = 2;

    // Karamja easy, medium and hard: 0 = not started, 1 = started, 2 = tasks completed.
    private static final Set<Integer> KARAMJA_STAGED = Set.of(
            VarbitID.ATJUN_EASY_DONE, VarbitID.ATJUN_MED_DONE, VarbitID.ATJUN_HARD_DONE
    );

    // Area names as the integration expects them; tiers easy, medium, hard, elite.
    private static final Object[][] DIARIES = {
            {"Ardougne", VarbitID.ARDOUGNE_DIARY_EASY_COMPLETE, VarbitID.ARDOUGNE_DIARY_MEDIUM_COMPLETE, VarbitID.ARDOUGNE_DIARY_HARD_COMPLETE, VarbitID.ARDOUGNE_DIARY_ELITE_COMPLETE},
            {"Desert", VarbitID.DESERT_DIARY_EASY_COMPLETE, VarbitID.DESERT_DIARY_MEDIUM_COMPLETE, VarbitID.DESERT_DIARY_HARD_COMPLETE, VarbitID.DESERT_DIARY_ELITE_COMPLETE},
            {"Falador", VarbitID.FALADOR_DIARY_EASY_COMPLETE, VarbitID.FALADOR_DIARY_MEDIUM_COMPLETE, VarbitID.FALADOR_DIARY_HARD_COMPLETE, VarbitID.FALADOR_DIARY_ELITE_COMPLETE},
            {"Fremennik", VarbitID.FREMENNIK_DIARY_EASY_COMPLETE, VarbitID.FREMENNIK_DIARY_MEDIUM_COMPLETE, VarbitID.FREMENNIK_DIARY_HARD_COMPLETE, VarbitID.FREMENNIK_DIARY_ELITE_COMPLETE},
            {"Kandarin", VarbitID.KANDARIN_DIARY_EASY_COMPLETE, VarbitID.KANDARIN_DIARY_MEDIUM_COMPLETE, VarbitID.KANDARIN_DIARY_HARD_COMPLETE, VarbitID.KANDARIN_DIARY_ELITE_COMPLETE},
            {"Karamja", VarbitID.ATJUN_EASY_DONE, VarbitID.ATJUN_MED_DONE, VarbitID.ATJUN_HARD_DONE, VarbitID.KARAMJA_DIARY_ELITE_COMPLETE},
            {"Kourend & Kebos", VarbitID.KOUREND_DIARY_EASY_COMPLETE, VarbitID.KOUREND_DIARY_MEDIUM_COMPLETE, VarbitID.KOUREND_DIARY_HARD_COMPLETE, VarbitID.KOUREND_DIARY_ELITE_COMPLETE},
            {"Lumbridge & Draynor", VarbitID.LUMBRIDGE_DIARY_EASY_COMPLETE, VarbitID.LUMBRIDGE_DIARY_MEDIUM_COMPLETE, VarbitID.LUMBRIDGE_DIARY_HARD_COMPLETE, VarbitID.LUMBRIDGE_DIARY_ELITE_COMPLETE},
            {"Morytania", VarbitID.MORYTANIA_DIARY_EASY_COMPLETE, VarbitID.MORYTANIA_DIARY_MEDIUM_COMPLETE, VarbitID.MORYTANIA_DIARY_HARD_COMPLETE, VarbitID.MORYTANIA_DIARY_ELITE_COMPLETE},
            {"Varrock", VarbitID.VARROCK_DIARY_EASY_COMPLETE, VarbitID.VARROCK_DIARY_MEDIUM_COMPLETE, VarbitID.VARROCK_DIARY_HARD_COMPLETE, VarbitID.VARROCK_DIARY_ELITE_COMPLETE},
            {"Western Provinces", VarbitID.WESTERN_DIARY_EASY_COMPLETE, VarbitID.WESTERN_DIARY_MEDIUM_COMPLETE, VarbitID.WESTERN_DIARY_HARD_COMPLETE, VarbitID.WESTERN_DIARY_ELITE_COMPLETE},
            {"Wilderness", VarbitID.WILDERNESS_DIARY_EASY_COMPLETE, VarbitID.WILDERNESS_DIARY_MEDIUM_COMPLETE, VarbitID.WILDERNESS_DIARY_HARD_COMPLETE, VarbitID.WILDERNESS_DIARY_ELITE_COMPLETE},
    };
    private static final String[] TIERS = {"easy", "medium", "hard", "elite"};

    private final Client client;
    private final EventBus eventBus;
    private final HomeassistantConfig config;

    private final Set<Integer> diaryVarbits = new HashSet<>();
    private int syncInTicks = -1;
    private Map<String, Object> lastSent = null;

    @Inject
    public DiaryProgressTracker(Client client, EventBus eventBus, HomeassistantConfig config) {
        this.client = client;
        this.eventBus = eventBus;
        this.config = config;

        for (Object[] diary : DIARIES) {
            for (int i = 1; i < diary.length; i++) {
                diaryVarbits.add((Integer) diary[i]);
            }
        }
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
        if (!config.sendAchievementDiaries()) return;
        if (diaryVarbits.contains(event.getVarbitId()) && syncInTicks < 0) {
            syncInTicks = CHANGE_DELAY_TICKS;
        }
    }

    @Subscribe
    public void onConfigChanged(ConfigChanged event) {
        if (!HomeassistantConfig.CONFIG_GROUP.equals(event.getGroup())) return;
        if ("achievement_diaries".equals(event.getKey()) && config.sendAchievementDiaries()) {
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

    static boolean isComplete(int varbitId, int value) {
        return KARAMJA_STAGED.contains(varbitId) ? value > 1 : value > 0;
    }

    private void sync() {
        if (!config.sendAchievementDiaries() || client.getGameState() != GameState.LOGGED_IN) return;
        String username = Utils.GetUserName(client);
        if (username == null) return;

        List<Map<String, Object>> diaries = new ArrayList<>();
        for (Object[] diary : DIARIES) {
            for (int i = 0; i < TIERS.length; i++) {
                int varbitId = (Integer) diary[i + 1];
                Map<String, Object> entry = new HashMap<>();
                entry.put("area", diary[0]);
                entry.put("tier", TIERS[i]);
                entry.put("complete", isComplete(varbitId, client.getVarbitValue(varbitId)));
                diaries.add(entry);
            }
        }

        Map<String, Object> payload = new HashMap<>();
        payload.put("username", username);
        payload.put("diaries", diaries);

        if (Objects.equals(lastSent, payload)) return;
        lastSent = payload;

        log.debug("Sending achievement diaries");
        eventBus.post(new HomeassistantEvents.SendEvent(payload, "set_achievement_diaries"));
    }
}
