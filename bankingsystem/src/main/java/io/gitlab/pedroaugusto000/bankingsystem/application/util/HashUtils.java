package io.gitlab.pedroaugusto000.bankingsystem.application.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

public class HashUtils {

    public static String generateTokenHash(String code) {
        try{
            MessageDigest messageDigest = MessageDigest.getInstance("SHA-256");
            byte[] hashBytes = messageDigest.digest(code.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hashBytes);
        }catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 Algorithm failed", ex);
        }
    }
}
