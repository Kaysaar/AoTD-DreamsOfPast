package data.stablestructures;

import ashlib.data.plugins.misc.AshMisc;
import ashlib.data.plugins.ui.models.BasePopUpDialog;
import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.SectorEntityToken;
import com.fs.starfarer.api.campaign.StarSystemAPI;
import com.fs.starfarer.api.campaign.econ.MarketAPI;
import com.fs.starfarer.api.impl.campaign.ids.Commodities;
import com.fs.starfarer.api.impl.campaign.ids.Submarkets;
import com.fs.starfarer.api.ui.Alignment;
import com.fs.starfarer.api.ui.ButtonAPI;
import com.fs.starfarer.api.ui.CustomPanelAPI;
import com.fs.starfarer.api.ui.CutStyle;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import com.fs.starfarer.api.util.Misc;
import com.fs.starfarer.api.util.Pair;
import data.kaysaar.aotd.tot.scripts.commoditydata.AoTDCommodityOnMarket;
import data.kaysaar.aotd.tot.stablestructures.AoTDStableStructureImpl;
import data.kaysaar.aotd.tot.stablestructures.BaseStableStructureOptionProvider;
import data.kaysaar.aotd.tot.ui.commoditypanel.AoTDCommodityShortPanelCombined;
import data.kaysaar.aotd.tot.ui.starsystems.stuctures.widget.StableStructureWidget;
import org.lwjgl.input.Keyboard;

import java.awt.Color;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;


public class CryosleeperStructureOptionProvider extends BaseStableStructureOptionProvider {
    public static final Object REPAIR = new Object();
    public static final Object MEMORIAL = new Object();
    public static final Object SCRAP = new Object();
    public static final String MEMORIAL_FLAG = "$aotd_cryosleeper_memorial";
    public static final String SCRAPPED_FLAG = "$aotd_cryosleeper_scrapped";

    public static final float SCRAP_DURATION_DAYS = 1825f;
    public static final int SCRAP_DURATION_CYCLES = 5;

    public static final float DIALOG_WIDTH = 680f;
    public static final float MEMORIAL_DIALOG_HEIGHT = 330;
    public static final float SCRAP_DIALOG_HEIGHT = 360f;

    public static final int ARK_METALS = 18000;
    public static final int ARK_RARE_METALS = 2500;
    public static final int ARK_SPACEFRAMES = 450;
    public static final int ARK_HEAVY_MACHINERY = 1800;
    public static final int ARK_SUPPLIES = 17000;

    public static final int CRYOSLEEPER_METALS = 5000;
    public static final int CRYOSLEEPER_RARE_METALS = 600;
    public static final int CRYOSLEEPER_SPACEFRAMES = 400;
    public static final int CRYOSLEEPER_HEAVY_MACHINERY = 700;
    public static final int CRYOSLEEPER_SUPPLIES = 7500;

    public static final String SPACEFRAME_MODULES = "aotd_spaceframe_modules";

    public boolean isCryosleeper(SectorEntityToken entity) {
        if (entity == null || entity.isExpired()) return false;
        String type = entity.getCustomEntityType();
        return "ark".equals(type) || "derelict_cryosleeper".equals(type) || "parked_cryosleeper".equals(type);
    }

    public boolean canResolve(SectorEntityToken entity) {
        return isCryosleeper(entity) && entity.getFaction() != null && entity.getFaction().isPlayerFaction()
                && entity.getStarSystem() != null
                && entity.getMemoryWithoutUpdate().getBoolean("$depleted")
                && !entity.getMemoryWithoutUpdate().getBoolean("$reawakening")
                && !entity.getMemoryWithoutUpdate().getBoolean("$inTransit")
                && !entity.getMemoryWithoutUpdate().getBoolean("$deploying")
                && !entity.getMemoryWithoutUpdate().getBoolean(MEMORIAL_FLAG)
                && !entity.getMemoryWithoutUpdate().getBoolean(SCRAPPED_FLAG);
    }

    public MarketAPI getStorageMarket(SectorEntityToken entity) {
        if (entity == null || entity.getStarSystem() == null) return null;
        for (MarketAPI market : Global.getSector().getEconomy().getMarkets(entity.getStarSystem())) {
            if (market.getFaction() != null && market.getFaction().isPlayerFaction()
                    && market.hasSubmarket(Submarkets.SUBMARKET_STORAGE)) return market;
        }
        return null;
    }

