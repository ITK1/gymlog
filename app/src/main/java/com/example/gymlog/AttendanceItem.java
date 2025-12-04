package com.example.gymlog;

public class AttendanceItem {
    private String date;
    private String status; // Ví dụ: "Có mặt", "Vắng"
    private boolean isPresent; // true = xanh, false = đỏ

    public AttendanceItem(String date, String status, boolean isPresent) {
        this.date = date;
        this.status = status;
        this.isPresent = isPresent;
    }

    public String getDate() { return date; }
    public String getStatus() { return status; }
    public boolean isPresent() { return isPresent; }
}