package io.gitlab.pedroaugusto000.bankingsystem.auth.service;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.interfaces.DecodedJWT;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.sql.Date;
import java.time.Instant;
import java.util.UUID;

@Service
public class JwtService {

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.access-Token.expiration-seconds}")
    private long accessTokenExpirationSeconds;

    @Value("${jwt.refresh-Token.expiration-seconds}")
    private long refreshTokenExpirationSeconds;

    private static final String TOKEN_TYPE = "type";
    private static final String ACCESS_TOKEN = "ACCESS";
    private static final String REFRESH_TOKEN = "REFRESH";

    private Algorithm algorithm() {
        return Algorithm.HMAC256(secret);
    }

    // Generate accessToken
    public String generateAccessToken(UUID userId, Integer tokenVersion) {
        return buildToken(userId, ACCESS_TOKEN, tokenVersion, accessTokenExpirationSeconds);
    }

    // Generate refreshToken
    public String generateRefreshToken(UUID userId, Integer tokenVersion) {
        return buildToken(userId, REFRESH_TOKEN, tokenVersion, refreshTokenExpirationSeconds);
    }

    // Token validate
    public DecodedJWT tokenValidation(String token) {
        return JWT.require(algorithm()).build().verify(token);
    }

    // Private Utils
    private String buildToken(UUID userId, String type, Integer tokenVersion, long expiration) {
        Instant now = Instant.now();

        return JWT.create()
                .withSubject(userId.toString())
                .withClaim(TOKEN_TYPE, type)
                .withClaim("tokenVersion", tokenVersion)
                .withIssuedAt(now)
                .withExpiresAt(now.plusSeconds(expiration))
                .sign(algorithm());
    }

    public long getAccessTokenExpirationSeconds() {
        return accessTokenExpirationSeconds;
    }

    public long getRefreshTokenExpirationSeconds() {
        return refreshTokenExpirationSeconds;
    }
}