    public MarketAPI getProductionMarket(SectorEntityToken entity) {
        MarketAPI storage = getStorageMarket(entity);
        if (storage != null) return storage;
        if (entity == null || entity.getStarSystem() == null) return null;
        for (MarketAPI market : Global.getSector().getEconomy().getMarkets(entity.getStarSystem())) {
            if (market.getFaction() != null && market.getFaction().isPlayerFaction()) return market;
        }
        return null;
    }

    public void clearParkedCryosleeperCondition(SectorEntityToken entity) {
        if (!"parked_cryosleeper".equals(entity.getCustomEntityType())) return;
        StarSystemAPI system = entity.getStarSystem();
        if (system == null) return;
        for (SectorEntityToken other : system.getAllEntities()) {
            if (other == entity || other.isExpired()) continue;
            if ("parked_cryosleeper".equals(other.getCustomEntityType())
                    && !other.getMemoryWithoutUpdate().getBoolean(MEMORIAL_FLAG)
                    && !other.getMemoryWithoutUpdate().getBoolean("$depleted")) return;
        }
        for (MarketAPI market : Global.getSector().getEconomy().getMarkets(system)) {
            if (market.hasCondition("cryo_in_system")) market.removeCondition("cryo_in_system");
        }
    }

    public LinkedHashMap<String, Integer> getMonthlyProduction(SectorEntityToken entity) {
        boolean ark = "ark".equals(entity.getCustomEntityType());
        LinkedHashMap<String, Integer> result = new LinkedHashMap<>();

        result.put(Commodities.METALS, ark ? ARK_METALS : CRYOSLEEPER_METALS);
        result.put(Commodities.RARE_METALS, ark ? ARK_RARE_METALS : CRYOSLEEPER_RARE_METALS);
        result.put(SPACEFRAME_MODULES, ark ? ARK_SPACEFRAMES : CRYOSLEEPER_SPACEFRAMES);
        result.put(Commodities.HEAVY_MACHINERY, ark ? ARK_HEAVY_MACHINERY : CRYOSLEEPER_HEAVY_MACHINERY);
        result.put(Commodities.SUPPLIES, ark ? ARK_SUPPLIES : CRYOSLEEPER_SUPPLIES);

        return result;
    }

    public boolean canScrap(SectorEntityToken entity) {
        if (!canResolve(entity) || getProductionMarket(entity) == null) return false;
        for (String id : getMonthlyProduction(entity).keySet()) {
            if (Global.getSettings().getCommoditySpec(id) == null) return false;
        }
        return true;
    }

    @Override
    public List<StructureOptionData> getStructureOptions(AoTDStableStructureImpl structure) {
        if (structure == null) return null;
        SectorEntityToken entity = structure.getCurrentlyTiedEntity();
        if (structure instanceof ArkImpl && structure.isPlayerOwned() && !entity.isExpired()
                && entity.getMemoryWithoutUpdate().getBoolean("$aotd_hod_damagedArk")) {
            if (ArkRepairContract.getActive() != null) return null;
            return List.of(new StructureOptionData("Start Restoration", REPAIR, structure, this));
        }
        if (!canResolve(entity)) return null;
        ArrayList<StructureOptionData> options = new ArrayList<>();

        StructureOptionData memorial = new StructureOptionData("Create a Memorial...", MEMORIAL, structure, this);
        memorial.color = Misc.getStoryBrightColor();
        options.add(memorial);

        StructureOptionData scrap = new StructureOptionData("Scrap it for materials...", SCRAP, structure, this);
        scrap.color = Color.ORANGE;
        scrap.enabled = canScrap(entity);
        options.add(scrap);
        return options;
    }

    public void addMemorialEffects(TooltipMakerAPI tooltip, SectorEntityToken entity, float pad) {
        tooltip.addSectionHeading("Memorial Benefits", Misc.getBasePlayerColor(),
                Misc.getDarkPlayerColor(), Alignment.MID, pad);

        tooltip.addPara("Stability: %s for every colony in this star system.", 8f,
                Misc.getPositiveHighlightColor(), "+1");

        tooltip.addPara("Accessibility: %s for every colony in this star system.", 5f,
                Misc.getPositiveHighlightColor(), "+10%");

        tooltip.addPara("Passive tourism income: %s credits per month.", 5f,
                Misc.getHighlightColor(),
                Misc.getDGSCredits(CryosleeperMemorialEffects.getMonthlyTourismIncome(entity)));

        tooltip.addPara("These benefits remain active only while your faction controls this star system.",
                Misc.getGrayColor(), 10f);
    }

