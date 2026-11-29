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
 * Encrypted disk storage for TimeWarp snapshots.
 * Stores player state snapshots in encrypted files under the world's own save directory,
 * further keyed by "world key" (levelName_dimensionType_dimension, same scheme as
 * {@link CooldownStorage}) so snapshots from different worlds/dimensions never collide even if
 * a save folder gets reused or renamed.
 */
public class SnapshotStorage {
    private static final Logger LOGGER = TimeWarp.LOGGER;
    private static final String SNAPSHOT_DIR = "timewarp_snapshots";
    private static final String ENCRYPTION_ALGORITHM = "AES";
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int GCM_TAG_LENGTH = 128;
    private static final int GCM_IV_LENGTH = 12;
    
    // Derive a consistent key from mod ID (for future use with proper key management)
    private static final byte[] KEY_MATERIAL = "TimeWarpSnapshotKey_v1".getBytes();
    
    private final Path worldSnapshotDir;
    private final SecretKey secretKey;
    
    public SnapshotStorage(Path worldSaveDir) {
        this.worldSnapshotDir = worldSaveDir.toAbsolutePath().normalize().resolve(SNAPSHOT_DIR);
        this.secretKey = deriveKey();
        
        try {
            Files.createDirectories(worldSnapshotDir);
        } catch (IOException e) {
            LOGGER.error("[SnapshotStorage] Failed to create snapshot directory: {}", worldSnapshotDir, e);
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
            LOGGER.error("[SnapshotStorage] Failed to derive encryption key", e);
            throw new RuntimeException("Cannot initialize encryption", e);
        }
    }
    
