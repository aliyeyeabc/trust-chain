package com.trustchain.file;

import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.nio.file.Path;

public interface FileStorage {

    StoredFile save(MultipartFile file);

    InputStream open(String storedPath);

    Path resolve(String storedPath);
}
