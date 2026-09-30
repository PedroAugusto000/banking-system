package io.gitlab.pedroaugusto000.bankingsystem.auth.security;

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

    private final static String TOKEN_TYPE = "type";
    private final static String ACCESS_TOKEN = "ACCESS";
    private final static String REFRESH_TOKEN = "REFRESH";

    private Algorithm algorithm() {
        return Algorithm.HMAC256(secret);
    }

    // Generate accessToken
    public String generateAccessToken(UUID userId, Integer tokenVersion) {
        return buildToken(userId, accessTokenExpirationSeconds, tokenVersion, ACCESS_TOKEN);
    }

    // Generate refreshToken
    public String generateRefreshToken(UUID userId, Integer tokenVersion) {
        return buildToken(userId, refreshTokenExpirationSeconds, tokenVersion, REFRESH_TOKEN);
    }

    // Token validate
    public DecodedJWT tokenValidation(String token) {
        return JWT.require(algorithm()).build().verify(token);
    }

    // Private Utils
    private String buildToken(UUID userId, long expiration, Integer tokenVersion, String type) {
        return JWT.create()
                .withSubject(userId.toString())
                .withClaim(TOKEN_TYPE, type)
                .withClaim("tokenVersion", tokenVersion)
                .withIssuedAt(Date.from(Instant.now()))
                .withExpiresAt(Date.from(Instant.now().plusSeconds(expiration)))
                .sign(algorithm());
    }

    public long getAccessTokenExpirationSeconds() {
        return accessTokenExpirationSeconds;
    }

    public long getRefreshTokenExpirationSeconds() {
        return refreshTokenExpirationSeconds;
    }
}
