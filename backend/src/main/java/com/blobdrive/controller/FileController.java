package com.blobdrive.controller;

import com.blobdrive.dto.ShareSettingsRequest;
import com.blobdrive.model.FileDocument;
import com.blobdrive.repository.FileRepository;
import com.blobdrive.service.AzureBlobService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.*;

/**
 * File controller — mirrors the Node.js fileController.js and fileRoutes.js
 *
 * POST   /api/files           — create file/folder metadata
 * GET    /api/files            — list files (optionally by parentId)
 * GET    /api/files/{id}       — get single file by ID
 * PUT    /api/files/{id}       — update file metadata
 * DELETE /api/files/{id}       — delete file (+ Azure blob)
 * POST   /api/files/upload     — upload file to Azure + save metadata
 * PUT    /api/files/{id}/share — update share settings
 * GET    /api/files/shared/{id} — public access to shared file (no auth)
 */
@RestController
@RequestMapping("/api/files")
public class FileController {

    private static final Logger log = LoggerFactory.getLogger(FileController.class);

    private final FileRepository fileRepository;
    private final AzureBlobService azureBlobService;

    public FileController(FileRepository fileRepository, AzureBlobService azureBlobService) {
        this.fileRepository = fileRepository;
        this.azureBlobService = azureBlobService;
    }

    /**
     * Helper to extract user ID from the authenticated principal.
     */
    @SuppressWarnings("unchecked")
    private String getUserId(Authentication auth) {
        Map<String, String> userDetails = (Map<String, String>) auth.getPrincipal();
        return userDetails.get("id");
    }

