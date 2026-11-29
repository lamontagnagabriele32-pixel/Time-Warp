package com.timewarp.timewarp;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import org.apache.logging.log4j.Logger;

import javax.crypto.*;
import javax.crypto.spec.*;
import java.io.*;
import java.nio.file.*;
import java.security.*;
import java.util.*;

/**
 * Encrypted disk storage for TimeWarp cooldowns.
 * Stores player cooldowns in encrypted files in the world's data directory.
 * Cooldowns are world-specific, so they only apply in the world where they were set.
 */
public class CooldownStorage {
    private static final Logger LOGGER = TimeWarp.LOGGER;
    private static final String COOLDOWN_DIR = "timewarp_cooldowns";
    private static final String ENCRYPTION_ALGORITHM = "AES";
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int GCM_TAG_LENGTH = 128;
    private static final int GCM_IV_LENGTH = 12;
    
    // Derive a consistent key from mod ID (for future use with proper key management)
    private static final byte[] KEY_MATERIAL = "TimeWarpCooldownKey_v1".getBytes();
    
    private final Path worldCooldownDir;
    private final SecretKey secretKey;
    
    public CooldownStorage(Path worldSaveDir) {
        this.worldCooldownDir = worldSaveDir.toAbsolutePath().normalize().resolve(COOLDOWN_DIR);
        this.secretKey = deriveKey();
        
        try {
            Files.createDirectories(worldCooldownDir);
        } catch (IOException e) {
            LOGGER.error("[CooldownStorage] Failed to create cooldown directory: {}", worldCooldownDir, e);
        }
    }
    
    /**
     * Derives a consistent encryption key from the key material.
     * In production, this should use a proper key management system.
     */
    private SecretKey deriveKey() {
        try {
            MessageDigest sha = MessageDigest.getInstance("SHA-256");
            byte[] keyBytes = sha.digest(KEY_MATERIAL);
            // Use first 16 bytes for AES-128
            byte[] aesKey = new byte[16];
            System.arraycopy(keyBytes, 0, aesKey, 0, 16);
            return new SecretKeySpec(aesKey, ENCRYPTION_ALGORITHM);
        } catch (NoSuchAlgorithmException e) {
            LOGGER.error("[CooldownStorage] Failed to derive encryption key", e);
            throw new RuntimeException("Cannot initialize encryption", e);
        }
    }
    
