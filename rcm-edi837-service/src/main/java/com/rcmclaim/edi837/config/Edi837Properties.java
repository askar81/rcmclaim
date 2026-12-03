package com.rcmclaim.edi837.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.HashMap;
import java.util.Map;

@ConfigurationProperties(prefix = "edi837")
public class Edi837Properties {

    private int batchMaxClaims = 500;
    private int maxClaimsPerSt = 5000;
    private boolean schedulerEnabled = true;
    private int archiveRetentionDays = 30;
    private int maxRetryAttempts = 3;
    private int responseFileBatchMaxFiles = 200;
    private Map<String, ClearinghouseSettings> clearinghouses = new HashMap<>();

    public int getBatchMaxClaims() {
        return batchMaxClaims;
    }

    public void setBatchMaxClaims(int batchMaxClaims) {
        this.batchMaxClaims = batchMaxClaims;
    }

    public int getMaxClaimsPerSt() {
        return maxClaimsPerSt;
    }

    public void setMaxClaimsPerSt(int maxClaimsPerSt) {
        this.maxClaimsPerSt = maxClaimsPerSt;
    }

    public boolean isSchedulerEnabled() {
        return schedulerEnabled;
    }

    public void setSchedulerEnabled(boolean schedulerEnabled) {
        this.schedulerEnabled = schedulerEnabled;
    }

    public int getArchiveRetentionDays() {
        return archiveRetentionDays;
    }

    public void setArchiveRetentionDays(int archiveRetentionDays) {
        this.archiveRetentionDays = archiveRetentionDays;
    }

    public int getMaxRetryAttempts() {
        return maxRetryAttempts;
    }

    public void setMaxRetryAttempts(int maxRetryAttempts) {
        this.maxRetryAttempts = maxRetryAttempts;
    }

    public int getResponseFileBatchMaxFiles() {
        return responseFileBatchMaxFiles;
    }

    public void setResponseFileBatchMaxFiles(int responseFileBatchMaxFiles) {
        this.responseFileBatchMaxFiles = responseFileBatchMaxFiles;
    }

    public Map<String, ClearinghouseSettings> getClearinghouses() {
        return clearinghouses;
    }

    public void setClearinghouses(Map<String, ClearinghouseSettings> clearinghouses) {
        this.clearinghouses = clearinghouses;
    }

    public ClearinghouseSettings settingsFor(String clearinghouse) {
        ClearinghouseSettings settings = clearinghouses.get(clearinghouse);
        if (settings == null) {
            throw new IllegalArgumentException("No edi837.clearinghouses configuration for '" + clearinghouse + "'");
        }
        return settings;
    }
}
