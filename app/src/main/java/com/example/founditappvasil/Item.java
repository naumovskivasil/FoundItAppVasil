package com.example.founditappvasil;

import java.io.Serializable;

public class Item implements Serializable {
    private long id;
    private final String title;
    private final String category;
    private final String location;
    private final String date;
    private final String description;
    private final String contact;
    private final String imageUri;
    private final String ownerEmail;
    private boolean resolved;

    public Item(String title, String category, String location, String date, String description, String contact) {
        this(-1, title, category, location, date, description, contact, "", "", false);
    }

    public Item(long id, String title, String category, String location, String date,
                String description, String contact, String imageUri, String ownerEmail) {
        this(id, title, category, location, date, description, contact, imageUri, ownerEmail, false);
    }

    public Item(long id, String title, String category, String location, String date,
                String description, String contact, String imageUri, String ownerEmail, boolean resolved) {
        this.id = id;
        this.title = title;
        this.category = category;
        this.location = location;
        this.date = date;
        this.description = description;
        this.contact = contact;
        this.imageUri = imageUri;
        this.ownerEmail = ownerEmail;
        this.resolved = resolved;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getTitle() { return title; }

    public String getCategory() { return category; }

    public String getLocation() { return location; }

    public String getDate() { return date; }

    public String getDescription() { return description; }

    public String getContact() { return contact; }

    public String getImageUri() { return imageUri; }

    public String getOwnerEmail() { return ownerEmail; }

    public boolean isResolved() { return resolved; }
    public void setResolved(boolean resolved) { this.resolved = resolved; }
}