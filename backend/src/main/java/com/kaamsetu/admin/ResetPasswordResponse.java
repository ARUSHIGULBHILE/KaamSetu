package com.kaamsetu.admin;

// One-time temporary password returned by POST /api/admin/users/{id}/reset-password.
public record ResetPasswordResponse(String temporaryPassword) {
}
