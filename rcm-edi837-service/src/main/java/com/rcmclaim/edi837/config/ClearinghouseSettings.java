package com.rcmclaim.edi837.config;

public class ClearinghouseSettings {

    private String outputPath;
    private String archivePath;
    private String inboundPath;
    private String isaSenderQualifier = "ZZ";
    private String isaReceiverQualifier = "ZZ";
    private String usageIndicator = "P";
    private char elementDelimiter = '*';
    private char componentDelimiter = ':';
    private char repetitionSeparator = '^';
    private char segmentTerminator = '~';

    public String getOutputPath() {
        return outputPath;
    }

    public void setOutputPath(String outputPath) {
        this.outputPath = outputPath;
    }

    public String getArchivePath() {
        return archivePath;
    }

    public void setArchivePath(String archivePath) {
        this.archivePath = archivePath;
    }

    public String getInboundPath() {
        return inboundPath;
    }

    public void setInboundPath(String inboundPath) {
        this.inboundPath = inboundPath;
    }

    public String getIsaSenderQualifier() {
        return isaSenderQualifier;
    }

    public void setIsaSenderQualifier(String isaSenderQualifier) {
        this.isaSenderQualifier = isaSenderQualifier;
    }

    public String getIsaReceiverQualifier() {
        return isaReceiverQualifier;
    }

    public void setIsaReceiverQualifier(String isaReceiverQualifier) {
        this.isaReceiverQualifier = isaReceiverQualifier;
    }

    public String getUsageIndicator() {
        return usageIndicator;
    }

    public void setUsageIndicator(String usageIndicator) {
        this.usageIndicator = usageIndicator;
    }

    public char getElementDelimiter() {
        return elementDelimiter;
    }

    public void setElementDelimiter(char elementDelimiter) {
        this.elementDelimiter = elementDelimiter;
    }

    public char getComponentDelimiter() {
        return componentDelimiter;
    }

    public void setComponentDelimiter(char componentDelimiter) {
        this.componentDelimiter = componentDelimiter;
    }

    public char getRepetitionSeparator() {
        return repetitionSeparator;
    }

    public void setRepetitionSeparator(char repetitionSeparator) {
        this.repetitionSeparator = repetitionSeparator;
    }

    public char getSegmentTerminator() {
        return segmentTerminator;
    }

    public void setSegmentTerminator(char segmentTerminator) {
        this.segmentTerminator = segmentTerminator;
    }

    public com.rcmclaim.common.x12.X12Delimiters toDelimiters() {
        return new com.rcmclaim.common.x12.X12Delimiters(
                elementDelimiter, componentDelimiter, repetitionSeparator, segmentTerminator);
    }
}