    /**
     * Saves a snapshot to encrypted disk storage.
     * @param worldKey Unique world identifier (levelName_dimensionType_dimension)
     * @param playerId Player UUID
     * @param snapshotId Unique snapshot identifier (e.g., tick timestamp)
     * @param snapshotData NBT compound containing the snapshot data
     * @return true if save succeeded
     */
    public boolean saveSnapshot(String worldKey, UUID playerId, long snapshotId, CompoundTag snapshotData) {
        Path snapshotFile = getSnapshotPath(worldKey, playerId, snapshotId);
        
        try {
            // Serialize NBT to bytes
            ByteArrayOutputStream byteOut = new ByteArrayOutputStream();
            NbtIo.writeCompressed(snapshotData, new DataOutputStream(byteOut));
            byte[] plaintext = byteOut.toByteArray();
            
            // Encrypt
            byte[] encrypted = encrypt(plaintext);
            
            // Write to file
            Files.createDirectories(snapshotFile.getParent());
            Files.write(snapshotFile, encrypted, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
            
            LOGGER.debug("[SnapshotStorage] Saved snapshot {} for player {} in world {}", snapshotId, playerId, worldKey);
            return true;
        } catch (Exception e) {
            LOGGER.error("[SnapshotStorage] Failed to save snapshot {} for player {} in world {}", snapshotId, playerId, worldKey, e);
            return false;
        }
    }
    
    /**
     * Loads a snapshot from encrypted disk storage.
     * @param worldKey Unique world identifier
     * @param playerId Player UUID
     * @param snapshotId Unique snapshot identifier
     * @return CompoundTag containing snapshot data, or null if not found or error
     */
    public CompoundTag loadSnapshot(String worldKey, UUID playerId, long snapshotId) {
        Path snapshotFile = getSnapshotPath(worldKey, playerId, snapshotId);
        
        if (!Files.exists(snapshotFile)) {
            return null;
        }
        
        try {
            // Read encrypted file
            byte[] encrypted = Files.readAllBytes(snapshotFile);
            
            // Decrypt
            byte[] plaintext = decrypt(encrypted);
            
            // Deserialize NBT
            ByteArrayInputStream byteIn = new ByteArrayInputStream(plaintext);
            CompoundTag snapshotData = NbtIo.readCompressed(new DataInputStream(byteIn));
            
            LOGGER.debug("[SnapshotStorage] Loaded snapshot {} for player {} in world {}", snapshotId, playerId, worldKey);
            return snapshotData;
        } catch (Exception e) {
            LOGGER.error("[SnapshotStorage] Failed to load snapshot {} for player {} in world {}", snapshotId, playerId, worldKey, e);
            return null;
        }
    }
    
    /**
     * Deletes a snapshot from disk.
     */
    public boolean deleteSnapshot(String worldKey, UUID playerId, long snapshotId) {
        Path snapshotFile = getSnapshotPath(worldKey, playerId, snapshotId);
        try {
            Files.deleteIfExists(snapshotFile);
            LOGGER.debug("[SnapshotStorage] Deleted snapshot {} for player {} in world {}", snapshotId, playerId, worldKey);
            return true;
        } catch (IOException e) {
            LOGGER.error("[SnapshotStorage] Failed to delete snapshot {} for player {} in world {}", snapshotId, playerId, worldKey, e);
            return false;
        }
    }
    
    /**
     * Deletes all snapshots for a player, across every world key stored in this world's directory.
     */
    public boolean deleteAllSnapshots(UUID playerId) {
        try {
            if (!Files.exists(worldSnapshotDir)) {
                return true;
            }
            Files.list(worldSnapshotDir)
                .filter(Files::isDirectory)
                .forEach(worldKeyDir -> {
                    Path playerDir = worldKeyDir.resolve(playerId.toString());
                    if (Files.exists(playerDir)) {
                        try {
                            Files.walk(playerDir)
                                .sorted(Comparator.reverseOrder())
                                .forEach(path -> {
                                    try {
                                        Files.delete(path);
                                    } catch (IOException e) {
                                        LOGGER.warn("[SnapshotStorage] Failed to delete {}", path);
                                    }
                                });
                        } catch (IOException e) {
                            LOGGER.warn("[SnapshotStorage] Failed to walk {}", playerDir);
                        }
                    }
                });
            LOGGER.debug("[SnapshotStorage] Deleted all snapshots for player {}", playerId);
            return true;
        } catch (IOException e) {
            LOGGER.error("[SnapshotStorage] Failed to delete all snapshots for player {}", playerId, e);
            return false;
        }
    }
    
    /**
     * Lists all snapshot IDs for a player within a specific world key.
     */
    public List<Long> listSnapshots(String worldKey, UUID playerId) {
        Path playerDir = getPlayerDir(worldKey, playerId);
        List<Long> snapshotIds = new ArrayList<>();
        
        if (!Files.exists(playerDir)) {
            return snapshotIds;
        }
        
        try {
            Files.list(playerDir)
                .filter(Files::isRegularFile)
                .map(Path::getFileName)
                .map(Path::toString)
                .forEach(name -> {
                    try {
                        // Filename format: {snapshotId}.enc
                        String idStr = name.substring(0, name.length() - 4);
                        snapshotIds.add(Long.parseLong(idStr));
                    } catch (Exception e) {
                        // Skip invalid filenames
                    }
                });
        } catch (IOException e) {
            LOGGER.error("[SnapshotStorage] Failed to list snapshots for player {} in world {}", playerId, worldKey, e);
        }
        
        return snapshotIds;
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
     * Gets the world-key-scoped directory (hash of the world key, same scheme as CooldownStorage,
     * to avoid filesystem issues with special characters).
     */
    private Path getWorldKeyDir(String worldKey) {
        String worldKeyHash = Integer.toHexString(worldKey.hashCode());
        return worldSnapshotDir.resolve(worldKeyHash);
    }

    private Path getPlayerDir(String worldKey, UUID playerId) {
        return getWorldKeyDir(worldKey).resolve(playerId.toString());
    }

    /**
     * Gets the file path for a specific snapshot.
     */
    private Path getSnapshotPath(String worldKey, UUID playerId, long snapshotId) {
        return getPlayerDir(worldKey, playerId).resolve(snapshotId + ".enc");
    }
    
    /**
     * Gets the snapshot directory path (for debugging).
     */
    public Path getSnapshotDirectory() {
        return worldSnapshotDir;
    }
}
