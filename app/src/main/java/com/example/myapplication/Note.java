package com.example.myapplication;

public class Note {
    private long id;
    private String title;
    private String subject;
    private String topic;
    private String imagePath;
    private String extractedText;
    private double latitude;
    private double longitude;
    private String folder;
    private long userId;
    private long dateCreated;
    private long dateModified;

    
    public Note() {
        this.dateCreated = System.currentTimeMillis();
        this.dateModified = System.currentTimeMillis();
    }

    public Note(String title, String subject, String topic, String imagePath) {
        this.title = title;
        this.subject = subject;
        this.topic = topic;
        this.imagePath = imagePath;
        this.dateCreated = System.currentTimeMillis();
        this.dateModified = System.currentTimeMillis();
    }

    
    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
        this.dateModified = System.currentTimeMillis();
    }

    public String getSubject() {
        return subject;
    }

    public void setSubject(String subject) {
        this.subject = subject;
        this.dateModified = System.currentTimeMillis();
    }

    public String getTopic() {
        return topic;
    }

    public void setTopic(String topic) {
        this.topic = topic;
        this.dateModified = System.currentTimeMillis();
    }

    public String getImagePath() {
        return imagePath;
    }

    public void setImagePath(String imagePath) {
        this.imagePath = imagePath;
        this.dateModified = System.currentTimeMillis();
    }

    public String getExtractedText() {
        return extractedText;
    }

    public void setExtractedText(String extractedText) {
        this.extractedText = extractedText;
        this.dateModified = System.currentTimeMillis();
    }

    public double getLatitude() {
        return latitude;
    }

    public void setLatitude(double latitude) {
        this.latitude = latitude;
        this.dateModified = System.currentTimeMillis();
    }

    public double getLongitude() {
        return longitude;
    }

    public void setLongitude(double longitude) {
        this.longitude = longitude;
        this.dateModified = System.currentTimeMillis();
    }

    public String getFolder() {
        return (folder != null && !folder.isEmpty()) ? folder : "General";
    }

    public void setFolder(String folder) {
        this.folder = folder;
        this.dateModified = System.currentTimeMillis();
    }

    public long getUserId() {
        return userId;
    }

    public void setUserId(long userId) {
        this.userId = userId;
        this.dateModified = System.currentTimeMillis();
    }

    public long getDateCreated() {
        return dateCreated;
    }

    public void setDateCreated(long dateCreated) {
        this.dateCreated = dateCreated;
    }

    public long getDateModified() {
        return dateModified;
    }

    public void setDateModified(long dateModified) {
        this.dateModified = dateModified;
    }
}