    public void addScrappingEffects(TooltipMakerAPI tooltip, SectorEntityToken entity, float pad) {
        tooltip.addSectionHeading("Monthly Salvage Production", Misc.getBasePlayerColor(),
                Misc.getDarkPlayerColor(), Alignment.MID, pad);

        MarketAPI market = getProductionMarket(entity);
        if (market != null) {
            tooltip.addPara("Recovered at %s over the next %s cycles.", 8f,
                    Misc.getHighlightColor(), market.getName(), String.valueOf(SCRAP_DURATION_CYCLES));
        }

        ArrayList<Pair<String, Integer>> pairs = new ArrayList<>();
        LinkedHashMap<String, Integer> production = getMonthlyProduction(entity);
        for (Map.Entry<String, Integer> entry : production.entrySet()) {
            pairs.add(new Pair<>(entry.getKey(), entry.getValue()));
        }

        float panelWidth = tooltip.getWidthSoFar();
        int columns = Math.min(5, Math.max(1, (int) (panelWidth / 118f)));
        AoTDCommodityShortPanelCombined panel = new AoTDCommodityShortPanelCombined(
                panelWidth, columns, pairs);
        tooltip.addCustom(panel.getMainPanel(), 10f);
        tooltip.addPara("Materials are recovered through monthly production, not delivered as an immediate stockpile.",
                Misc.getGrayColor(), 8f);
    }

    @Override
    public void createTooltip(StructureOptionData opt, TooltipMakerAPI tooltip, float width) {
        if (opt == null || opt.structure == null) return;
        SectorEntityToken entity = opt.structure.getCurrentlyTiedEntity();
        if (opt.id == REPAIR) {
            tooltip.addPara("Restoring the Ark will bring its damaged systems back online so its remaining passengers can be awakened.", 0f);
            return;
        }
        if (!canResolve(entity)) return;

        if (opt.id == MEMORIAL) {
            tooltip.addPara("Preserve %s as a monument to the people and achievements of the Domain era.",
                    0f, Misc.getHighlightColor(), entity.getName());
            tooltip.addPara("The vessel will remain as a memorial. This decision is irreversible.",
                    Misc.getGrayColor(), 10f);
        } else if (opt.id == SCRAP) {
            tooltip.addPara("Dismantle %s to recover valuable materials through a long-term salvage operation.",
                    0f, Color.ORANGE, entity.getName());
            MarketAPI market = getProductionMarket(entity);
            if (market == null) {
                tooltip.addPara("Requires a player-controlled colony in this star system.",
                        Misc.getNegativeHighlightColor(), 8f);
            } else {
            }
            tooltip.addPara("The vessel will be permanently removed once dismantling begins.",
                    Misc.getNegativeHighlightColor(), 10f);
        }
    }

    @Override
    public void optionSelected(StructureOptionData opt, StableStructureWidget widget) {
        if (opt == null || opt.structure == null || widget == null) return;
        SectorEntityToken entity = opt.structure.getCurrentlyTiedEntity();
        if (opt.id == REPAIR) {
            AshMisc.initPopUpDialog(new ArkRestorationDialog(entity, widget), 800f, 280f);
            return;
        }
        if (opt.id != MEMORIAL && opt.id != SCRAP) return;
        if (!canResolve(entity) || opt.id == SCRAP && !canScrap(entity)) return;
        boolean scrap = opt.id == SCRAP;
        AshMisc.initPopUpDialog(new CryosleeperDispositionDialog(entity, scrap, widget),
                DIALOG_WIDTH, scrap ? SCRAP_DIALOG_HEIGHT : MEMORIAL_DIALOG_HEIGHT);
    }

    public boolean startScrapping(SectorEntityToken entity, MarketAPI market) {
        if (!canScrap(entity) || market == null) return false;
        String source = "aotd_cryosleeper_scrapping_" + entity.getId();
        LinkedHashMap<String, Integer> monthly = getMonthlyProduction(entity);
        for (Map.Entry<String, Integer> entry : monthly.entrySet()) {
            AoTDCommodityOnMarket.getComMarketInstanceSave(market, entry.getKey())
                    .getSupplyDemandData().getAdditionalProduction()
                    .addTemporaryModFlatExact(SCRAP_DURATION_DAYS, source,
                            "Domain vessel dismantling", entry.getValue());
        }
        return true;
    }

