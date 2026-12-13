# Changelog

Changes to the Homeassistant RuneLite plugin, newest first. Also on the [docs site](https://db1996.github.io/homeassistant_runelite_docs/changelog/runelite-plugin.html).

A new version reaches you when its update to the [RuneLite Plugin Hub](https://github.com/runelite/plugin-hub) is merged. RuneLite installs it the next time it starts. From 2026.12.13 on, the plugin has a version number, shown in the Plugin Hub. Older releases had none, so they are named after the date their Plugin Hub pull request was merged.

Most features also need the [Home Assistant integration](https://github.com/db1996/homeassistant_runelite). The **Integration** line under a release names the [integration release](https://db1996.github.io/homeassistant_runelite_docs/changelog/integration.html) you need.

---

## 2026.12.13

Not released yet: waiting for review in [plugin-hub#20591](https://github.com/runelite/plugin-hub/pull/20591).

⚠️ **Update the integration first.** This version sends farming data that integrations older than [2026-12-12](https://db1996.github.io/homeassistant_runelite_docs/changelog/integration.html#v2026-12-12) reject, and a rejected update stops all entity updates from the plugin.

- New **Gem crab HP threshold event**, **HP threshold %** and **Gem crab can mine event** options.
- New **Miscellania** option, with **Miscellania coffer threshold** and **Miscellania approval threshold**: sends the coffer and approval when you visit the kingdom.
- Sends the anima patch.
- ⚠️ Removed the **Inventory** and **Equipment** options. The Plugin Hub doesn't allow plugins to export this much player information. The integration removes its inventory and equipment sensors in its [next release](https://db1996.github.io/homeassistant_runelite_docs/changelog/integration.html#next).

Farming:

- Sends the hops, grape, belladonna, calquat, celastrus and crystal tree patches. These were skipped before.
- Fixed: the crystal tree patch was sent to `crystal_patch` instead of `crystal_tree_patch`.
- New **Farming crops and locations** option (on by default): sends the crop growing per patch type, its icon, and each patch location with its crop, state and growth stage. A patch type is also sent again when only its crops change.
- The farming contract includes the crop's icon.

Account progress, each with its own option (off by default):

- **Quest list**: every quest with its state, and your quest points. On login and when a quest's progress changes.
- **Achievement diaries**: which tiers are complete. On login and when you complete a tier.
- **Combat achievements**: points, tasks done per tier, the points needed per tier, and the completed task names. On login and when your points change.
- **Collection log**: open the collection log once to sync it. The plugin reads the whole log through its search, and sends every page with the items you have. Until your first sync, the chat box reminds you after you log in. The totals are also sent whenever they change.

Fixes:

- The farming contract's status is `empty`, `occupied`, `diseased` or `dead` instead of `other`, and it is sent again when only the status changes.
- Patch locations only include `stage` and `stages` while growing. For a harvestable patch these counted harvests, not growth.
- Combat task events have the task name only: "A Slow Death" instead of " A Slow Death (1 point).".
- Sends your maximum hitpoints and prayer (`max_health`, `max_prayer`). Before, the health sensor always had `max_health: 0`.
- No longer sends `quest_points_total`; the value read was not the total quest points.

**Integration:** [2026-12-12](https://db1996.github.io/homeassistant_runelite_docs/changelog/integration.html#v2026-12-12) or later. `max_health` and `max_prayer` are stored from the [next integration release](https://db1996.github.io/homeassistant_runelite_docs/changelog/integration.html#next).

---

## 2026-10-05

[plugin-hub#17849](https://github.com/runelite/plugin-hub/pull/17849)

- New **Activity** option: sends which skill you are working on, read from your animation. Covers gathering and production skills, combat, firemaking, thieving and runecraft.

**Integration:** [2026-10-05](https://db1996.github.io/homeassistant_runelite_docs/changelog/integration.html#v2026-10-05).

---

## 2026-09-28

[plugin-hub#16876](https://github.com/runelite/plugin-hub/pull/16876)

- New **Inventory** and **Equipment** options.
- Fixed: quests finished long ago were reported as just completed.
- Fixed: updates were sent to `sensor.runelite_null_*` around login and logout.
- Fixed: the offline update was sometimes sent twice.

**Integration:** [2026-09-21-1](https://db1996.github.io/homeassistant_runelite_docs/changelog/integration.html#v2026-09-21).

---

## 2026-09-13

[plugin-hub#16513](https://github.com/runelite/plugin-hub/pull/16513)

- New **Quest progress** option: sends the quest you are working on, with your quest points and completion counts.
- New **Quest complete events** option. The event includes your quest points.

**Integration:** [2026-09-21-1](https://db1996.github.io/homeassistant_runelite_docs/changelog/integration.html#v2026-09-21).

---

## 2026-08-30

[plugin-hub#15739](https://github.com/runelite/plugin-hub/pull/15739). Thanks to @Pondake for both features.

- New **Slayer task** option. Needs RuneLite's own Slayer plugin.
- Sends an event when you are active again, with how long you were idle.

**Integration:** [2026.08.31-1](https://db1996.github.io/homeassistant_runelite_docs/changelog/integration.html#v2026-08-31).

---

## 2026-08-27

[plugin-hub#15545](https://github.com/runelite/plugin-hub/pull/15545)

- New **Skill XP** option: sends XP per skill as you gain it, instead of waiting for the hiscores.

**Integration:** [2026.08.26-1](https://db1996.github.io/homeassistant_runelite_docs/changelog/integration.html#v2026-08-26).

---

## 2026-04-14

[plugin-hub#11485](https://github.com/runelite/plugin-hub/pull/11485)

- New **Idle events** and **Idle delay (ticks)** options: an event when you have been idle for that many ticks.
- New **Watch VarBit ID** option: an event when one of the varbits you list changes.
- Pings Home Assistant every minute while you are logged in, so the online status turns offline when RuneLite closes.
- Fixed: usernames with dashes.
- Fixed: the aggression timer's area.

**Integration:** [2025.07.03](https://db1996.github.io/homeassistant_runelite_docs/changelog/integration.html#v2025-07-03).

---

## 2025-06-30

[plugin-hub#8312](https://github.com/runelite/plugin-hub/pull/8312)

- Rebuilt the plugin so each feature has its own tracker.
- New **Collection log events**, **Achievement diary events** and **Combat task events** options.
- New **Aggression timer** and **Skill boosts** options.
- New **Player online status** option.
- Checks the farming patches less often.

**Integration:** [2025.07.01](https://db1996.github.io/homeassistant_runelite_docs/changelog/integration.html#v2025-07-01) or later.

---

## 2025-06-28

[plugin-hub#8207](https://github.com/runelite/plugin-hub/pull/8207)

- New **Dailies** option.
- New player options: health, prayer, special attack, run energy, and poison and venom.
- Sends your online status and world.
- Each type of entity can be turned on or off. Player stats are off by default.
- The farming patches are one option instead of one per patch.
- Fixed: detecting the battlestaves daily.

**Integration:** [2025.06.03](https://db1996.github.io/homeassistant_runelite_docs/changelog/integration.html#v2025-06-01) or later.

---

## 2025-05-31

[plugin-hub#8091](https://github.com/runelite/plugin-hub/pull/8091)

- Small fixes.

---

## 2025-05-25

[plugin-hub#7765](https://github.com/runelite/plugin-hub/pull/7765)

First release on the Plugin Hub:

- Sends the farming patch, farming contract and bird house timers.
- Updates the farming tick offset.

**Integration:** [2025.05.18](https://db1996.github.io/homeassistant_runelite_docs/changelog/integration.html#v2025-05-18) or later.
