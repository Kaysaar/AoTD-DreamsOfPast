package data.timeline;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.ui.Alignment;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import com.fs.starfarer.api.util.Misc;
import data.scripts.models.BaseFactionTimelineEvent;
import data.scripts.models.TimelineEventType;

import java.awt.*;

public class ArkWitnessedEvent extends BaseFactionTimelineEvent {
    public static final String FLAG = "$aotd_timeline_ark_witnessed";

    public static void registerHistory() {
        ArrivalMilestone.ARK.registerHistory();
    }

    @Override
    public boolean grantsXPOnOccurrence() {
        return false;
    }

    public String name;

    public ArkWitnessedEvent(String starSystemName) {
        this.name = starSystemName;

    }
    @Override
    public String getID() {
        return super.getID();
    }
    @Override
    public String getTitleOfEvent() {
        return "Ark Arrival";
    }

    @Override
    public String getImagePath() {
        return Global.getSettings().getSpriteName("illustrations","freighters");
    }

    @Override
    public void createDetailedTooltipOnHover(TooltipMakerAPI tooltip) {
        super.createDetailedTooltipOnHover(tooltip);
        tooltip.addPara("The inhabitants of %s star system witnessed the arrival of the ancient Ark.", 5f, Color.ORANGE, name);
    }

    @Override
    public void createSmallNoteForEvent(TooltipMakerAPI tooltip) {
        tooltip.addPara("The Ark has arrived in the " + name + " system.", Misc.getTextColor(), 0f).setAlignment(Alignment.MID);
    }

    @Override
    public int getPointsForGoal() {
        return 100;
    }

    @Override
    public TimelineEventType getEventType() {
        return TimelineEventType.UNIQUE;
    }
}

