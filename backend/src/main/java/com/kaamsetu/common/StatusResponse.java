package com.kaamsetu.common;

// Simple status acknowledgement DTO for action endpoints such as change-password and account deletion.
public record StatusResponse(String status) {

    public static StatusResponse ok() {
        return new StatusResponse("OK");
    }
}
