package com.homeassistant;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;
import net.runelite.client.config.Range;
import net.runelite.client.config.Units;

@ConfigGroup("homeassistant")
public interface HomeassistantConfig extends Config
{
	String CONFIG_GROUP = "homeassistant";

	@ConfigSection(
			name = "Homeassistant",
			description = "Homeassistant connection settings",
			position = 100
	)
	String homeassistantSection = "Homeassistant";

	@ConfigSection(
			name = "Entities",
			description = "Select which entites you want to update in homeassistant",
			position = 200
	)
	String entitiesSection = "Entities";

	@ConfigSection(
			name = "Events",
			description = "Select which events you want to send to homeassistant",
			position = 300
	)
	String eventsSection = "Events";

	@ConfigSection(
			name = "Miscellaneous",
			description = "Some miscellaneous settings",
			position = 400
	)
	String miscellaneousSection = "Miscellaneous";

	@ConfigSection(
			name = "Debug",
			description = "Debug settings",
			position = 500
	)
	String DebugSection = "Debug";

	/*
		Homeassistant section
	 */

	@ConfigItem(
			keyName = "homeassistant_url",
			name = "Homeassistant Base URL",
			description = "example: http://homeassistant.local:8123",
			section = homeassistantSection,
			position = 101
	)
	default String homeassistantUrl()
	{
		return "";
	}

	@ConfigItem(
			keyName = "homeassistant_token",
			name = "Homeassistant Access token",
			description = "Your home assistant access token",
			section = homeassistantSection,
			position = 102
	)
	default String homeassistantToken()
	{
		return "";
	}

	@ConfigItem(
			keyName = "validate_token",
			name = "Validate Home Assistant Token",
			description = "Turn on to validate your homeassistant setup, will provide details in game messages. ",
			section = homeassistantSection,
			position = 103
	)
	default boolean validateToken()
	{
		return false;
	}

	/*
		Entities section
	 */

	@ConfigItem(
			keyName = "farmingpatches",
			name = "Farming patches",
			description = "Update farming patches entities",
			section = entitiesSection,
			position = 201
	)
	default boolean farmingPatches() {
		return true;
	}

	@ConfigItem(
			keyName = "farmingcontract",
			name = "Farming contract",
			description = "Update farming contract entity",
			section = entitiesSection,
			position = 202
	)
	default boolean farmingContract() {
		return true;
	}

	@ConfigItem(
			keyName = "birdhouses",
			name = "Bird houses",
			description = "Update birdhouse timer entities",
			section = entitiesSection,
			position = 203
	)
	default boolean birdHouses() {
		return true;
	}

	@ConfigItem(
			keyName = "dailies",
			name = "Dailies",
			description = "Update dailies entities (Battlestaves, sand etc)",
			section = entitiesSection,
			position = 203
	)
	default boolean dailies() {
		return true;
	}

	@ConfigItem(
			keyName = "player_online_status",
			name = "Player online status",
			description = "Update player online status, updates the status and world",
			section = entitiesSection,
			position = 204
	)
	default boolean playerOnlineStatus() {
		return false;
	}

	@ConfigItem(
			keyName = "player_health",
			name = "Player health",
			description = "Update player health, this can result in a lot of calls",
			section = entitiesSection,
			position = 205
	)
	default boolean playerHealth() {
		return false;
	}

	@ConfigItem(
			keyName = "player_prayer",
			name = "Player prayer",
			description = "Update player prayer, this can result in a lot of calls",
			section = entitiesSection,
			position = 206
	)
	default boolean playerPrayer() {
		return false;
	}

	@ConfigItem(
			keyName = "player_special_attack",
			name = "Player special attack %",
			description = "Update player special attack",
			section = entitiesSection,
			position = 207
	)
	default boolean playerSpecialAttack() {
		return false;
	}

