package data.demiurge;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.PlanetAPI;
import com.fs.starfarer.api.campaign.SectorAPI;
import com.fs.starfarer.api.campaign.SectorEntityToken;
import com.fs.starfarer.api.campaign.StarSystemAPI;
import com.fs.starfarer.api.impl.campaign.ids.Conditions;
import com.fs.starfarer.api.impl.campaign.ids.Factions;
import com.fs.starfarer.api.impl.campaign.ids.MemFlags;
import com.fs.starfarer.api.impl.campaign.ids.StarTypes;
import com.fs.starfarer.api.impl.campaign.ids.Tags;
import com.fs.starfarer.api.impl.campaign.procgen.Constellation;
import com.fs.starfarer.api.impl.campaign.procgen.NameGenData;
import com.fs.starfarer.api.impl.campaign.procgen.ProcgenUsedNames.NamePick;
import com.fs.starfarer.api.impl.campaign.procgen.StarAge;
import com.fs.starfarer.api.impl.campaign.procgen.StarSystemGenerator;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import com.fs.starfarer.api.util.Misc;
import data.kaysaar.aotd.hod.api.CustomOriginManager;
import data.kaysaar.aotd.hod.market.ColonyConditions;
import data.kaysaar.aotd.hod.world.SystemBody;
import data.kaysaar.aotd.hod.world.SystemBuilder;
import data.kaysaar.aotd.hod.world.SystemPlan;
import data.scripts.managers.AoTDFactionManager;
import data.scripts.models.CycleTimelineEvents;
import data.scripts.timelineevents.special.FirstColonyEstablishment;
import data.timeline.BeforeTheirTimeHistory;
import org.json.JSONObject;
import org.lwjgl.util.vector.Vector2f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Objects;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

public class BeforeTheirTime {
    public static final String ID = "aotd_hod_before_their_time";
    public static final String RESERVED_ARK = "$aotd_hod_reservedArk";

    public static final String DEPARTURE = "$aotd_dop_ark_departure";
    private static final String FAULT = "$aotd_dop_ark_cryo_fault";

    public static void recordHistory() {
        var sector = Global.getSector();
        var memory = sector.getMemoryWithoutUpdate();
        if (memory.getBoolean(DEPARTURE) && memory.getBoolean(FAULT)) return;
        var manager = AoTDFactionManager.getInstance();
        int founding = manager.getCycles().stream().flatMap(cycle -> cycle.getEventsDuringCycle().stream())
                .filter(event -> event instanceof FirstColonyEstablishment).mapToInt(event -> event.getCycle())
                .min().orElse(sector.getClock().getCycle());
        if (!memory.getBoolean(DEPARTURE)) {
            new BeforeTheirTimeHistory(DEPARTURE, "Last Departure", "The Ark carried the last evacuees out of a dying sector.",
                    "aotd_ark_restored", null).record(Math.max(1, founding - 100), 1, 1);
        }
        if (!memory.getBoolean(FAULT)) {
            new BeforeTheirTimeHistory(FAULT, "Unscheduled Awakening", "A fault in cryo control opened a few thousand berths.",
                    "aotd_ark", "A failing control bus sent the wake signal through the Ark. By the time the crew isolated it, a few thousand passengers were awake. They took the landing craft down to Rousing. The rest of the Ark slept on above them.")
                    .record(Math.max(1, founding - 1), 28, 12);
        }
        manager.getCycles().sort(Comparator.comparingInt(CycleTimelineEvents::getRecordedCycle));
    }

    public static void showDepartureLog(TooltipMakerAPI tooltip) {
        tooltip.addPara("The crew sealed the last berth as the docks went dark. The last line of the departure log flickers on the cracked display.", Misc.getTextColor(), 5f);
        tooltip.addPara("HOME S_CT_R // [34 42 24 34 33 / 43 15 13 44 34 42]", Misc.getHighlightColor(), 5f);
    }

    public void createTooltip(TooltipMakerAPI tooltip, JSONObject origin, SystemPlan plan) {
        tooltip.setTitleOrbitronLarge();
        tooltip.addTitle(origin.optString("name"));
        tooltip.addPara(origin.optString("description"), 12f);
    }

    public void prepareDraft(SystemPlan plan) {
        List<Vector2f> previous = List.of(plan.getStarPosition(0), plan.getStarPosition(1));
        float[] extent = {plan.starRadius(0), plan.starRadius(1)};
        for (SystemBody body : plan.bodies) {
            SystemBody planet = body.focusBody == null ? body : body.focusBody;
            float outer = plan.orbitDistance(planet) + body.planetRadius();
            if (body.focusBody != null) outer += plan.orbitDistance(body);
            extent[planet.orbitStar] = Math.max(extent[planet.orbitStar], outer);
        }
        Vector2f offset = Misc.getUnitVectorAtDegreeAngle(Misc.random.nextFloat() * 360f);
        float separation = extent[0] + 1500f + extent[1];
        float room = SystemPlan.distanceToMapEdge(0f, 0f) - extent[1] - separation;
        offset.scale(separation + Misc.random.nextFloat() * Math.min(StarSystemGenerator.STARTING_RADIUS_STAR_RANGE, Math.max(0f, room)));
        SystemBody companion = plan.getStarPlacement(1);
        companion.x = offset.x;
        companion.y = offset.y;
        plan.shiftStarOrbits(previous);
    }

