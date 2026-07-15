package com.blobdrive.service;

import com.azure.storage.blob.BlobClient;
import com.azure.storage.blob.BlobContainerClient;
import com.azure.storage.blob.BlobServiceClient;
import com.azure.storage.blob.BlobServiceClientBuilder;
import com.azure.storage.blob.models.BlobHttpHeaders;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@Service
public class AzureBlobService {

    private static final Logger log = LoggerFactory.getLogger(AzureBlobService.class);

    @Value("${azure.storage.connection-string:}")
    private String connectionString;

    @Value("${azure.storage.container-name:}")
    private String containerName;

    private BlobContainerClient containerClient;

    @PostConstruct
    public void init() {
        if (connectionString == null || connectionString.isBlank()
                || containerName == null || containerName.isBlank()) {
            log.warn("Azure Blob Storage environment variables are not set. File upload/delete will not work.");
            return;
        }
        BlobServiceClient blobServiceClient = new BlobServiceClientBuilder()
                .connectionString(connectionString)
                .buildClient();
        containerClient = blobServiceClient.getBlobContainerClient(containerName);
        log.info("Azure Blob Storage initialized with container: {}", containerName);
    }

    /**
     * Upload a file to Azure Blob Storage and return the blob URL.
     */
    public String uploadToAzureBlob(MultipartFile file) throws IOException {
        if (containerClient == null) {
            throw new IllegalStateException("Azure Blob Storage is not configured");
        }
        String blobName = System.currentTimeMillis() + "-" + file.getOriginalFilename();
        BlobClient blobClient = containerClient.getBlobClient(blobName);

        blobClient.upload(file.getInputStream(), file.getSize(), true);
        blobClient.setHttpHeaders(new BlobHttpHeaders().setContentType(file.getContentType()));

        return blobClient.getBlobUrl();
    }

    /**
     * Delete a blob from Azure Blob Storage by its URL.
     */
    public void deleteFromAzureBlob(String blobUrl) {
        if (containerClient == null || blobUrl == null || blobUrl.isBlank()) {
            return;
        }
        // Extract blob name from URL
        String[] urlParts = blobUrl.split("/");
        String blobName = urlParts[urlParts.length - 1];
        BlobClient blobClient = containerClient.getBlobClient(blobName);
        blobClient.deleteIfExists();
    }
}
