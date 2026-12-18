package data.stablestructures;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.impl.campaign.intel.ArkIntelPlugin;
import com.fs.starfarer.api.campaign.SectorEntityToken;
import com.fs.starfarer.api.impl.campaign.ids.Commodities;
import com.fs.starfarer.api.impl.campaign.ids.Factions;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import com.fs.starfarer.api.util.Misc;
import data.kaysaar.aotd.tot.scripts.trade.contracts.AoTDTradeContract;
import data.kaysaar.aotd.tot.scripts.trade.contracts.AoTDTradeContractManager;

import java.util.LinkedHashMap;
import java.util.Map;

public class ArkRepairContract extends AoTDTradeContract {
    private static final String ID = "aotd_hod_ark_repairs";
    private static final float RESTORATION_RATE = 0.1f;
    static final int MONTHS = 12;
    private static final Map<String, Integer> monthly = new LinkedHashMap<>();

    static {
        monthly.put(Commodities.HEAVY_MACHINERY, 3600);
        monthly.put(Commodities.ORGANICS, 7500);
        monthly.put(Commodities.RARE_METALS, 2400);
    }

    private final SectorEntityToken ark;
    private final Map<String, Integer> remaining = new LinkedHashMap<>();

    public ArkRepairContract(SectorEntityToken ark) {
        super(ID, null, Factions.PLAYER, MONTHS);
        this.ark = ark;
        doesContractHavePenalty = false;
        hasCustomEffectSection = true;
        monthly.forEach((id, amount) -> remaining.put(id, amount * MONTHS));
        refreshRequirements();
    }

    private Object readResolve() {
        getContractData().values().forEach(line -> line.setCutFromBasePrice(RESTORATION_RATE));
        return this;
    }

    private void refreshRequirements() {
        monthly.forEach((id, amount) -> addContractData(id, Math.min(amount, remaining.get(id)), RESTORATION_RATE));
    }

    static LinkedHashMap<String, Integer> monthlyRequirements() {
        return new LinkedHashMap<>(monthly);
    }

    static ArkRepairContract getActive() {
        return (ArkRepairContract) AoTDTradeContractManager.getInstance().getActiveContracts().get(ID);
    }

    int percentDelivered() {
        int total = monthly.values().stream().mapToInt(amount -> amount * MONTHS).sum();
        int outstanding = remaining.values().stream().mapToInt(Integer::intValue).sum();
        return 100 * (total - outstanding) / total;
    }

    public static void start(SectorEntityToken ark) {
        if (ark.isExpired() || !ark.getFaction().isPlayerFaction() || getActive() != null
                || !ark.getMemoryWithoutUpdate().getBoolean("$aotd_hod_damagedArk")) return;
        if (ArkIntelPlugin.get(ark) == null) {
            Global.getSector().getIntelManager().addIntel(new ArkIntelPlugin(ark));
        }
        ark.getMemoryWithoutUpdate().set("$explored", true);
        AoTDTradeContractManager.getInstance().addContract(new ArkRepairContract(ark));
    }

    @Override
    public void executeMonthEndForCommodity(int delivered, String commodityId) {
        if (isExpired() || isContractFrozen() || delivered <= 0) return;
        remaining.computeIfPresent(commodityId, (id, needed) -> Math.max(0, needed - Math.min(delivered, getMonthlyAmountNeeded(id))));
    }

    @Override
    public void executeMonthEnd(float percentageOfEntireContractMet) {
        if (isExpired() || isContractFrozen()) return;
        refreshRequirements();
        if (!getContractData().isEmpty()) return;
        ark.addTag("aotd_cryosleeper");
        var memory = ark.getMemoryWithoutUpdate();
        memory.set("$activated", true);
        memory.set("$activating", true, 1f);
        memory.unset("$aotd_hod_damagedArk");
    }

    @Override
    public boolean isExpired() {
        return ark.isExpired() || !ark.getMemoryWithoutUpdate().getBoolean("$aotd_hod_damagedArk");
    }

    @Override
    public void decrementMonth() {
    }

    @Override
    public boolean canEditContract() {
        return false;
    }

    @Override
    public boolean canTerminateContract() {
        return false;
    }

    @Override
    public String getContractTypeId() {
        return ID;
    }

    @Override
    public String getSubTypeOfContractString() {
        return "Ark repairs";
    }

    @Override
    public void printCustomSection(TooltipMakerAPI tooltip, float width) {
        if (getContractData().isEmpty()) {
            tooltip.addPara("Ark repairs are complete.", 5f);
            return;
        }
        StringBuilder text = new StringBuilder("Ark repairs are underway. Shortfalls carry over to future shipments.");
        monthly.forEach((id, amount) -> text.append("\n").append(Global.getSettings().getCommoditySpec(id).getName())
                .append(" - ").append(Misc.getWithDGS(remaining.get(id)))
                .append(" remaining, up to ").append(Misc.getWithDGS(amount)).append(" per month."));
        tooltip.addPara(text.toString(), 5f);
    }
}
