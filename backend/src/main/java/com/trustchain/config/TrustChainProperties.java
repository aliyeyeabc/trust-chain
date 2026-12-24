package com.trustchain.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "trustchain")
public class TrustChainProperties {

    private final FileStorage file = new FileStorage();
    private final Jwt jwt = new Jwt();
    private final Admin admin = new Admin();
    private final Issuer issuer = new Issuer();
    private final Chain chain = new Chain();

    public FileStorage getFile() {
        return file;
    }

    public Jwt getJwt() {
        return jwt;
    }

    public Admin getAdmin() {
        return admin;
    }

    public Issuer getIssuer() {
        return issuer;
    }

    public Chain getChain() {
        return chain;
    }

    public static class FileStorage {
        private String storageDir = "data/files";
        private long maxSizeBytes = 0;

        public String getStorageDir() {
            return storageDir;
        }

        public void setStorageDir(String storageDir) {
            this.storageDir = storageDir;
        }

        public long getMaxSizeBytes() {
            return maxSizeBytes;
        }

        public void setMaxSizeBytes(long maxSizeBytes) {
            this.maxSizeBytes = maxSizeBytes;
        }
    }

    public static class Jwt {
        private String secret = "";
        private long accessTokenMinutes = 30;
        private long refreshTokenDays = 7;

        public String getSecret() {
            return secret;
        }

        public void setSecret(String secret) {
            this.secret = secret;
        }

        public long getAccessTokenMinutes() {
            return accessTokenMinutes;
        }

        public void setAccessTokenMinutes(long accessTokenMinutes) {
            this.accessTokenMinutes = accessTokenMinutes;
        }

        public long getRefreshTokenDays() {
            return refreshTokenDays;
        }

        public void setRefreshTokenDays(long refreshTokenDays) {
            this.refreshTokenDays = refreshTokenDays;
        }
    }

    public static class Admin {
        private String username = "admin";
        private String password = "";

        public String getUsername() {
            return username;
        }

        public void setUsername(String username) {
            this.username = username;
        }

        public String getPassword() {
            return password;
        }

        public void setPassword(String password) {
            this.password = password;
        }
    }

    public static class Issuer {
        private String id = "default-org";
        private String privateKeyPath = "data/keys/issuer-ecdsa.pem";

        public String getId() {
            return id;
        }

        public void setId(String id) {
            this.id = id;
        }

        public String getPrivateKeyPath() {
            return privateKeyPath;
        }

        public void setPrivateKeyPath(String privateKeyPath) {
            this.privateKeyPath = privateKeyPath;
        }
    }

    public static class Chain {
        private boolean enabled = false;
        private String configFile = "data/chain/config.toml";
        private String group = "group0";
        private String contractAddress = "";
        private String abiPath = "classpath:abi/FileEvidence.abi";
        private String binPath = "classpath:bin/FileEvidence.bin";

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public String getConfigFile() {
            return configFile;
        }

        public void setConfigFile(String configFile) {
            this.configFile = configFile;
        }

        public String getGroup() {
            return group;
        }

        public void setGroup(String group) {
            this.group = group;
        }

        public String getContractAddress() {
            return contractAddress;
        }

        public void setContractAddress(String contractAddress) {
            this.contractAddress = contractAddress;
        }

        public String getAbiPath() {
            return abiPath;
        }

        public void setAbiPath(String abiPath) {
            this.abiPath = abiPath;
        }

        public String getBinPath() {
            return binPath;
        }

        public void setBinPath(String binPath) {
            this.binPath = binPath;
        }
    }
}
