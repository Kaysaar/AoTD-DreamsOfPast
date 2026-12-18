package data.demiurge;

import data.kaysaar.aotd.hod.api.CustomOriginHandler;
import data.kaysaar.aotd.hod.api.CustomOriginManager;

public class BeforeTheirTimeOriginHandler extends BeforeTheirTime implements CustomOriginHandler {
    public static void register() {
        CustomOriginManager.getInstance().registerHandler(ID, new BeforeTheirTimeOriginHandler());
    }
}
