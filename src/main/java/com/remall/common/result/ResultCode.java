package com.remall.common.result;

import lombok.Getter;

@Getter
public enum ResultCode {
    SUCCESS(200, "Success"),
    FAILED(500, "Operation Failed"),
    VALIDATE_FAILED(404, "Validation Failed"),
    UNAUTHORIZED(401, "Not logged in or token expired"),
    FORBIDDEN(403, "No permission");

    private final long code;
    private final String message;

    ResultCode(long code, String message) {
        this.code = code;
        this.message = message;
    }
}
