package com.example.gymlog;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.SystemClock;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager; // Import mới cho Android 12+
import android.widget.Button;
import android.widget.Chronometer;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

public class DetailActivity extends AppCompatActivity {
    TextView tvName;
    ImageView imgDetail;
    Button btnWatchVideo, btnStart, btnStop;
    Chronometer timer;
    Exercise exercise;
    GymDatabaseHelper db;
    String currentUsername;

    // Biến Âm thanh & Rung
    ToneGenerator toneGen;
    Vibrator vibrator;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_detail);

        db = new GymDatabaseHelper(this);
        currentUsername = getIntent().getStringExtra("USERNAME");

        // --- 1. LẤY DỮ LIỆU CHUẨN (FIX LỖI DEPRECATED) ---
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // Cho Android 13 trở lên
            exercise = getIntent().getSerializableExtra("EXERCISE", Exercise.class);
        } else {
            // Cho Android cũ
            exercise = (Exercise) getIntent().getSerializableExtra("EXERCISE");
        }

        // --- 2. KHỞI TẠO RUNG CHUẨN ---
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) { // Android 12+
            VibratorManager vibratorManager = (VibratorManager) getSystemService(Context.VIBRATOR_MANAGER_SERVICE);
            vibrator = vibratorManager.getDefaultVibrator();
        } else {
            vibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
        }

        // Khởi tạo âm thanh
        toneGen = new ToneGenerator(AudioManager.STREAM_MUSIC, 100);

        // Ánh xạ View
        tvName = findViewById(R.id.tvDetailName);
        imgDetail = findViewById(R.id.imgDetail);
        btnWatchVideo = findViewById(R.id.btnWatchVideo);
        timer = findViewById(R.id.timer);
        btnStart = findViewById(R.id.btnStart);
        btnStop = findViewById(R.id.btnStop);

        // --- 3. HIỂN THỊ DỮ LIỆU (CHỐNG NULL) ---
        if (exercise != null) {
            tvName.setText(exercise.getName());
            byte[] img = exercise.getImage();
            if (img != null && img.length > 0) {
                Bitmap bitmap = BitmapFactory.decodeByteArray(img, 0, img.length);
                imgDetail.setImageBitmap(bitmap);
            } else {
                imgDetail.setImageResource(R.drawable.ic_launcher_background);
            }
        } else {
            Toast.makeText(this, "Lỗi tải dữ liệu bài tập!", Toast.LENGTH_SHORT).show();
            finish(); // Đóng màn hình nếu lỗi
            return;
        }

        // Sự kiện xem video
        btnWatchVideo.setOnClickListener(v -> {
            if (exercise.getVideoUrl() != null && !exercise.getVideoUrl().isEmpty()) {
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(exercise.getVideoUrl())));
                } catch (Exception e) {
                    Toast.makeText(this, "Link video bị lỗi hoặc máy không có trình duyệt!", Toast.LENGTH_SHORT).show();
                }
            } else {
                Toast.makeText(this, "Chưa có link video cho bài này", Toast.LENGTH_SHORT).show();
            }
        });

        // NÚT BẮT ĐẦU
        btnStart.setOnClickListener(v -> {
            timer.setBase(SystemClock.elapsedRealtime());
            timer.start();
            toneGen.startTone(ToneGenerator.TONE_PROP_BEEP, 150);
            Toast.makeText(this, "Bắt đầu!", Toast.LENGTH_SHORT).show();
        });

        // NÚT HOÀN THÀNH
        btnStop.setOnClickListener(v -> {
            timer.stop();

            // Âm thanh báo hiệu
            toneGen.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 500);

            // Rung điện thoại (Xử lý đa phiên bản)
            if (vibrator != null && vibrator.hasVibrator()) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(500, VibrationEffect.DEFAULT_AMPLITUDE));
                } else {
                    vibrator.vibrate(500); // Deprecated nhưng vẫn dùng cho máy cũ
                }
            }

            // Tính toán
            long elapsedMillis = SystemClock.elapsedRealtime() - timer.getBase();
            int seconds = (int) (elapsedMillis / 1000);
            double caloriesBurned = seconds * 0.08; // 1 giây ~ 0.08 kcal
            String calStr = String.format("%.1f", caloriesBurned);

            // Lưu vào DB
            int userId = db.getUserId(currentUsername);
            db.saveHistory(userId, exercise.getId(), seconds);

            showFinishDialog(seconds, calStr);
        });
    }

    private void showFinishDialog(int seconds, String calories) {
        new AlertDialog.Builder(this)
                .setTitle("🎉 HOÀN THÀNH!")
                .setMessage("Bài tập: " + exercise.getName() + "\n" +
                        "⏱ Thời gian: " + seconds + " giây\n" +
                        "🔥 Calo: " + calories + " Kcal")
                .setPositiveButton("OK", (dialog, which) -> finish())
                .setCancelable(false)
                .show();
    }
    private void showFinishDialog(int seconds, String calories) {
        // Nội dung tin nhắn muốn khoe
        String shareMessage = "💪 Tôi vừa hoàn thành bài tập " + exercise.getName().toUpperCase() + "!\n" +
                "⏱ Thời gian: " + seconds + " giây\n" +
                "🔥 Đốt cháy: " + calories + " Kcal\n" +
                "📱 Tập cùng tôi trên ứng dụng GYM MASTER!";

        new AlertDialog.Builder(this)
                .setTitle("🎉 HOÀN THÀNH XUẤT SẮC!")
                .setMessage("Bạn vừa tập bài: " + exercise.getName() + "\n\n" +
                        "⏱ Thời gian: " + seconds + " giây\n" +
                        "🔥 Đốt cháy: " + calories + " Kcal\n\n" +
                        "Tuyệt vời! Hãy giữ vững phong độ nhé!")

                // Nút đóng
                .setPositiveButton("ĐÓNG", (dialog, which) -> {
                    finish();
                })

                // NÚT CHIA SẺ (MỚI THÊM)
                .setNeutralButton("CHIA SẺ NGAY", (dialog, which) -> {
                    Intent sendIntent = new Intent();
                    sendIntent.setAction(Intent.ACTION_SEND);
                    sendIntent.putExtra(Intent.EXTRA_TEXT, shareMessage);
                    sendIntent.setType("text/plain");

                    // Mở hộp thoại chọn ứng dụng (Facebook, Zalo, SMS...)
                    Intent shareIntent = Intent.createChooser(sendIntent, "Khoe thành tích qua:");
                    startActivity(shareIntent);

                    // Sau khi chia sẻ xong thì đóng màn hình
                    finish();
                })

                .setCancelable(false) // Không cho bấm ra ngoài
                .setIcon(android.R.drawable.ic_input_add)
                .show();
    }
}
}