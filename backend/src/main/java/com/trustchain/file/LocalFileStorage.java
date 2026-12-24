package com.trustchain.file;

import com.trustchain.common.BusinessException;
import com.trustchain.common.HashUtils;
import com.trustchain.config.TrustChainProperties;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.UUID;

@Service
public class LocalFileStorage implements FileStorage {

    private final TrustChainProperties properties;

    public LocalFileStorage(TrustChainProperties properties) {
        this.properties = properties;
    }

    @Override
    public StoredFile save(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("请上传文件");
        }
        long maxSize = properties.getFile().getMaxSizeBytes();
        if (maxSize > 0 && file.getSize() > maxSize) {
            throw new BusinessException("文件超过配置的大小上限");
        }
        try {
            Path root = Path.of(properties.getFile().getStorageDir()).toAbsolutePath().normalize();
            Path dir = root.resolve(LocalDate.now().toString());
            Files.createDirectories(dir);
            String storedName = UUID.randomUUID() + "-" + safeName(file.getOriginalFilename());
            Path target = dir.resolve(storedName);
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
            }
            String sha256;
            try (InputStream in = Files.newInputStream(target)) {
                sha256 = HashUtils.sha256Hex(in);
            }
            return new StoredFile(root.relativize(target).toString().replace('\\', '/'), sha256, Files.size(target));
        } catch (IOException ex) {
            throw new BusinessException("保存文件失败");
        }
    }

    @Override
    public InputStream open(String storedPath) {
        try {
            return Files.newInputStream(resolve(storedPath));
        } catch (IOException ex) {
            throw new BusinessException("读取文件失败");
        }
    }

    @Override
    public Path resolve(String storedPath) {
        Path root = Path.of(properties.getFile().getStorageDir()).toAbsolutePath().normalize();
        Path target = root.resolve(storedPath).normalize();
        if (!target.startsWith(root)) {
            throw new BusinessException("非法文件路径");
        }
        return target;
    }

    private String safeName(String original) {
        if (original == null || original.isBlank()) {
            return "file.bin";
        }
        return original.replaceAll("[\\\\/]+", "_");
    }
}
