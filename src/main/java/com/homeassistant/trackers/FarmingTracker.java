package com.homeassistant.trackers;

import java.time.Instant;
import java.util.*;

import com.homeassistant.HomeassistantConfig;

import com.homeassistant.classes.Utils;
import com.homeassistant.enums.PatchStatus;
import com.homeassistant.runelite.farming.*;
import com.homeassistant.trackers.events.HomeassistantEvents;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.*;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.client.Notifier;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.game.ItemManager;
import net.runelite.client.plugins.timetracking.TimeTrackingConfig;

import javax.inject.Inject;
import javax.inject.Singleton;

@Slf4j
@Singleton
public class FarmingTracker {

    private com.homeassistant.runelite.farming.FarmingTracker farmingTracker;
    private FarmingContractManager farmingContractManager;
    private final EventBus eventBus;
    private final Client client;
    private final HomeassistantConfig config;
    private final ConfigManager configManager;
    private final ItemManager itemManager;
    private final Notifier notifier;
    private static final List<Tab> IGNORE_TABS = List.of(
            Tab.TIME_OFFSET,
            Tab.SPECIAL,
            Tab.BIRD_HOUSE,
            Tab.OVERVIEW,
            Tab.CLOCK
    );

    // Same as the copied RuneLite FarmingTracker: tabs with patches inside and outside the Farming Guild.
    private static final int FARMING_GUILD_REGION_ID = 4922;
    private static final Set<Tab> FARMING_GUILD_EFFECTED_TABS = EnumSet.of(
            Tab.ALLOTMENT, Tab.FLOWER, Tab.HERB, Tab.TREE, Tab.FRUIT_TREE, Tab.BUSH, Tab.CACTUS
    );
    private int farmingTickOffset = 0;
    private int previousFarmingTickOffset = 0;

    private final Map<Tab, Long> farmingCompletionTimes = new EnumMap<>(Tab.class);
    private long farmingContractCompletionTime = -2L;
    private long previousFarmingContractCompletionTime = -2L;
    private String farmingContractStatus = null;
    private String previousFarmingContractStatus = null;

    private final Map<Tab, Long> previousFarmingCompletionTimes = new EnumMap<>(Tab.class);
    private boolean hasChecked = false;

    // Crop and per-location data per tab, and what was last sent, so a crop change is sent
    // even when the tab's completion time stays the same.
    private FarmingWorld farmingWorld;
    private Map<Tab, Set<FarmingPatch>> patchesByTab = null;
    private final Map<Tab, Map<String, Object>> patchDetails = new EnumMap<>(Tab.class);
    private final Map<Tab, Map<String, Object>> previousPatchDetails = new EnumMap<>(Tab.class);

    @Inject
    public FarmingTracker(
            EventBus eventBus,
            Client client,
            HomeassistantConfig config,
            ConfigManager configManager,
            ItemManager itemManager,
            Notifier notifier
    ) {
        this.eventBus = eventBus;
        this.client = client;
        this.config = config;
        this.configManager = configManager;
        this.itemManager = itemManager;
        this.notifier = notifier;
        reset();
    }

    @Subscribe
    public void onGameStateChanged(GameStateChanged gameStateChanged) {
        GameState gameState = gameStateChanged.getGameState();

        if (gameState != GameState.LOGGED_IN){
            return;
        }

        checkAll();
    }

    @Subscribe
    public void onConfigChanged(ConfigChanged event) {
        String group = event.getGroup();
        if (!group.equals(TimeTrackingConfig.CONFIG_GROUP) && !group.equals(HomeassistantConfig.CONFIG_GROUP)) {
            return;
        }

        checkAll();
    }

    @Subscribe
    public void onGameTick(GameTick event){
        if(!hasChecked && Utils.GetUserName(client) != null){
            hasChecked = true;
            checkAll();
        }
    }
    