	@ConfigItem(
			keyName = "player_run_energy",
			name = "Player run energy %",
			description = "Update player run energy, this can result in a lot of calls",
			section = entitiesSection,
			position = 208
	)
	default boolean playerRunEnergy() {
		return false;
	}

	@ConfigItem(
			keyName = "player_status_effects",
			name = "Player status effects",
			description = "Will update for poison and venom (more soon)",
			section = entitiesSection,
			position = 209
	)
	default boolean playerStatusEffects() {
		return false;
	}

	@ConfigItem(
			keyName = "aggression_timer",
			name = "Aggression timer",
			description = "Updates aggression timer updates to homeassistant, this includes status, if applicable time and ticks",
			section = entitiesSection,
			position = 210
	)
	default boolean aggressionTimer() {
		return false;
	}

	@ConfigItem(
			keyName = "skill_boosts",
			name = "Skill boosts",
			description = "Updates all skill boosts, this includes potions and debuffs",
			section = entitiesSection,
			position = 210
	)
	default boolean skillBoosts() {
		return false;
	}

	@ConfigItem(
			keyName = "slayer_task",
			name = "Slayer task",
			description = "Sends the current slayer task, counts and location. Requires RuneLite's own Slayer plugin to be enabled",
			section = entitiesSection,
			position = 212
	)
	default boolean sendSlayerTask() {
		return false;
	}

	@ConfigItem(
			keyName = "quest_progress",
			name = "Quest progress",
			description = "Sends the quest being worked on as its progress steps up, with quest points and completion counts",
			section = entitiesSection,
			position = 213
	)
	default boolean sendQuestProgress() {
		return false;
	}

	@ConfigItem(
			keyName = "skill_xp",
			name = "Skill XP",
			description = "Sends live XP per skill as it is gained, instead of waiting for the OSRS hiscores to catch up",
			section = entitiesSection,
			position = 211
	)
	default boolean skillXp() {
		return false;
	}

	@ConfigItem(
			keyName = "inventory",
			name = "Inventory",
			description = "Sends the items in your inventory and how many slots are free",
			section = entitiesSection,
			position = 214
	)
	default boolean sendInventory() {
		return false;
	}

	@ConfigItem(
			keyName = "equipment",
			name = "Equipment",
			description = "Sends the items you are wearing, per equipment slot",
			section = entitiesSection,
			position = 215
	)
	default boolean sendEquipment() {
		return false;
	}

	@ConfigItem(
			keyName = "activity",
			name = "Activity",
			description = "Sends which skill you are working on, read from your animation (mining, fishing, woodcutting, ...)",
			section = entitiesSection,
			position = 216
	)
	default boolean sendActivity() {
		return false;
	}

	@ConfigItem(
			keyName = "miscellania",
			name = "Miscellania",
			description = "Update the Miscellania coffer and approval entities. Values are read when you visit the kingdom",
			section = entitiesSection,
			position = 217
	)
	default boolean miscellania() {
		return true;
	}

	@Range(min = 0, max = 7_500_000)
	@ConfigItem(
			keyName = "miscellania_coffer_threshold",
			name = "Miscellania coffer threshold",
			description = "Coffer amount to warn at. 0 picks the optimal amount: 500k, or 750k after Royal Trouble",
			section = entitiesSection,
			position = 218
	)
	default int miscellaniaCofferThreshold() {
		return 0;
	}

	@Range(min = 25, max = 100)
	@Units(Units.PERCENT)
	@ConfigItem(
			keyName = "miscellania_approval_threshold",
			name = "Miscellania approval threshold",
			description = "Approval percentage to warn at",
			section = entitiesSection,
			position = 219
	)
	default int miscellaniaApprovalThreshold() {
		return 75;
	}

	@ConfigItem(
			keyName = "farming_patch_details",
			name = "Farming crops and locations",
			description = "With Farming patches on, also sends the crop growing and the state of each patch location",
			section = entitiesSection,
			position = 220
	)
	default boolean farmingPatchDetails() {
		return true;
	}

