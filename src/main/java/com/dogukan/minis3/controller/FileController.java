package com.dogukan.minis3.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.dogukan.minis3.entity.FileEntity;
import com.dogukan.minis3.service.FileService;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/files")
public class FileController {

    private final FileService fileService;

    public FileController(FileService fileService) {
        this.fileService = fileService;
    }

    @PostMapping
    public ResponseEntity<?> uploadFile(@RequestParam("file") MultipartFile file) {
        FileEntity savedFile = fileService.saveFile(file);

        Map<String, String> response = new HashMap<>();
        response.put("fileId", savedFile.getFileId());
        response.put("fileName", savedFile.getFileName());
        response.put("url", "http://localhost:8080/files/" + savedFile.getFileId());

        return ResponseEntity.ok(response);
    }

    @GetMapping("/{fileId}")
    public ResponseEntity<Resource> downloadFile(@PathVariable String fileId) {
        Resource resource = fileService.loadFileAsResource(fileId);
        FileEntity metadata = fileService.getFileMetadata(fileId);

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(metadata.getContentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + metadata.getFileName() + "\"")
                .body(resource);
    }

    @GetMapping("/{fileId}/metadata")
    public ResponseEntity<FileEntity> getMetadata(@PathVariable String fileId) {
        FileEntity metadata = fileService.getFileMetadata(fileId);
        return ResponseEntity.ok(metadata);
    }
}