    public class CryosleeperDispositionDialog extends BasePopUpDialog {
        private static final float CONFIRM_WIDTH = 235f;
        private static final float CANCEL_WIDTH = 160f;

        SectorEntityToken entity;
        StableStructureWidget widget;
        boolean scrap;

        public CryosleeperDispositionDialog(SectorEntityToken entity, boolean scrap, StableStructureWidget widget) {
            super(scrap ? "Dismantle Domain Vessel" : "Establish Domain Memorial");
            this.entity = entity;
            this.scrap = scrap;
            this.widget = widget;
            confirmButtonText = scrap ? "Scrap Vessel" : "Create Memorial";
        }

        @Override
        public ButtonAPI generateConfirmButton(TooltipMakerAPI tooltip) {
            ButtonAPI button = tooltip.addButton(confirmButtonText, "confirm",
                     Misc.getBasePlayerColor(), Misc.getDarkPlayerColor(),
                    Alignment.MID, CutStyle.TL_BR, CONFIRM_WIDTH, 25f, 0f);
            button.setShortcut(Keyboard.KEY_G, true);
            button.setEnabled(canResolve(entity) && (!scrap || canScrap(entity)));
            confirmButton = button;
            return button;
        }

        @Override
        public void createConfirmAndCancelSection(CustomPanelAPI panelAPI) {
            float totalWidth = CONFIRM_WIDTH + CANCEL_WIDTH + 5f;
            TooltipMakerAPI tooltip = panelAPI.createUIElement(totalWidth, 25f, false);
            tooltip.setButtonFontOrbitron20();
            generateConfirmButton(tooltip);
            generateCancelButton(tooltip);
            if (confirmButton != null) confirmButton.getPosition().inTL(0f, 0f);
            if (cancelButton != null) cancelButton.getPosition().inTL(CONFIRM_WIDTH + 5f, 0f);
            panelAPI.addUIElement(tooltip).inTL(panelAPI.getPosition().getWidth() - totalWidth - 15f,
                    goalSizeY - 40f);
        }

        @Override
        public void createContentForDialog(TooltipMakerAPI tooltip, float width) {
            tooltip.setParaInsigniaLarge();
            if (!canResolve(entity)) {
                tooltip.addPara("This vessel can no longer be repurposed.", 3f);
                return;
            }

            if (scrap) {
                tooltip.addPara("Authorize the dismantling of %s?", 3f,
                        Color.ORANGE, entity.getName());
                tooltip.addPara("The vessel will be converted into a temporary source of industrial materials.", 8f);
                addScrappingEffects(tooltip, entity, 10f);
            } else {
                tooltip.addPara("Preserve %s as a lasting Domain-era memorial?", 3f,
                        Misc.getHighlightColor(), entity.getName());
                addMemorialEffects(tooltip, entity, 10f);
            }

            tooltip.addPara("This decision cannot be reversed.", Misc.getNegativeHighlightColor(), 12f);
        }

        @Override
        public void applyConfirmScript() {
            if (!canResolve(entity)) return;
            if (scrap) {
                MarketAPI market = getProductionMarket(entity);
                if (market == null || !startScrapping(entity, market)) return;
                clearParkedCryosleeperCondition(entity);
                entity.getMemoryWithoutUpdate().set(SCRAPPED_FLAG, true);
                AoTDStableStructureImpl structure = widget.getStructure();
                if (structure != null) structure.notifyRemoved();
                StarSystemAPI system = entity.getStarSystem();
                if (system != null) system.removeEntity(entity);
                entity.setExpired(true);
            } else {
                clearParkedCryosleeperCondition(entity);
                entity.getMemoryWithoutUpdate().set(MEMORIAL_FLAG, true);
                entity.setName("ark".equals(entity.getCustomEntityType())
                        ? "Domain-era Ark Memorial" : "Domain-era Cryosleeper Memorial");
                AoTDStableStructureImpl structure = widget.getStructure();
                if (structure != null) CryosleeperMemorialEffects.apply(structure);
                CryosleeperMemorialEffects.refreshTourismReport();
            }
            widget.requestSystemStructuresRefresh();
        }
    }
}
