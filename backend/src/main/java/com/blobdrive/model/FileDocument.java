package com.blobdrive.model;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

@Data
@Document(collection = "files")
public class FileDocument {

    @Id
    private String id;

    private String name;

    private String type; // "file" or "folder"

    private String mimeType;

    private long size = 0;

    private Date createdAt = new Date();

    private Date modifiedAt = new Date();

    private String owner;

    private String parentId;

    private boolean isShared = false;

    private ShareSettings shareSettings = new ShareSettings();

    private String thumbnail;

    private List<String> tags = new ArrayList<>();

    private String azureBlobUrl;
}
