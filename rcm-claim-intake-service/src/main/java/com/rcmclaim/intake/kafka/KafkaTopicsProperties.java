package com.rcmclaim.intake.kafka;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "rcm.kafka.topics")
public class KafkaTopicsProperties {

    private String inbound = "rcm.claims.inbound";
    private String inboundDlq = "rcm.claims.inbound.dlq";
    private String ready = "rcm.claims.ready";

    public String getInbound() {
        return inbound;
    }

    public void setInbound(String inbound) {
        this.inbound = inbound;
    }

    public String getInboundDlq() {
        return inboundDlq;
    }

    public void setInboundDlq(String inboundDlq) {
        this.inboundDlq = inboundDlq;
    }

    public String getReady() {
        return ready;
    }

    public void setReady(String ready) {
        this.ready = ready;
    }
}
