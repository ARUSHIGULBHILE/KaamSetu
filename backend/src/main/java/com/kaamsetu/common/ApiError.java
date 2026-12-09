package com.kaamsetu.common;

// Standard JSON error body: {"error": {"code": "...", "message": "..."}}.
public record ApiError(ErrorDetail error) {

    public static ApiError of(ErrorCode code, String message) {
        return new ApiError(new ErrorDetail(code.name(), message));
    }

    public static ApiError of(String code, String message) {
        return new ApiError(new ErrorDetail(code, message));
    }

    public record ErrorDetail(String code, String message) {
    }
}