	@ConfigItem(
			keyName = "quest_list",
			name = "Quest list",
			description = "Sends every quest with its state, and your quest points. On login and when a quest changes",
			section = entitiesSection,
			position = 221
	)
	default boolean sendQuestList() {
		return false;
	}

	@ConfigItem(
			keyName = "achievement_diaries",
			name = "Achievement diaries",
			description = "Sends which achievement diary tiers are complete. On login and when a diary changes",
			section = entitiesSection,
			position = 222
	)
	default boolean sendAchievementDiaries() {
		return false;
	}

	@ConfigItem(
			keyName = "combat_achievements",
			name = "Combat achievements",
			description = "Sends your combat achievement points, progress per tier and completed tasks. On login and when you complete a task",
			section = entitiesSection,
			position = 223
	)
	default boolean sendCombatAchievements() {
		return false;
	}

	@ConfigItem(
			keyName = "collection_log",
			name = "Collection log",
			description = "Sends your collection log when you open it in game. Open the collection log once to sync it",
			section = entitiesSection,
			position = 224
	)
	default boolean sendCollectionLog() {
		return false;
	}

	@ConfigItem(
			keyName = "collection_log_info",
			name = "Open the collection log once to sync it",
			description = "RuneLite can only read your collection log while it is open. Open it in game once to sync it, and again after new items to update them",
			section = entitiesSection,
			position = 225
	)
	default void collectionLogInfo() {}

	/*
		Events section
	 */

	@ConfigItem(
			keyName = "send_collection_log_events",
			name = "Collection log events",
			description = "Sends events when receiving a collection log",
			section = eventsSection,
			position = 301
	)
	default boolean sendCollectionLogEvents() {
		return true;
	}

	@ConfigItem(
			keyName = "send_combat_task_events",
			name = "Combat task events",
			description = "Sends events when receiving completing a combat task",
			section = eventsSection,
			position = 302
	)
	default boolean sendCombatTaskEvents() {
		return true;
	}

	@ConfigItem(
			keyName = "send_diary_events",
			name = "Achievement diary events",
			description = "Sends events when completing an achievement diary",
			section = eventsSection,
			position = 303
	)
	default boolean sendDiaryEvents() {
		return true;
	}

	@ConfigItem(
			keyName = "send_quest_complete_events",
			name = "Quest complete events",
			description = "Sends an event when a quest is completed",
			section = eventsSection,
			position = 304
	)
	default boolean sendQuestCompleteEvents() {
		return false;
	}

	@ConfigItem(
			keyName = "send_gem_crab_hp_threshold_events",
			name = "Gem crab HP threshold event",
			description = "Sends an event when the gem crab's HP drops below the threshold",
			section = eventsSection,
			position = 305
	)
	default boolean sendGemCrabHpThresholdEvents() {
		return false;
	}

	@Range(min = 1, max = 100)
	@Units(Units.PERCENT)
	@ConfigItem(
			keyName = "gem_crab_hp_threshold",
			name = "HP threshold %",
			description = "The gem crab HP percentage at which the threshold event is sent",
			section = eventsSection,
			position = 306
	)
	default int gemCrabHpThreshold() {
		return 5;
	}

	@ConfigItem(
			keyName = "send_gem_crab_can_mine_events",
			name = "Gem crab can mine event",
			description = "Sends an event when the gem crab can be mined",
			section = eventsSection,
			position = 307
	)
	default boolean sendGemCrabCanMineEvents() {
		return false;
	}

	@ConfigItem(
			keyName = "send_idle_events",
			name = "Idle events",
			description = "Sends events when you go idle",
			section = eventsSection,
			position = 308
	)
	default boolean sendIdleEvents() {
		return true;
	}
	@ConfigItem(
			keyName = "idle_tick_delay",
			name = "Idle delay (ticks)",
			description = "Updates once you've been idle for x ticks",
			section = eventsSection,
			position = 309
	)
	default int idleTickDelay() {
		return 50;
	}