    private void checkEntities(){
        List<Map<String, Object>> entities = new ArrayList<>();

        try {
            // Farming Patches
            if(config.farmingPatches()) {
                for (Tab tab : Tab.values()) {
                    boolean timeChanged = !Objects.equals(previousFarmingCompletionTimes.get(tab), farmingCompletionTimes.get(tab));
                    boolean detailsChanged = !Objects.equals(previousPatchDetails.get(tab), patchDetails.get(tab));
                    if (timeChanged || detailsChanged) {
                        if(IGNORE_TABS.contains(tab)){
                            continue;
                        }
                        String entityId = generateFarmingPatchEntityId(tab);
                        if (entityId == null) continue;

                        Map<String, Object> attributes = new HashMap<>();
                        attributes.put("entity_id", entityId);

                        long completionTime = farmingCompletionTimes.get(tab);
                        PatchStatus patchStatus = PatchStatus.READY;

                        if (completionTime > 0) {
                            patchStatus = PatchStatus.IN_PROGRESS;
                            attributes.put("completion_time", Instant.ofEpochSecond(completionTime).toString());
                        } else if (completionTime == -1) {
                            patchStatus = PatchStatus.NEVER_PLANTED;
                        }

                        attributes.put("status", patchStatus.getName());

                        Map<String, Object> details = patchDetails.get(tab);
                        if (details != null) {
                            attributes.putAll(details);
                        }

                        entities.add(attributes);
                        previousFarmingCompletionTimes.put(tab, farmingCompletionTimes.get(tab));
                        if (details != null) {
                            previousPatchDetails.put(tab, details);
                        }
                    }
                }
            }

            // Farming Contract
            if(config.farmingContract()) {
                if (previousFarmingContractCompletionTime != farmingContractCompletionTime
                        || !Objects.equals(previousFarmingContractStatus, farmingContractStatus)) {
                    String entityId = generateFarmingContractEntityId();
                    if (entityId != null) {

                        Map<String, Object> attributes = new HashMap<>();
                        attributes.put("entity_id", entityId);
                        attributes.put("status", PatchStatus.IN_PROGRESS.getName());
                        String contractName = farmingContractManager.getContractName();
                        Tab tab = farmingContractManager.getContractTab();
                        if (tab != null){
                            try {
                                attributes.put("patch_type", patchType(tab));
                                attributes.put("crop_type", contractName);
                                Produce contract = farmingContractManager.getContract();
                                if (contract != null && contract.getItemID() > 0) {
                                    attributes.put("crop_item_id", contract.getItemID());
                                }
                            }catch (NullPointerException e){
                                log.debug("Error getting contract name or tab: {}", e.getMessage());
                            }

                            log.info("Farming contract completion time: {}", farmingContractCompletionTime);
                            if (farmingContractCompletionTime > 0 && farmingContractCompletionTime != Long.MAX_VALUE) {
                                attributes.put("completion_time", Instant.ofEpochSecond(farmingContractCompletionTime).toString());
                            }
                            attributes.put("status", farmingContractStatus);

                            entities.add(attributes);
                            previousFarmingContractCompletionTime = farmingContractCompletionTime;
                            previousFarmingContractStatus = farmingContractStatus;
                        }
                    }
                }
            }
        } catch (Exception e){
            log.error(e.getMessage());
        }

        if(farmingTickOffset != previousFarmingTickOffset){
            Map<String, Object> farmingTickAttributes = new HashMap<>();
            farmingTickAttributes.put("entity_id", GenerateFarmingTickEntityId());
            farmingTickAttributes.put("farming_tick_offset", farmingTickOffset);

            entities.add(farmingTickAttributes);
        }

        resetPrevious();

        if(entities.isEmpty()){
            return;
        }

        eventBus.post(new HomeassistantEvents.UpdateEntities(entities));
    }


