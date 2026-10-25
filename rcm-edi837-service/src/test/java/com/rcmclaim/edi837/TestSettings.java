package com.rcmclaim.edi837;

import com.rcmclaim.edi837.config.ClearinghouseSettings;

public final class TestSettings {

    private TestSettings() {
    }

    public static ClearinghouseSettings ch1() {
        ClearinghouseSettings settings = new ClearinghouseSettings();
        settings.setOutputPath("build/test-x12-output");
        settings.setArchivePath("build/test-x12-archive");
        settings.setUsageIndicator("T");
        return settings;
    }
}
