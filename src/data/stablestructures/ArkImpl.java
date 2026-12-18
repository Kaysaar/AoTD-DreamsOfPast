package data.stablestructures;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.FactionAPI;
import com.fs.starfarer.api.campaign.SectorEntityToken;
import com.fs.starfarer.api.campaign.StarSystemAPI;
import com.fs.starfarer.api.campaign.econ.Industry;
import com.fs.starfarer.api.campaign.econ.MarketAPI;
import com.fs.starfarer.api.campaign.rules.MemoryAPI;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import com.fs.starfarer.api.util.Misc;
import data.kaysaar.aotd.tot.stablestructures.AoTDStableStructureImpl;
import data.plugins.AodCryosleeperPLugin;

public class ArkImpl extends AoTDStableStructureImpl {
    @Override
    public boolean isAvailableToBuild(StarSystemAPI systemAPI, FactionAPI factionAttemptingToBuildIt) {
        return false;
    }

    @Override
    public boolean showWhenUnavailable(StarSystemAPI systemAPI, FactionAPI factionAttemptingToBuildIt) {
        return false;
    }

    @Override
    public int getSystemStructureCapacityBonus() {
        return 1;
    }

    @Override
    public boolean canBeShutDown() {
        return false;
    }

    @Override
    public void apply() {
        CryosleeperMemorialEffects.apply(this);
    }

    @Override
    public void unapply() {
        CryosleeperMemorialEffects.unapply(this);
    }

    @Override
    public String getImageName() {
        if(getCurrentlyTiedEntity()!=null&&getCurrentlyTiedEntity().getCustomEntitySpec().getId().equals("ark")){
            return getCurrentlyTiedEntity().getCustomInteractionDialogImageVisual().getSpriteName();
        }
        return super.getImageName();
    }

    @Override
    public void createTooltipForEffectSection(TooltipMakerAPI tooltip, AoTDStableStructureTooltipMode mode) {
        SectorEntityToken entity = currentlyAssignedToken;
        if (entity != null && entity.getMemoryWithoutUpdate().getBoolean(CryosleeperStructureOptionProvider.MEMORIAL_FLAG)) {
            tooltip.addPara("This former cryogenic vessel is now a permanent Domain memorial.", 5f);
            new CryosleeperStructureOptionProvider().addMemorialEffects(tooltip, entity, 5f);
            return;
        }
        if (entity != null && entity.getMemoryWithoutUpdate().getBoolean("$depleted")) {
            tooltip.addPara("All cryogenic passenger reserves have been exhausted. The empty vessel may be preserved as a memorial or dismantled for materials.",
                    5f);
            return;
        }
        int targetSize = (int) AodCryosleeperPLugin.sizeArk;
        tooltip.addPara(
                "Enables construction of a Re-awakening Facility at a colony in this star system. " +
                        "Reviving its passengers can increase that colony's size to %s.",
                5f, Misc.getHighlightColor(), String.valueOf(targetSize)
        );

        if (entity == null || entity.isExpired()) {
            tooltip.addPara("Status: %s", 5f, Misc.getNegativeHighlightColor(), "Vessel no longer present");
            return;
        }

        MemoryAPI memory = entity.getMemoryWithoutUpdate();
        if (memory.getBoolean("$depleted")) {
            tooltip.addPara("Status: %s", 5f, Misc.getNegativeHighlightColor(), "Cryogenic passenger reserves depleted");
            return;
        }
        if (memory.getBoolean("$reawakening")) {
            tooltip.addPara("Status: %s", 5f, Misc.getPositiveHighlightColor(), "Re-awakening process underway");
            return;
        }
        if (memory.getBoolean("$inTransit")) {
            tooltip.addPara("Status: %s", 5f, Misc.getNegativeHighlightColor(), "In transit - re-awakening unavailable until arrival");
            return;
        }
        if (memory.getBoolean("$deploying")) {
            tooltip.addPara("Status: %s", 5f, Misc.getNegativeHighlightColor(), "Currently deploying - re-awakening unavailable");
            return;
        }
        if (memory.getBoolean("$aotd_hod_damagedArk")) {
            tooltip.addPara("The Ark must be repaired before its passengers can be awakened.", 5f);
            ArkRepairContract repairs = ArkRepairContract.getActive();
            if (repairs != null) {
                tooltip.addPara("Restoration materials delivered: %s", 5f, Misc.getHighlightColor(), repairs.percentDelivered() + "%");
            }
            return;
        }
        if (!memory.getBoolean("$defenderFleetDefeated")) {
            if (memory.getBoolean("$hasDefenders")) {
                tooltip.addPara("Status: %s", 5f, Misc.getNegativeHighlightColor(), "Automated defenses active - guardian fleet must be defeated");
            } else {
                tooltip.addPara("Status: %s", 5f, Misc.getNegativeHighlightColor(), "Defender clearance has not been confirmed");
            }
            return;
        }

        StarSystemAPI system = entity.getStarSystem();
        if (system == null) {
            tooltip.addPara("Status: %s", 5f, Misc.getNegativeHighlightColor(), "Vessel is not stationed in a star system");
            return;
        }

        boolean eligibleColony = false;
        boolean facilityUnderConstruction = false;
        for (MarketAPI market : Global.getSector().getEconomy().getMarkets(system)) {
            if (market.getFaction() == null || !market.getFaction().isPlayerFaction()
                    || market.getSize() >= targetSize) continue;

            eligibleColony = true;
            Industry facility = market.getIndustry("reawakening_facility");
            if (facility == null) continue;
            if (facility.isFunctional()) {
                tooltip.addPara("Status: %s", 5f, Misc.getPositiveHighlightColor(), "Ready for re-awakening at " + market.getName());
                return;
            }
            facilityUnderConstruction = true;
        }

        if (!eligibleColony) {
            tooltip.addPara("Status: %s", 5f, Misc.getNegativeHighlightColor(), "No eligible player colony below size " + targetSize + " in this system");
        } else if (facilityUnderConstruction) {
            tooltip.addPara("Status: %s", 5f, Misc.getGrayColor(), "Awaiting an operational Re-awakening Facility");
        } else {
            tooltip.addPara("Status: %s", 5f, Misc.getGrayColor(), "Defenses cleared - a Re-awakening Facility is required");
        }
    }
}
