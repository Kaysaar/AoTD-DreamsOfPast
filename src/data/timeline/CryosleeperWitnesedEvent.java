package data.timeline;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.ui.Alignment;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import com.fs.starfarer.api.util.Misc;
import data.scripts.models.BaseFactionTimelineEvent;
import data.scripts.models.TimelineEventType;

import java.awt.*;

public class CryosleeperWitnesedEvent extends BaseFactionTimelineEvent {
    public static final String FLAG = "$aotd_timeline_cryosleeper_witnessed";

    public static void registerHistory() {
        ArrivalMilestone.CRYOSLEEPER.registerHistory();
    }

    @Override
    public boolean grantsXPOnOccurrence() {
        return false;
    }

    public String name;

    public CryosleeperWitnesedEvent(String starSystemName) {
        this.name = starSystemName;

    }
    @Override
    public String getID() {
        return super.getID();
    }
    @Override
    public String getTitleOfEvent() {
        return "Cryosleeper Arrival";
    }

    @Override
    public String getImagePath() {
        return Global.getSettings().getSpriteName("illustrations","cryosleeper_interior");
    }

    @Override
    public void createDetailedTooltipOnHover(TooltipMakerAPI tooltip) {
        super.createDetailedTooltipOnHover(tooltip);
        tooltip.addPara("The inhabitants of %s star system witnessed the arrival of an ancient Cryosleeper.", 5f, Color.ORANGE, name);
    }

    @Override
    public void createSmallNoteForEvent(TooltipMakerAPI tooltip) {
        tooltip.addPara("Cryosleeper has arrived in the " + name + " system.", Misc.getTextColor(), 0f).setAlignment(Alignment.MID);
    }

    @Override
    public int getPointsForGoal() {
        return 40;
    }

    @Override
    public TimelineEventType getEventType() {
        return TimelineEventType.RESEARCH_AND_EXPLORATION;
    }
}