    /**
     * POST /api/files — Create file or folder metadata.
     */
    @PostMapping
    public ResponseEntity<?> createFile(@RequestBody FileDocument fileDoc, Authentication auth) {
        try {
            fileDoc.setOwner(getUserId(auth));
            fileDoc.setCreatedAt(new Date());
            fileDoc.setModifiedAt(new Date());
            FileDocument saved = fileRepository.save(fileDoc);
            return ResponseEntity.status(HttpStatus.CREATED).body(saved);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * GET /api/files — Get all files/folders (optionally filtered by parentId).
     */
    @GetMapping
    public ResponseEntity<?> getFiles(@RequestParam(required = false) String parentId, Authentication auth) {
        try {
            String userId = getUserId(auth);
            List<FileDocument> files;
            if (parentId != null) {
                files = fileRepository.findByOwnerAndParentId(userId, parentId);
            } else {
                files = fileRepository.findByOwner(userId);
            }
            return ResponseEntity.ok(files);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * GET /api/files/{id} — Get a single file/folder by ID.
     */
    @GetMapping("/{id}")
    public ResponseEntity<?> getFileById(@PathVariable String id) {
        try {
            var fileOpt = fileRepository.findById(id);
            if (fileOpt.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of("error", "File not found"));
            }
            return ResponseEntity.ok(fileOpt.get());
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * PUT /api/files/{id} — Update file/folder metadata.
     */
    @PutMapping("/{id}")
    public ResponseEntity<?> updateFile(@PathVariable String id, @RequestBody Map<String, Object> updates) {
        try {
            var fileOpt = fileRepository.findById(id);
            if (fileOpt.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of("error", "File not found"));
            }
            FileDocument file = fileOpt.get();

            // Apply updates dynamically
            if (updates.containsKey("name")) file.setName((String) updates.get("name"));
            if (updates.containsKey("type")) file.setType((String) updates.get("type"));
            if (updates.containsKey("mimeType")) file.setMimeType((String) updates.get("mimeType"));
            if (updates.containsKey("size")) file.setSize(((Number) updates.get("size")).longValue());
            if (updates.containsKey("parentId")) file.setParentId((String) updates.get("parentId"));
            if (updates.containsKey("thumbnail")) file.setThumbnail((String) updates.get("thumbnail"));
            if (updates.containsKey("azureBlobUrl")) file.setAzureBlobUrl((String) updates.get("azureBlobUrl"));
            if (updates.containsKey("tags")) {
                @SuppressWarnings("unchecked")
                List<String> tags = (List<String>) updates.get("tags");
                file.setTags(tags);
            }

            file.setModifiedAt(new Date());
            FileDocument saved = fileRepository.save(file);
            return ResponseEntity.ok(saved);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * DELETE /api/files/{id} — Delete file/folder and its Azure blob if applicable.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteFile(@PathVariable String id) {
        try {
            var fileOpt = fileRepository.findById(id);
            if (fileOpt.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of("error", "File not found"));
            }
            FileDocument file = fileOpt.get();
            // Delete from Azure Blob Storage if applicable
            if (file.getAzureBlobUrl() != null && !file.getAzureBlobUrl().isBlank()) {
                azureBlobService.deleteFromAzureBlob(file.getAzureBlobUrl());
            }
            fileRepository.deleteById(id);
            return ResponseEntity.ok(Map.of("message", "File deleted"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * POST /api/files/upload — Upload file to Azure Blob Storage and save metadata.
     */
    @PostMapping("/upload")
    public ResponseEntity<?> uploadFile(@RequestParam("file") MultipartFile file,
                                        @RequestParam(value = "parentId", required = false) String parentId,
                                        @RequestParam(value = "tags", required = false) String tags,
                                        Authentication auth) {
        try {
            if (file.isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of("error", "No file uploaded"));
            }

            String url = azureBlobService.uploadToAzureBlob(file);

            // Validate parentId
            String validParentId = null;
            if (parentId != null && !parentId.isBlank()) {
                // Check if it's a valid MongoDB ObjectId (24 hex chars)
                if (parentId.matches("^[a-fA-F0-9]{24}$")) {
                    validParentId = parentId;
                }
            }

            FileDocument fileDoc = new FileDocument();
            fileDoc.setName(file.getOriginalFilename());
            fileDoc.setType("file");
            fileDoc.setMimeType(file.getContentType());
            fileDoc.setSize(file.getSize());
            fileDoc.setOwner(getUserId(auth));
            fileDoc.setParentId(validParentId);
            fileDoc.setTags(tags != null ? Arrays.asList(tags.split(",")) : new ArrayList<>());
            fileDoc.setAzureBlobUrl(url);

            FileDocument saved = fileRepository.save(fileDoc);
            return ResponseEntity.status(HttpStatus.CREATED).body(saved);
        } catch (Exception e) {
            log.error("File upload error:", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * PUT /api/files/{id}/share — Update share settings.
     */
    @PutMapping("/{id}/share")
    public ResponseEntity<?> updateShareSettings(@PathVariable String id,
                                                  @RequestBody ShareSettingsRequest request) {
        try {
            var fileOpt = fileRepository.findById(id);
            if (fileOpt.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of("error", "File not found"));
            }
            FileDocument file = fileOpt.get();
            file.setShareSettings(request.getShareSettings());
            file.setShared(request.getShareSettings() != null && request.getShareSettings().isPublic());
            FileDocument saved = fileRepository.save(file);
            return ResponseEntity.ok(saved);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * GET /api/files/shared/{id} — Public endpoint to get a shared file by ID.
     * No authentication required, but may enforce requireSignIn.
     */
    @GetMapping("/shared/{id}")
    public ResponseEntity<?> getSharedFile(@PathVariable String id,
                                           @RequestHeader(value = "Authorization", required = false) String authHeader) {
        try {
            var fileOpt = fileRepository.findById(id);
            log.info("[getSharedFile] File: {} ID: {}", fileOpt.isPresent() ? "found" : "not found", id);

            if (fileOpt.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of("error", "File not found"));
            }

            FileDocument file = fileOpt.get();
            log.info("[getSharedFile] isPublic: {} requireSignIn: {}",
                    file.getShareSettings() != null && file.getShareSettings().isPublic(),
                    file.getShareSettings() != null && file.getShareSettings().isRequireSignIn());

            if (file.getShareSettings() == null || !file.getShareSettings().isPublic()) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(Map.of("error", "File is not shared publicly"));
            }

            // Enforce requireSignIn if set
            if (file.getShareSettings().isRequireSignIn()) {
                log.info("[getSharedFile] requireSignIn: true, authHeader: {}", authHeader != null);
                if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                    return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                            .body(Map.of("error", "Authentication required"));
                }
            }

            return ResponseEntity.ok(file);
        } catch (Exception e) {
            log.error("[getSharedFile] Error:", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", e.getMessage()));
        }
    }
}
