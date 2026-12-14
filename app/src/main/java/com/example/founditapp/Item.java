package com.example.founditapp;

import java.io.Serializable;

public class Item implements Serializable {
    public static final String STATUS_ACTIVE = "АКТИВНО";
    public static final String STATUS_RESOLVED = "РЕШЕНО";

    private int id;
    private String title;
    private String description;
    private String category;
    private String date;
    private String location;
    private double latitude;
    private double longitude;
    private String type;
    private String contactInfo;
    private String imageUri;
    private final String ownerEmail;
    private String status;

    public Item(String title, String description, String category, String date,
                String location, String type, String contactInfo) {
        this(0, title, description, category, date, location, 0.0, 0.0, type, contactInfo, "", "", STATUS_ACTIVE);
    }

    public Item(int id, String title, String description, String category, String date,
                String location, double latitude, double longitude,
                String type, String contactInfo, String imageUri) {
        this(id, title, description, category, date, location, latitude, longitude, type, contactInfo, imageUri, "", STATUS_ACTIVE);
    }

    public Item(int id, String title, String description, String category, String date,
                String location, double latitude, double longitude,
                String type, String contactInfo, String imageUri, String ownerEmail) {
        this(id, title, description, category, date, location, latitude, longitude, type, contactInfo, imageUri, ownerEmail, STATUS_ACTIVE);
    }

    public Item(int id, String title, String description, String category, String date,
                String location, double latitude, double longitude,
                String type, String contactInfo, String imageUri, String ownerEmail, String status) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.category = category;
        this.date = date;
        this.location = location;
        this.latitude = latitude;
        this.longitude = longitude;
        this.type = type;
        this.contactInfo = contactInfo;
        this.imageUri = imageUri != null ? imageUri : "";
        this.ownerEmail = ownerEmail != null ? ownerEmail : "";
        this.status = (status != null && !status.trim().isEmpty()) ? status : STATUS_ACTIVE;
    }

    public int getId() { return id; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getCategory() { return category; }
    public String getDate() { return date; }
    public String getLocation() { return location; }
    public double getLatitude() { return latitude; }
    public double getLongitude() { return longitude; }
    public String getType() { return type; }
    public String getContactInfo() { return contactInfo; }
    public String getImageUri() { return imageUri; }
    public String getOwnerEmail() { return ownerEmail; }
    public String getStatus() { return status; }

    public boolean isResolved() {
        return STATUS_RESOLVED.equalsIgnoreCase(status);
    }

    public void setId(int id) { this.id = id; }
    public void setTitle(String title) { this.title = title; }
    public void setDescription(String description) { this.description = description; }
    public void setCategory(String category) { this.category = category; }
    public void setDate(String date) { this.date = date; }
    public void setLocation(String location) { this.location = location; }
    public void setLatitude(double latitude) { this.latitude = latitude; }
    public void setLongitude(double longitude) { this.longitude = longitude; }
    public void setType(String type) { this.type = type; }
    public void setContactInfo(String contactInfo) { this.contactInfo = contactInfo; }
    public void setImageUri(String imageUri) { this.imageUri = imageUri; }

    public void setStatus(String status) { this.status = status; }
}
