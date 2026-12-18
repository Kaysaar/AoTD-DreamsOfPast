package data.stablestructures;

import ashlib.data.plugins.ui.models.BasePopUpDialog;
import com.fs.starfarer.api.campaign.SectorEntityToken;
import com.fs.starfarer.api.ui.Alignment;
import com.fs.starfarer.api.ui.Fonts;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import com.fs.starfarer.api.util.Misc;
import data.kaysaar.aotd.tot.ui.commoditypanel.AoTDCommodityShortPanelCombined;
import data.kaysaar.aotd.tot.ui.starsystems.stuctures.widget.StableStructureWidget;

import java.awt.Color;

public class ArkRestorationDialog extends BasePopUpDialog {
    private final SectorEntityToken ark;
    private final StableStructureWidget widget;

    public ArkRestorationDialog(SectorEntityToken ark, StableStructureWidget widget) {
        super("Restore Ark");
        this.ark = ark;
        this.widget = widget;
    }

    @Override
    public void createContentForDialog(TooltipMakerAPI tooltip, float width) {
        int monthlyCost = Math.abs(new ArkRepairContract(ark).getPredictedMoneyWorthForMonth());
        tooltip.setParaFont(Fonts.INSIGNIA_LARGE);
        tooltip.addPara("Restoration of %s will require our faction to issue state-mandated contract, which will require us around %s credits monthly and following resources:",
                2f, Color.ORANGE, ark.getName(), Misc.getDGSCredits(monthlyCost));
        tooltip.addSectionHeading("Resource Cost", Alignment.MID, 10f);
        tooltip.addCustom(new AoTDCommodityShortPanelCombined(width, 5, ArkRepairContract.monthlyRequirements()).getMainPanel(), 5f);
        tooltip.addPara("If resource criteria are met, we should be able to finish this project in %s",
                10f, Color.ORANGE, ArkRepairContract.MONTHS * 30 + " days");
    }

    @Override
    public void applyConfirmScript() {
        ArkRepairContract.start(ark);
        widget.requestSystemStructuresRefresh();
    }
}