    /**
     * Saves a cooldown to encrypted disk storage.
     * @param worldKey Unique world identifier (levelName_dimensionType_dimension)
     * @param playerId Player UUID
     * @param cooldownEndTick The tick when the cooldown ends
     * @param cooldownLength The total length of the cooldown in ticks
     * @return true if save succeeded
     */
    public boolean saveCooldown(String worldKey, UUID playerId, long cooldownEndTick, long cooldownLength) {
        Path cooldownFile = getCooldownPath(worldKey, playerId);
        
        try {
            CompoundTag tag = new CompoundTag();
            tag.putLong("CooldownEnd", cooldownEndTick);
            tag.putLong("CooldownLength", cooldownLength);
            tag.putString("WorldKey", worldKey);
            
            // Serialize NBT to bytes
            ByteArrayOutputStream byteOut = new ByteArrayOutputStream();
            NbtIo.writeCompressed(tag, new DataOutputStream(byteOut));
            byte[] plaintext = byteOut.toByteArray();
            
            // Encrypt
            byte[] encrypted = encrypt(plaintext);
            
            // Write to file
            Files.createDirectories(cooldownFile.getParent());
            Files.write(cooldownFile, encrypted, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
            
            LOGGER.debug("[CooldownStorage] Saved cooldown for player {} in world {} (ends at tick {})", playerId, worldKey, cooldownEndTick);
            return true;
        } catch (Exception e) {
            LOGGER.error("[CooldownStorage] Failed to save cooldown for player {} in world {}", playerId, worldKey, e);
            return false;
        }
    }
    
    /**
     * Loads a cooldown from encrypted disk storage.
     * @param worldKey Unique world identifier
     * @param playerId Player UUID
     * @return CompoundTag containing cooldown data, or null if not found or error
     */
    public CompoundTag loadCooldown(String worldKey, UUID playerId) {
        Path cooldownFile = getCooldownPath(worldKey, playerId);
        
        if (!Files.exists(cooldownFile)) {
            return null;
        }
        
        try {
            // Read encrypted file
            byte[] encrypted = Files.readAllBytes(cooldownFile);
            
            // Decrypt
            byte[] plaintext = decrypt(encrypted);
            
            // Deserialize NBT
            ByteArrayInputStream byteIn = new ByteArrayInputStream(plaintext);
            CompoundTag tag = NbtIo.readCompressed(new DataInputStream(byteIn));
            
            LOGGER.debug("[CooldownStorage] Loaded cooldown for player {} in world {}", playerId, worldKey);
            return tag;
        } catch (Exception e) {
            LOGGER.error("[CooldownStorage] Failed to load cooldown for player {} in world {}", playerId, worldKey, e);
            return null;
        }
    }
    
    /**
     * Deletes a cooldown from disk.
     */
    public boolean deleteCooldown(String worldKey, UUID playerId) {
        Path cooldownFile = getCooldownPath(worldKey, playerId);
        try {
            Files.deleteIfExists(cooldownFile);
            LOGGER.debug("[CooldownStorage] Deleted cooldown for player {} in world {}", playerId, worldKey);
            return true;
        } catch (IOException e) {
            LOGGER.error("[CooldownStorage] Failed to delete cooldown for player {} in world {}", playerId, worldKey, e);
            return false;
        }
    }
    
    /**
     * Deletes all cooldowns for a player across all worlds.
     */
    public boolean deleteAllCooldowns(UUID playerId) {
        Path playerDir = worldCooldownDir.resolve(playerId.toString());
        try {
            if (Files.exists(playerDir)) {
                Files.walk(playerDir)
                    .sorted(Comparator.reverseOrder())
                    .forEach(path -> {
                        try {
                            Files.delete(path);
                        } catch (IOException e) {
                            LOGGER.warn("[CooldownStorage] Failed to delete {}", path);
                        }
                    });
                LOGGER.debug("[CooldownStorage] Deleted all cooldowns for player {}", playerId);
            }
            return true;
        } catch (IOException e) {
            LOGGER.error("[CooldownStorage] Failed to delete all cooldowns for player {}", playerId, e);
            return false;
        }
    }
    
    /**
     * Lists all world keys that have cooldowns for a player.
     */
    public List<String> listCooldownWorlds(UUID playerId) {
        Path playerDir = worldCooldownDir.resolve(playerId.toString());
        List<String> worldKeys = new ArrayList<>();
        
        if (!Files.exists(playerDir)) {
            return worldKeys;
        }
        
        try {
            Files.list(playerDir)
                .filter(Files::isRegularFile)
                .map(Path::getFileName)
                .map(Path::toString)
                .forEach(name -> {
                    try {
                        // Filename format: {worldKeyHash}.enc
                        String worldKeyHash = name.substring(0, name.length() - 4);
                        worldKeys.add(worldKeyHash);
                    } catch (Exception e) {
                        // Skip invalid filenames
                    }
                });
        } catch (IOException e) {
            LOGGER.error("[CooldownStorage] Failed to list cooldown worlds for player {}", playerId, e);
        }
        
        return worldKeys;
    }
    
    /**
     * Encrypts data using AES-GCM.
     */
    private byte[] encrypt(byte[] plaintext) throws Exception {
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        
        // Generate random IV
        byte[] iv = new byte[GCM_IV_LENGTH];
        new SecureRandom().nextBytes(iv);
        
        GCMParameterSpec spec = new GCMParameterSpec(GCM_TAG_LENGTH, iv);
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, spec);
        
        byte[] ciphertext = cipher.doFinal(plaintext);
        
        // Prepend IV to ciphertext (IV is not secret, just needs to be unique)
        byte[] result = new byte[iv.length + ciphertext.length];
        System.arraycopy(iv, 0, result, 0, iv.length);
        System.arraycopy(ciphertext, 0, result, iv.length, ciphertext.length);
        
        return result;
    }
    
    /**
     * Decrypts data using AES-GCM.
     */
    private byte[] decrypt(byte[] encrypted) throws Exception {
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        
        // Extract IV from first bytes
        byte[] iv = new byte[GCM_IV_LENGTH];
        System.arraycopy(encrypted, 0, iv, 0, iv.length);
        
        byte[] ciphertext = new byte[encrypted.length - iv.length];
        System.arraycopy(encrypted, iv.length, ciphertext, 0, ciphertext.length);
        
        GCMParameterSpec spec = new GCMParameterSpec(GCM_TAG_LENGTH, iv);
        cipher.init(Cipher.DECRYPT_MODE, secretKey, spec);
        
        return cipher.doFinal(ciphertext);
    }
    
    /**
     * Gets the file path for a specific cooldown.
     * Uses a hash of the world key as the filename to avoid filesystem issues with special characters.
     */
    private Path getCooldownPath(String worldKey, UUID playerId) {
        Path playerDir = worldCooldownDir.resolve(playerId.toString());
        // Use hash of world key to avoid filesystem issues
        String worldKeyHash = Integer.toHexString(worldKey.hashCode());
        return playerDir.resolve(worldKeyHash + ".enc");
    }
    
    /**
     * Gets the cooldown directory path (for debugging).
     */
    public Path getCooldownDirectory() {
        return worldCooldownDir;
    }
}