    private void checkAll() {
        if(Utils.GetUserName(client) == null){
            return;
        }

        resetPrevious();
        if(config.farmingPatches()) {
            farmingTracker.setIgnoreFarmingGuild(config.ignoreFarmingGuild());
            farmingTracker.loadCompletionTimes();
            for (Tab tab : Tab.values()) {
                if(IGNORE_TABS.contains(tab)){
                    continue;
                }
                farmingCompletionTimes.put(tab, farmingTracker.getCompletionTime(tab));
                if (config.farmingPatchDetails() && tab != Tab.BIG_COMPOST) {
                    patchDetails.put(tab, buildPatchDetails(tab));
                } else {
                    patchDetails.remove(tab);
                }
            }
        }

        if (config.farmingContract()) {
            farmingContractManager.loadContractFromConfig();
            farmingContractCompletionTime = farmingContractManager.getCompletionTime();
            farmingContractStatus = contractStatus(farmingContractCompletionTime);
        }

        if(config.farmingTickOffset()) {
            int offset = configManager.getRSProfileConfiguration(TimeTrackingConfig.CONFIG_GROUP, TimeTrackingConfig.FARM_TICK_OFFSET, int.class);
            offset = offset * -1;

            if (offset != farmingTickOffset) {
                farmingTickOffset = offset;
            }
        }

        checkEntities();
    }

    /**
     * The crop and the state of each patch location of one tab, as sent to Home Assistant.
     */
    private Map<String, Object> buildPatchDetails(Tab tab) {
        List<Map<String, Object>> locations = new ArrayList<>();
        Set<String> crops = new LinkedHashSet<>();
        int cropItemId = -1;

        for (FarmingPatch patch : getPatches(tab)) {
            PatchPrediction prediction = farmingTracker.predictPatch(patch);
            if (prediction == null || prediction.getProduce().getItemID() < 0) {
                continue; // never seen, or unknown state
            }
            Produce produce = prediction.getProduce();

            Map<String, Object> location = new LinkedHashMap<>();
            String name = patch.getRegion().getName();
            if (!patch.getName().isEmpty()) {
                name += " " + patch.getName();
            }
            location.put("name", name);

            if (produce == Produce.WEEDS || produce == Produce.SCARECROW) {
                location.put("state", "empty");
            } else {
                location.put("crop", produce.getName());
                location.put("item_id", produce.getItemID());
                location.put("state", prediction.getCropState().name().toLowerCase());
                // Only growth stages while growing; for a harvestable patch these count harvests instead.
                if (prediction.getCropState() == CropState.GROWING) {
                    location.put("stage", prediction.getStage());
                    location.put("stages", prediction.getStages());
                }
                if (prediction.getDoneEstimate() > 0) {
                    location.put("completion_time", Instant.ofEpochSecond(prediction.getDoneEstimate()).toString());
                }
                crops.add(produce.getName());
                if (cropItemId < 0) {
                    cropItemId = produce.getItemID();
                }
            }
            locations.add(location);
        }

        Map<String, Object> details = new LinkedHashMap<>();
        if (!crops.isEmpty()) {
            details.put("crop_type", String.join(", ", crops));
        }
        if (cropItemId > 0) {
            details.put("crop_item_id", cropItemId);
        }
        details.put("patches", locations);
        return details;
    }

    /**
     * The patches of one tab, without the Farming Guild ones when "Ignore Farming Guild" is on.
     * Anima patches get their own tab, as in the copied RuneLite FarmingTracker.
     */
    private List<FarmingPatch> getPatches(Tab tab) {
        if (patchesByTab == null) {
            patchesByTab = new EnumMap<>(Tab.class);
            for (Map.Entry<Tab, Set<FarmingPatch>> entry : farmingWorld.getTabs().entrySet()) {
                for (FarmingPatch patch : entry.getValue()) {
                    Tab patchTab = patch.getImplementation() == PatchImplementation.ANIMA ? Tab.ANIMA : entry.getKey();
                    patchesByTab.computeIfAbsent(patchTab, k -> new LinkedHashSet<>()).add(patch);
                }
            }
        }

        List<FarmingPatch> patches = new ArrayList<>();
        for (FarmingPatch patch : patchesByTab.getOrDefault(tab, Collections.emptySet())) {
            boolean guildPatch = patch.getRegion().getRegionID() == FARMING_GUILD_REGION_ID;
            if (config.ignoreFarmingGuild() && guildPatch && FARMING_GUILD_EFFECTED_TABS.contains(tab)) {
                continue;
            }
            patches.add(patch);
        }
        return patches;
    }

