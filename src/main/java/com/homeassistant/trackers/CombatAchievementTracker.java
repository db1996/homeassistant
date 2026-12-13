package com.homeassistant.trackers;

import com.homeassistant.HomeassistantConfig;
import com.homeassistant.classes.Utils;
import com.homeassistant.trackers.events.HomeassistantEvents;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.EnumComposition;
import net.runelite.api.GameState;
import net.runelite.api.StructComposition;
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
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Sends combat achievement points, progress per tier and the completed task names
 * through runelite.set_combat_achievements. On login, and when the points change.
 *
 * The task list comes from the game cache: one enum of task structs per tier
 * (the same data [proc,ca_tasks_total] uses), and script 4834 tells if a task is completed.
 */
@Slf4j
@Singleton
public class CombatAchievementTracker {
    private static final int LOGIN_DELAY_TICKS = 10;
    private static final int CHANGE_DELAY_TICKS = 3;

    private static final String[] TIERS = {"easy", "medium", "hard", "elite", "master", "grandmaster"};
    private static final int[] TIER_TASK_ENUMS = {3981, 3982, 3983, 3984, 3985, 3986};
    private static final int[] TIER_THRESHOLDS = {
            VarbitID.CA_THRESHOLD_EASY, VarbitID.CA_THRESHOLD_MEDIUM, VarbitID.CA_THRESHOLD_HARD,
            VarbitID.CA_THRESHOLD_ELITE, VarbitID.CA_THRESHOLD_MASTER, VarbitID.CA_THRESHOLD_GRANDMASTER
    };
    private static final int PARAM_TASK_ID = 1306;
    private static final int PARAM_TASK_NAME = 1308;
    private static final int SCRIPT_TASK_COMPLETED = 4834;

    private final Client client;
    private final EventBus eventBus;
    private final HomeassistantConfig config;

    private int syncInTicks = -1;
    private Map<String, Object> lastSent = null;

    @Inject
    public CombatAchievementTracker(Client client, EventBus eventBus, HomeassistantConfig config) {
        this.client = client;
        this.eventBus = eventBus;
        this.config = config;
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
        if (!config.sendCombatAchievements()) return;
        if (event.getVarbitId() == VarbitID.CA_POINTS && syncInTicks < 0) {
            syncInTicks = CHANGE_DELAY_TICKS;
        }
    }

    @Subscribe
    public void onConfigChanged(ConfigChanged event) {
        if (!HomeassistantConfig.CONFIG_GROUP.equals(event.getGroup())) return;
        if ("combat_achievements".equals(event.getKey()) && config.sendCombatAchievements()) {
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
        if (!config.sendCombatAchievements() || client.getGameState() != GameState.LOGGED_IN) return;
        String username = Utils.GetUserName(client);
        if (username == null) return;

        List<Map<String, Object>> tiers = new ArrayList<>();
        List<String> completedTasks = new ArrayList<>();

        for (int i = 0; i < TIERS.length; i++) {
            int completed = 0;
            int total = 0;
            EnumComposition tasks = client.getEnum(TIER_TASK_ENUMS[i]);
            for (int structId : tasks.getIntVals()) {
                StructComposition task = client.getStructComposition(structId);
                total++;
                client.runScript(SCRIPT_TASK_COMPLETED, task.getIntValue(PARAM_TASK_ID));
                if (client.getIntStack()[0] != 0) {
                    completed++;
                    completedTasks.add(task.getStringValue(PARAM_TASK_NAME));
                }
            }

            Map<String, Object> tier = new HashMap<>();
            tier.put("tier", TIERS[i]);
            tier.put("completed", completed);
            tier.put("total", total);
            int threshold = client.getVarbitValue(TIER_THRESHOLDS[i]);
            if (threshold > 0) {
                tier.put("points_required", threshold);
            }
            tiers.add(tier);
        }

        Map<String, Object> payload = new HashMap<>();
        payload.put("username", username);
        payload.put("points", client.getVarbitValue(VarbitID.CA_POINTS));
        payload.put("tiers", tiers);
        payload.put("completed_tasks", completedTasks);

        if (Objects.equals(lastSent, payload)) return;
        lastSent = payload;

        log.debug("Sending combat achievements: {} points, {} tasks", payload.get("points"), completedTasks.size());
        eventBus.post(new HomeassistantEvents.SendEvent(payload, "set_combat_achievements"));
    }
}
