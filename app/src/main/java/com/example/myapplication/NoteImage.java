package com.example.myapplication;

public class NoteImage {
    private long id;
    private long noteId;
    private String imagePath;
    private double latitude;
    private double longitude;
    private long dateCreated;

    public NoteImage() {}

    public NoteImage(long noteId, String imagePath, double latitude, double longitude) {
        this.noteId = noteId;
        this.imagePath = imagePath;
        this.latitude = latitude;
        this.longitude = longitude;
        this.dateCreated = System.currentTimeMillis();
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getNoteId() {
        return noteId;
    }

    public void setNoteId(long noteId) {
        this.noteId = noteId;
    }

    public String getImagePath() {
        return imagePath;
    }

    public void setImagePath(String imagePath) {
        this.imagePath = imagePath;
    }

    public double getLatitude() {
        return latitude;
    }

    public void setLatitude(double latitude) {
        this.latitude = latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    public void setLongitude(double longitude) {
        this.longitude = longitude;
    }

    public long getDateCreated() {
        return dateCreated;
    }

    public void setDateCreated(long dateCreated) {
        this.dateCreated = dateCreated;
    }
}
