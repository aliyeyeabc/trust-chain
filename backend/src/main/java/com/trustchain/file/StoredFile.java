package com.trustchain.file;

public class StoredFile {

    private final String storedPath;
    private final String sha256;
    private final long sizeBytes;

    public StoredFile(String storedPath, String sha256, long sizeBytes) {
        this.storedPath = storedPath;
        this.sha256 = sha256;
        this.sizeBytes = sizeBytes;
    }

    public String getStoredPath() {
        return storedPath;
    }

    public String getSha256() {
        return sha256;
    }

    public long getSizeBytes() {
        return sizeBytes;
    }
}
