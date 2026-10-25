package com.rcmclaim.common.error;

public record ValidationError(ErrorCode code, String field, String message) {
}
