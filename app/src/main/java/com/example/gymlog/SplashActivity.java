package com.example.gymlog;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import androidx.appcompat.app.AppCompatActivity;

public class SplashActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        // Ẩn thanh Action Bar nếu có để full màn hình đẹp hơn
        if (getSupportActionBar() != null) {
            getSupportActionBar().hide();
        }

        // Dùng Handler để đếm ngược 3 giây
        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            @Override
            public void run() {
                // Chuyển sang màn hình Đăng Nhập
                Intent intent = new Intent(SplashActivity.this, LoginActivity.class);
                startActivity(intent);

                // Đóng SplashActivity lại để user không back về được
                finish();
            }
        }, 3000); // 3000 mili giây = 3 giây
    }
}