package com.blobdrive.model;

import lombok.Data;

import java.util.Date;

@Data
public class ShareSettings {

    private boolean isPublic = false;
    private String permissions = "view"; // "view" or "edit"
    private Date expiresAt;
    private String password;
    private boolean requireSignIn = false;
}
