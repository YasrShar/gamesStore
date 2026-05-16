package com.pdftools.app.activities.Scanner;

import java.io.Serializable;

public class ScannedPage implements Serializable {
    private static final long serialVersionUID = 1L;

    private String id;
    private String originalPath;
    private String croppedPath;
    private String processedPath;
    private int rotation;
    private String filterType;
    private long createdAt;

    public ScannedPage(String id, String originalPath, String croppedPath, String processedPath,
                       int rotation, String filterType, long createdAt) {
        this.id = id;
        this.originalPath = originalPath;
        this.croppedPath = croppedPath;
        this.processedPath = processedPath;
        this.rotation = rotation;
        this.filterType = filterType;
        this.createdAt = createdAt;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getOriginalPath() {
        return originalPath;
    }

    public void setOriginalPath(String originalPath) {
        this.originalPath = originalPath;
    }

    public String getCroppedPath() {
        return croppedPath;
    }

    public void setCroppedPath(String croppedPath) {
        this.croppedPath = croppedPath;
    }

    public String getProcessedPath() {
        return processedPath;
    }

    public void setProcessedPath(String processedPath) {
        this.processedPath = processedPath;
    }

    public int getRotation() {
        return rotation;
    }

    public void setRotation(int rotation) {
        this.rotation = rotation;
    }

    public String getFilterType() {
        return filterType;
    }

    public void setFilterType(String filterType) {
        this.filterType = filterType;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }
}
