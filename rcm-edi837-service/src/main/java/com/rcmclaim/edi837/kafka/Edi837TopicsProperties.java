package com.rcmclaim.edi837.kafka;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "rcm.kafka.topics")
public class Edi837TopicsProperties {

    private String ready = "rcm.claims.ready";
    private String generated = "rcm.claims.837.generated";

    public String getReady() {
        return ready;
    }

    public void setReady(String ready) {
        this.ready = ready;
    }

    public String getGenerated() {
        return generated;
    }

    public void setGenerated(String generated) {
        this.generated = generated;
    }
}
