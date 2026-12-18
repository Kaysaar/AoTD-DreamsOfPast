package data.timeline;

import data.plugins.AodCryosleeperPLugin;
import data.scripts.timeline.TimelineEventManager;
import data.scripts.timeline.TimelineEventTrigger;
import data.scripts.timeline.TimelineScope;
import com.fs.starfarer.api.campaign.StarSystemAPI;
import data.scripts.models.BaseFactionTimelineEvent;

import java.util.function.Function;

public enum ArrivalMilestone {
    ARK(ArkWitnessedEvent.FLAG, ArkWitnessedEvent::new),
    CRYOSLEEPER(CryosleeperWitnesedEvent.FLAG, CryosleeperWitnesedEvent::new);

    private final String flag;
    private final Function<String, BaseFactionTimelineEvent> factory;

    private TimelineEventTrigger<String> trigger;

    ArrivalMilestone(String flag, Function<String, BaseFactionTimelineEvent> factory) {
        this.flag = flag;
        this.factory = factory;
    }

    public void registerHistory() {
        trigger = TimelineEventManager.getInstance().registerEvent("Cryo_but_better", TimelineScope.SYSTEM, flag, factory);
    }

    public void record(StarSystemAPI system) {
        if (this == ARK && AodCryosleeperPLugin.isBeforeTheirTime()) return;
        if (system != null) trigger.record(system.getName());
    }
}
