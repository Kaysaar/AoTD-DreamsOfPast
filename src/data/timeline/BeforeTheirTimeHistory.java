package data.timeline;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import data.demiurge.BeforeTheirTime;
import data.scripts.managers.AoTDFactionManager;
import data.scripts.models.BaseCustomTimelineEvent;
import data.scripts.models.TimelineEventType;

public class BeforeTheirTimeHistory extends BaseCustomTimelineEvent {
    public BeforeTheirTimeHistory(String id, String title, String note, String artwork, String description) {
        super(id, title, note, Global.getSettings().getSpriteName("illustrations", artwork), TimelineEventType.UNIQUE, description);
    }

    public void record(int cycle, int day, int month) {
        setDate(cycle, day, month);
        AoTDFactionManager.getInstance().getCycle(cycle).addNewEvent(this);
        Global.getSector().getMemoryWithoutUpdate().set(getID(), true);
    }

    @Override
    public void createDetailedTooltipOnHover(TooltipMakerAPI tooltip) {
        if (BeforeTheirTime.DEPARTURE.equals(getID())) {
            BeforeTheirTime.showDepartureLog(tooltip);
        } else {
            super.createDetailedTooltipOnHover(tooltip);
        }
    }

    @Override
    public int getPointsForGoal() {
        return 0;
    }
}
