package com.dogukan.minis3.service;

import com.dogukan.minis3.entity.FileEntity;
import com.dogukan.minis3.repository.FileRepository;
import javax.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

@Service
public class FileService {
    private final FileRepository fileRepository;
    private final Path rootLocation;

    public FileService(FileRepository fileRepository, @Value("${file.upload-dir}") String uploadDir) {
        this.fileRepository = fileRepository;
        this.rootLocation = Paths.get(uploadDir);
    }

    @PostConstruct
    public void init() {
        try {
            Files.createDirectories(rootLocation);
        } catch (IOException e) {
            throw new RuntimeException("Depolama klasörü hazır hale getirilemedi!", e);
        }
    }

    public FileEntity saveFile(MultipartFile file) {
        try {
            if (file.isEmpty()) {
                throw new RuntimeException("Boş dosya yüklenemez!");
            }

            String originalFileName = StringUtils.cleanPath(Objects.requireNonNull(file.getOriginalFilename()));

            if (originalFileName.contains("..")) {
                throw new RuntimeException("Güvenlik hatası: Dosya adı geçersiz karakterler içeriyor! " + originalFileName);
            }

            String fileId = UUID.randomUUID().toString().substring(0, 8);
            String storedFileName = fileId + "_" + originalFileName;

            Path targetLocation = this.rootLocation.resolve(storedFileName).normalize();

            if (!targetLocation.startsWith(this.rootLocation.normalize())) {
                throw new RuntimeException("Güvenlik hatası: Dosya izin verilen klasörün dışına kaydedilemez!");
            }

            Files.copy(file.getInputStream(), targetLocation, StandardCopyOption.REPLACE_EXISTING);

            FileEntity entity = new FileEntity();
            entity.setFileId(fileId);
            entity.setFileName(originalFileName);
            entity.setContentType(file.getContentType());
            entity.setSize(file.getSize());
            entity.setPath(storedFileName);
            entity.setCreatedAt(LocalDateTime.now());

            return fileRepository.save(entity);
        } catch (IOException e) {
            throw new RuntimeException("Dosya kaydedilirken teknik bir hata oluştu!", e);
        }
    }

    public FileEntity getFileMetadata(String fileId) {
        return fileRepository.findByFileId(fileId)
                .orElseThrow(() -> new RuntimeException("Dosya bulunamadı: " + fileId));
    }

    public Resource loadFileAsResource(String fileId) {
        try {
            FileEntity entity = getFileMetadata(fileId);
            Path file = rootLocation.resolve(entity.getPath()).normalize();

            if (!file.startsWith(this.rootLocation.normalize())) {
                throw new RuntimeException("Güvenlik hatası: Dosya erişimi reddedildi!");
            }

            Resource resource = new UrlResource(file.toUri());

            if (resource.exists() || resource.isReadable()) {
                return resource;
            } else {
                throw new RuntimeException("Dosya okunamıyor veya mevcut değil!");
            }
        } catch (MalformedURLException e) {
            throw new RuntimeException("Dosya yolunda hata: " + fileId, e);
        }
    }
}