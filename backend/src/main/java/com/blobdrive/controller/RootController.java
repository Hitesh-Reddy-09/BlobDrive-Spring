package com.blobdrive.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Root controller — mirrors the Node.js app.get('/') health check.
 */
@RestController
public class RootController {

    @GetMapping("/")
    public String root() {
        return "BlobDrive backend is running";
    }
}
