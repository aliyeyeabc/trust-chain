package com.trustchain.chain;

import com.trustchain.common.BusinessException;
import com.trustchain.config.TrustChainProperties;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.ECGenParameterSpec;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

@Service
public class EvidenceSigner {

    private final TrustChainProperties properties;
    private PrivateKey privateKey;
    private PublicKey publicKey;

    public EvidenceSigner(TrustChainProperties properties) {
        this.properties = properties;
    }

    public synchronized void init() {
        try {
            Path privatePath = Path.of(properties.getIssuer().getPrivateKeyPath()).toAbsolutePath().normalize();
            Path publicPath = Path.of(privatePath.toString() + ".pub");
            Files.createDirectories(privatePath.getParent());
            if (Files.exists(privatePath) && Files.exists(publicPath)) {
                privateKey = readPrivateKey(privatePath);
                publicKey = readPublicKey(publicPath);
                return;
            }
            KeyPairGenerator generator = KeyPairGenerator.getInstance("EC");
            generator.initialize(new ECGenParameterSpec("secp256r1"));
            KeyPair keyPair = generator.generateKeyPair();
            privateKey = keyPair.getPrivate();
            publicKey = keyPair.getPublic();
            Files.writeString(privatePath, Base64.getEncoder().encodeToString(privateKey.getEncoded()));
            Files.writeString(publicPath, Base64.getEncoder().encodeToString(publicKey.getEncoded()));
        } catch (Exception ex) {
            throw new IllegalStateException("初始化签发密钥失败", ex);
        }
    }

    public String sign(String payload) {
        ensureReady();
        try {
            Signature signature = Signature.getInstance("SHA256withECDSA");
            signature.initSign(privateKey);
            signature.update(payload.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(signature.sign());
        } catch (Exception ex) {
            throw new BusinessException("签发签名失败");
        }
    }

    public boolean verify(String payload, String signatureText) {
        ensureReady();
        try {
            Signature signature = Signature.getInstance("SHA256withECDSA");
            signature.initVerify(publicKey);
            signature.update(payload.getBytes(StandardCharsets.UTF_8));
            return signature.verify(Base64.getDecoder().decode(signatureText));
        } catch (Exception ex) {
            return false;
        }
    }

    public String issuerId() {
        return properties.getIssuer().getId();
    }

    public static String payload(String evidenceNo, String fileHash, int version, String issuerId, long issuedAtEpochSecond) {
        return evidenceNo + "|" + fileHash + "|" + version + "|" + issuerId + "|" + issuedAtEpochSecond;
    }

    private void ensureReady() {
        if (privateKey == null || publicKey == null) {
            init();
        }
    }

    private PrivateKey readPrivateKey(Path path) throws Exception {
        byte[] decoded = Base64.getDecoder().decode(Files.readString(path).trim());
        return KeyFactory.getInstance("EC").generatePrivate(new PKCS8EncodedKeySpec(decoded));
    }

    private PublicKey readPublicKey(Path path) throws Exception {
        byte[] decoded = Base64.getDecoder().decode(Files.readString(path).trim());
        return KeyFactory.getInstance("EC").generatePublic(new X509EncodedKeySpec(decoded));
    }
}
