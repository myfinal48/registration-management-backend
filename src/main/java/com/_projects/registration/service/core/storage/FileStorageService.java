package com._projects.registration.service.core.storage;

import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.GetObjectArgs;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.InputStreamResource;
import java.io.InputStream;
import org.apache.commons.io.FilenameUtils;


@Service
public class FileStorageService {
    @Value("${minio.bucket-name}")
    private String bucketName;

    private final MinioClient minioClient;

    @Autowired
    public FileStorageService(MinioClient minioClient) {
        this.minioClient = minioClient;
    }

    public String saveFile(MultipartFile file, Long userId, String documentType) {
        try {
            String originalName = file.getOriginalFilename();
            String safeName = FilenameUtils.getName(originalName).replaceAll("[^a-zA-Z0-9._-]", "_");
            if (safeName.length() > 100) safeName = safeName.substring(safeName.length() - 100);
            String cleanFileName = documentType + "/user_" + userId + "/" + System.currentTimeMillis() + "_" + safeName;
            minioClient.putObject(
                    PutObjectArgs.builder()
                            .bucket(bucketName)
                            .object(cleanFileName)
                            .stream(file.getInputStream(), file.getSize(), -1)
                            .contentType(file.getContentType())
                            .build()
            );
            return cleanFileName;
        } catch (Exception e) {
            throw new RuntimeException("Erreur lors de l'enregistrement du fichier dans MinIO", e);
        }
    }

    public Resource getFileAsResource(String filePath) {
        try {
            InputStream inputStream = minioClient.getObject(
                    GetObjectArgs.builder()
                            .bucket(bucketName)
                            .object(filePath)
                            .build()
            );
            return new InputStreamResource(inputStream);
        } catch (Exception e) {
            throw new RuntimeException("Erreur de lecture du fichier depuis MinIO: " + filePath, e);
        }
    }
}