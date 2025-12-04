package com.example.gymlog;
import java.io.Serializable;

public class Exercise implements Serializable {
    int id;
    String name;
    String reps; // MỚI: Lưu "x20" hoặc "45s"
    byte[] image;
    String videoUrl;
    String category; // MỚI: Full Body, Abs, Chest...

    public Exercise(int id, String name, String reps, byte[] image, String videoUrl, String category) {
        this.id = id;
        this.name = name;
        this.reps = reps;
        this.image = image;
        this.videoUrl = videoUrl;
        this.category = category;
    }

    public int getId() { return id; }
    public String getName() { return name; }
    public String getReps() { return reps; }
    public byte[] getImage() { return image; }
    public String getVideoUrl() { return videoUrl; }
    public String getCategory() { return category; }
}