    public Vector2f findHomeLocation(Vector2f core, float halfWidth, float halfHeight, Predicate<Vector2f> canPlace) {
        Constellation target = farthestConstellation(core);
        return SystemBuilder.gridLocation(target == null ? core : target.getLocation(), halfWidth, halfHeight, target == null,
                point -> canPlace.test(point) && canPlace.test(neighborLocation(point)));
    }

    private static Constellation farthestConstellation(Vector2f core) {
        return Global.getSector().getStarSystems().stream()
                .filter(system -> !system.hasTag(Tags.THEME_HIDDEN) && !system.hasTag(Tags.SYSTEM_CUT_OFF_FROM_HYPER)
                        && !Misc.isInAbyss(system.getLocation()))
                .map(StarSystemAPI::getConstellation).filter(Objects::nonNull).distinct()
                .filter(c -> !c.getSystems().isEmpty() && c.getNamePick() != null && c.getNamePick().nameWithRomanSuffixIfAny != null)
                .max(Comparator.comparingDouble(c -> Misc.getDistanceSq(core, c.getLocation())))
                .orElse(null);
    }

    private static void setLongWatchName(Constellation constellation) {
        String name = "The Long Watch";
        constellation.setNameOverride(name);
        constellation.setNamePick(new NamePick(new NameGenData(name, null), name, null));
    }

    public static void repairSave() {
        var memory = Global.getSector().getPlayerMemoryWithoutUpdate();
        if (!memory.contains(CustomOriginManager.ORIGIN_ID) && memory.getBoolean(RESERVED_ARK)) {
            memory.set(CustomOriginManager.ORIGIN_ID, ID);
        }
        for (StarSystemAPI system : Global.getSector().getStarSystems()) {
            Constellation constellation = system.getConstellation();
            if (constellation != null && constellation.getNamePick() == null && "The Long Watch".equals(constellation.getNameOverride())) {
                setLongWatchName(constellation);
            }
        }
    }

    private static Vector2f neighborLocation(Vector2f home) {
        return new Vector2f(home.x - Math.copySign(5f * Misc.getUnitsPerLightYear(), home.x), home.y);
    }

    public void finishHomeSystem(SystemPlan plan, StarSystemAPI home, Map<SystemBody, SectorEntityToken> created) {
        PlanetAPI colony = (PlanetAPI) created.get(plan.bodies.get(0));
        Constellation constellation = farthestConstellation(Misc.getCoreCenter());
        SectorAPI sector = Global.getSector();
        String name = "Vesper";
        for (int i = 2; sector.getStarSystem(name) != null; i++) name = "Vesper " + i;
        StarSystemAPI neighbor = sector.createStarSystem(name);
        try {
            neighbor.getLocation().set(neighborLocation(home.getLocation()));
            neighbor.setBackgroundTextureFilename(home.getBackgroundTextureFilename());
            neighbor.setAge(StarAge.AVERAGE);
            PlanetAPI star = neighbor.initStar(Misc.genUID(), StarTypes.YELLOW, 850f, 450f);
            PlanetAPI garden = neighbor.addPlanet(Misc.genUID(), star, "Viridia", "terran", 120f, 175f, 5000f, 210f);
            Misc.initConditionMarket(garden);
            ColonyConditions.applySelected(garden, Set.of(Conditions.HABITABLE, Conditions.FARMLAND_BOUNTIFUL, Conditions.ORGANICS_PLENTIFUL));
            neighbor.autogenerateHyperspaceJumpPoints(true, true, false);

            placeArk(home, colony);
            if (constellation == null) {
                constellation = new Constellation(Constellation.ConstellationType.NORMAL, StarAge.OLD);
                setLongWatchName(constellation);
            }
            constellation.getSystems().add(home);
            constellation.getSystems().add(neighbor);
            home.setConstellation(constellation);
            neighbor.setConstellation(constellation);
        } catch (RuntimeException e) {
            sector.removeStarSystem(neighbor);
            throw e;
        }
    }

    private static void placeArk(StarSystemAPI home, PlanetAPI colony) {
        SectorEntityToken ark = null;
        for (var location : Global.getSector().getAllLocations()) {
            for (SectorEntityToken entity : new ArrayList<>(location.getCustomEntities())) {
                if (!"ark".equals(entity.getCustomEntityType()) || entity.isExpired()) continue;
                if (ark == null) ark = entity;
                else location.removeEntity(entity);
            }
        }
        if (ark == null) {
            ark = home.addCustomEntity(Misc.genUID(), "Ark", "ark", Factions.PLAYER);
            ark.getMemoryWithoutUpdate().set(MemFlags.SALVAGE_SEED, Misc.random.nextLong());
            ark.getMemoryWithoutUpdate().set(MemFlags.SALVAGE_SPEC_ID_OVERRIDE, "ark");
        } else if (ark.getContainingLocation() != home) {
            ark.getContainingLocation().removeEntity(ark);
            home.addEntity(ark);
        }
        ark.setCircularOrbitPointingDown(colony, 90f, colony.getRadius() + 350f, 35f);
        ark.removeTag("aotd_cryosleeper");
        ark.getMemoryWithoutUpdate().unset("$hasDefenders");
        ark.getMemoryWithoutUpdate().set("$defenderFleetDefeated", true);
        ark.getMemoryWithoutUpdate().set("$aotd_hod_damagedArk", true);
    }
}
