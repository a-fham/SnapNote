package com.example.myapplication;

import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;


public class PasswordUtils {

    private static final String HASH_METHOD = "PBKDF2WithHmacSHA256";
    private static final int SECURITY_LOOPS = 65536;
    private static final int PASSWORD_LENGTH = 256; 
    private static final int SALT_RANDOM_BYTES = 16;

    public static String hashPassword(String password) {
        try {
            byte[] randomSalt = createRandomSalt();
            byte[] hashedUserPassword = combinePasswordAndSalt(password.toCharArray(), randomSalt);
            return covertToHexText(randomSalt) + ":" + covertToHexText(hashedUserPassword);
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            return password;
        }
    }

    public static boolean verifyPassword(String enteredPassword, String savedDatabasePassword) {
        if (savedDatabasePassword == null || !savedDatabasePassword.contains(":")) {
            return enteredPassword.equals(savedDatabasePassword);
        }
        try {
            String[] splitParts = savedDatabasePassword.split(":");
            if (splitParts.length != 2) return false;

            byte[] savedSalt = convertFromHexText(splitParts[0]);
            byte[] savedPasswordHash = convertFromHexText(splitParts[1]);
            
            byte[] enteredPasswordHash = combinePasswordAndSalt(enteredPassword.toCharArray(), savedSalt);

            return compareHashesSafely(savedPasswordHash, enteredPasswordHash);
        } catch (Exception e) {
            return false;
        }
    }

    private static byte[] createRandomSalt() {
        SecureRandom randomGenerator = new SecureRandom();
        byte[] salt = new byte[SALT_RANDOM_BYTES];
        randomGenerator.nextBytes(salt);
        return salt;
    }

    private static byte[] combinePasswordAndSalt(char[] passwordCharacters, byte[] salt)
            throws NoSuchAlgorithmException, InvalidKeySpecException {
        PBEKeySpec keySpecifications = new PBEKeySpec(passwordCharacters, salt, SECURITY_LOOPS, PASSWORD_LENGTH);
        SecretKeyFactory hashFactory = SecretKeyFactory.getInstance(HASH_METHOD);
        byte[] finalHash = hashFactory.generateSecret(keySpecifications).getEncoded();
        keySpecifications.clearPassword();
        return finalHash;
    }

    private static boolean compareHashesSafely(byte[] hashA, byte[] hashB) {
        int differences = hashA.length ^ hashB.length;
        for (int i = 0; i < hashA.length && i < hashB.length; i++) {
            differences |= hashA[i] ^ hashB[i];
        }
        return differences == 0;
    }

    private static String covertToHexText(byte[] byteData) {
        StringBuilder textBuilder = new StringBuilder(byteData.length * 2);
        for (byte b : byteData) {
            textBuilder.append(String.format("%02x", b & 0xff));
        }
        return textBuilder.toString();
    }

    private static byte[] convertFromHexText(String hexText) {
        int length = hexText.length();
        byte[] byteData = new byte[length / 2];
        for (int i = 0; i < length; i += 2) {
            byteData[i / 2] = (byte) ((Character.digit(hexText.charAt(i), 16) << 4)
                    + Character.digit(hexText.charAt(i + 1), 16));
        }
        return byteData;
    }
}