	@ConfigItem(
			keyName = "varbit_ids_event",
			name = "Watch VarBit ID",
			description = "Send event when Varbit ID changes, comma seperated numbers",
			section = eventsSection,
			position = 310
	)
	default String varbitIdsEvent()
	{
		return "";
	}

	@ConfigItem(
			keyName = "varbit_ids_event_info",
			name = "You can find the Varbit ID's in the runelite docs",
			description = "https://github.com/runelite/runelite/blob/master/runelite-api/src/main/java/net/runelite/api/gameval/VarbitID.java",
			section = eventsSection,
			position = 311
	)
	default void varbitInfo() {}


	/*
		Miscellaneous section
	 */

	@ConfigItem(
			keyName = "ignorefarmingguild",
			name = "Ignore Farming Guild",
			description = "Ignore patches in the farming guild when determining the next update.",
			section = miscellaneousSection,
			position = 401
	)
	default boolean ignoreFarmingGuild() {
		return true;
	}

	@ConfigItem(
			keyName = "farming_tick_offset",
			name = "Farming tick offset",
			description = "Tick offsets are account specific, this will automatically update it in homeassistant.",
			section = miscellaneousSection,
			position = 402
	)
	default boolean farmingTickOffset() {
		return true;
	}

	@ConfigItem(
			keyName = "aggression_timer_delay",
			name = "Aggression timer delay (ticks)",
			description = "Only updates the aggression timer every x ticks.",
			section = miscellaneousSection,
			position = 403
	)
	default int aggressionTimerDelay() {
		return 50;
	}

	@ConfigItem(
			keyName = "global_update_throttle",
			name = "Global tick throttle",
			description = "Only updates homeassistant every x ticks. 0 for every tick",
			section = miscellaneousSection,
			position = 404
	)
	default int globalUpdateThrottle() {
		return 0;
	}

	/*
		Debug section
	 */

	@ConfigItem(
			keyName = "test_collection_log_event",
			name = "Test clog event",
			description = "Sends a test collection log request to your homeassistant",
			section = DebugSection,
			position = 501
	)
	default boolean testCollectionLogEvent() {
		return false;
	}

	@ConfigItem(
			keyName = "test_combat_task_event",
			name = "Test combat task event",
			description = "Sends a test combat task request to your homeassistant",
			section = DebugSection,
			position = 502
	)
	default boolean testCombatTaskEvent() {
		return false;
	}

	@ConfigItem(
			keyName = "test_diary_event",
			name = "Test achievement diary event",
			description = "Sends a test diary completion request to your homeassistant",
			section = DebugSection,
			position = 503
	)
	default boolean testDiaryEvent() {
		return false;
	}

	@ConfigItem(
			keyName = "test_quest_complete_event",
			name = "Test quest complete event",
			description = "Sends a test quest complete event to your homeassistant",
			section = DebugSection,
			position = 504
	)
	default boolean testQuestCompleteEvent() {
		return false;
	}

	@ConfigItem(
			keyName = "test_gem_crab_hp_threshold_event",
			name = "Test gem crab HP threshold event",
			description = "Sends a test gem crab HP threshold event to your homeassistant",
			section = DebugSection,
			position = 505
	)
	default boolean testGemCrabHpThresholdEvent() {
		return false;
	}

	@ConfigItem(
			keyName = "test_gem_crab_can_mine_event",
			name = "Test gem crab can mine event",
			description = "Sends a test gem crab can mine event to your homeassistant",
			section = DebugSection,
			position = 506
	)
	default boolean testGemCrabCanMineEvent() {
		return false;
	}

	@ConfigItem(
			keyName = "aggression_area",
			name = "Show aggression area and timer",
			description = "Shows edge tiles of the 2 aggression squares",
			section = DebugSection,
			position = 507
	)
	default boolean aggressionShowArea() {
		return false;
	}

}
