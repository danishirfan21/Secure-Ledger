package com.danish.secureledger.auth;

public record LoginResponse(
        String tokenType,
        String accessToken,
        long expiresInSeconds
) {
}
