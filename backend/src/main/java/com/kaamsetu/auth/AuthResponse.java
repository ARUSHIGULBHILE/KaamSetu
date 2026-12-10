package com.kaamsetu.auth;

import com.kaamsetu.user.UserProfileResponse;

// Auth response carrying the signed JWT token and logged-in user's profile.
public record AuthResponse(String token, UserProfileResponse user) {
}