    public void reset(){
        TimeTrackingConfig timeTrackingConfig = configManager.getConfig(TimeTrackingConfig.class);
        farmingWorld = new FarmingWorld();
        patchesByTab = null;
        patchDetails.clear();
        previousPatchDetails.clear();

        CompostTracker compostTracker = new CompostTracker(
                this.client,
                farmingWorld,
                this.configManager
        );

        PaymentTracker paymentTracker = new PaymentTracker(
                this.client,
                this.configManager,
                farmingWorld
        );

        farmingTracker = new com.homeassistant.runelite.farming.FarmingTracker(
                this.client,
                this.itemManager,
                this.configManager,
                timeTrackingConfig,
                farmingWorld,
                this.notifier,
                compostTracker,
                paymentTracker
        );
        farmingTracker.setIgnoreFarmingGuild(config.ignoreFarmingGuild());

        farmingContractManager = new FarmingContractManager(
                this.client,
                this.itemManager,
                this.configManager,
                timeTrackingConfig,
                farmingWorld,
                farmingTracker
        );

        for (Tab tab : Tab.values()) {
            if(IGNORE_TABS.contains(tab)){
                continue;
            }
            farmingCompletionTimes.put(tab, -2L);
        }
        farmingContractCompletionTime = -2L;
        farmingTickOffset = 0;
        hasChecked = false;

        resetPrevious();
    }

    public void resetPrevious(){
        for (Tab tab : Tab.values()) {
            if(IGNORE_TABS.contains(tab)){
                continue;
            }
            previousFarmingCompletionTimes.put(tab, farmingCompletionTimes.get(tab));
            if (patchDetails.containsKey(tab)) {
                previousPatchDetails.put(tab, patchDetails.get(tab));
            }
        }
        previousFarmingContractCompletionTime = farmingContractCompletionTime;
        previousFarmingContractStatus = farmingContractStatus;
        previousFarmingTickOffset = farmingTickOffset;
    }



    private String generateFarmingPatchEntityId(Tab tab) {
        try {
            if(tab == Tab.BIG_COMPOST){
                return String.format("sensor.runelite_%s_compost_bin", Utils.GetUserName(client));
            }
            return String.format("sensor.runelite_%s_%s_patch", Utils.GetUserName(client), patchType(tab));
        }catch (NullPointerException e){
            log.error("Error generating entity id for {}: {}", tab.name(), e.getMessage());
            return null;
        }
    }

    /**
     * The contract's status. Without a completion time (Long.MAX_VALUE), RuneLite's contract summary
     * tells why: the contract crop is diseased or dead, another crop is in the patch, or it is empty.
     */
    private String contractStatus(long completionTime) {
        if (completionTime == 0) {
            return PatchStatus.READY.getName();
        }
        if (completionTime < 0) {
            return PatchStatus.NEVER_PLANTED.getName();
        }
        if (completionTime != Long.MAX_VALUE) {
            return PatchStatus.IN_PROGRESS.getName();
        }

        CropState cropState = farmingContractManager.getContractCropState();
        if (cropState == CropState.DISEASED) {
            return "diseased";
        }
        if (cropState == CropState.DEAD) {
            return "dead";
        }
        switch (farmingContractManager.getSummary()) {
            case OCCUPIED:
                return "occupied";
            case EMPTY:
                return "empty";
            default:
                return PatchStatus.OTHER.getName();
        }
    }

    /**
     * The integration's name for a patch type. RuneLite calls the crystal tree tab CRYSTAL.
     */
    private static String patchType(Tab tab) {
        if (tab == Tab.CRYSTAL) {
            return "crystal_tree";
        }
        return tab.name().toLowerCase();
    }

    private String generateFarmingContractEntityId() {
        try{
            return String.format("sensor.runelite_%s_farming_contract", Utils.GetUserName(client));
        }catch (NullPointerException e){
            log.error("Error generating entity id for farming contract: {}", e.getMessage());
            return null;
        }
    }

    private String GenerateFarmingTickEntityId() {
        try{
            return String.format("sensor.runelite_%s_farming_tick_offset", Utils.GetUserName(client));
        }catch (NullPointerException e){
            log.error("Error generating entity id for farming tick offset: {}", e.getMessage());
            return null;
        }
    }
}
