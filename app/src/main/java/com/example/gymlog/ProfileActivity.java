package com.example.gymlog;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.drawable.BitmapDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class ProfileActivity extends AppCompatActivity {

    // Khai báo biến
    TextView tvUsername, tvRole, tvTotalWorkouts, tvTotalMinutes, tvTotalCalories, tvBMIResult;
    TextView tvWaterCount;
    ProgressBar progressWater;
    Button btnAddWater, btnMinusWater;
    EditText edtWeight, edtHeight;
    Button btnUpdateBMI, btnChangePass;
    ListView lvAttendance;

    // Biến cho Avatar & Background
    ImageButton btnEditAvatar;
    Button btnChangeBg;
    ImageView imgAvatar;
    LinearLayout rootLayout;

    GymDatabaseHelper db;
    String currentUser;
    int userId;

    // Bộ chọn ảnh
    ActivityResultLauncher<String> avatarPicker;
    ActivityResultLauncher<String> bgPicker;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        db = new GymDatabaseHelper(this);
        currentUser = getIntent().getStringExtra("USERNAME");

        initViews();
        tvUsername.setText(currentUser);
        userId = db.getUserId(currentUser);

        // Load tất cả dữ liệu
        loadStatistics();
        loadBodyStats();
        loadAttendance();
        loadWaterData();
        loadAvatar();
        loadBackground();

        // 1. SETUP CHỌN AVATAR
        avatarPicker = registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
            if (uri != null) {
                try {
                    InputStream is = getContentResolver().openInputStream(uri);
                    Bitmap bitmap = BitmapFactory.decodeStream(is);
                    // Nén và lưu vào DB (BLOB)
                    byte[] bytes = getBytesFromBitmap(bitmap, 400); // 400px cho avatar
                    db.updateUserAvatar(userId, bytes);
                    imgAvatar.setImageBitmap(bitmap);
                    Toast.makeText(this, "Đã đổi Avatar!", Toast.LENGTH_SHORT).show();
                } catch (Exception e) { e.printStackTrace(); }
            }
        });
        btnEditAvatar.setOnClickListener(v -> avatarPicker.launch("image/*"));

        // 2. SETUP CHỌN HÌNH NỀN
        bgPicker = registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
            if (uri != null) {
                try {
                    InputStream is = getContentResolver().openInputStream(uri);
                    Bitmap bitmap = BitmapFactory.decodeStream(is);
                    // Lưu file vào bộ nhớ trong
                    saveBackgroundInternal(bitmap);
                    // Set nền ngay lập tức
                    rootLayout.setBackground(new BitmapDrawable(getResources(), bitmap));
                    Toast.makeText(this, "Đã đổi hình nền!", Toast.LENGTH_SHORT).show();
                } catch (Exception e) { e.printStackTrace(); }
            }
        });
        btnChangeBg.setOnClickListener(v -> bgPicker.launch("image/*"));

        // 3. BMI
        btnUpdateBMI.setOnClickListener(v -> {
            String wStr = edtWeight.getText().toString();
            String hStr = edtHeight.getText().toString();
            if (wStr.isEmpty() || hStr.isEmpty()) {
                Toast.makeText(this, "Nhập đủ thông tin!", Toast.LENGTH_SHORT).show();
                return;
            }
            int weight = Integer.parseInt(wStr);
            int height = Integer.parseInt(hStr);
            db.updateBodyStats(userId, weight, height);
            calculateBMI(weight, height);
            Toast.makeText(this, "Đã cập nhật!", Toast.LENGTH_SHORT).show();
        });

        // 4. NƯỚC UỐNG
        btnAddWater.setOnClickListener(v -> updateWater(250));
        btnMinusWater.setOnClickListener(v -> updateWater(-250));

        // 5. LỊCH SỬ CHI TIẾT
        lvAttendance.setOnItemClickListener((parent, view, position, id) -> {
            AttendanceItem item = (AttendanceItem) parent.getItemAtPosition(position);
            if (item.isPresent()) showHistoryDetailDialog(item.getDate());
            else Toast.makeText(ProfileActivity.this, "Ngày này nghỉ!", Toast.LENGTH_SHORT).show();
        });

        // 6. ĐỔI MẬT KHẨU
        btnChangePass.setOnClickListener(v -> {
            Intent i = new Intent(ProfileActivity.this, ChangePassActivity.class);
            i.putExtra("USERNAME", currentUser);
            startActivity(i);
        });
    }

    private void initViews() {
        tvUsername = findViewById(R.id.tvUsername);
        tvRole = findViewById(R.id.tvRole);
        tvTotalWorkouts = findViewById(R.id.tvTotalWorkouts);
        tvTotalMinutes = findViewById(R.id.tvTotalMinutes);
        tvTotalCalories = findViewById(R.id.tvTotalCalories);
        tvBMIResult = findViewById(R.id.tvBMIResult);
        edtWeight = findViewById(R.id.edtWeight);
        edtHeight = findViewById(R.id.edtHeight);
        btnUpdateBMI = findViewById(R.id.btnUpdateBMI);
        btnChangePass = findViewById(R.id.btnChangePass);
        lvAttendance = findViewById(R.id.lvAttendance);
        tvWaterCount = findViewById(R.id.tvWaterCount);
        progressWater = findViewById(R.id.progressWater);
        btnAddWater = findViewById(R.id.btnAddWater);
        btnMinusWater = findViewById(R.id.btnMinusWater);

        // Mới thêm
        btnEditAvatar = findViewById(R.id.btnEditAvatar);
        imgAvatar = findViewById(R.id.imgAvatar);
        btnChangeBg = findViewById(R.id.btnChangeBg);
        rootLayout = findViewById(R.id.rootLayout);
    }

    // --- HÌNH ẢNH ---
    private byte[] getBytesFromBitmap(Bitmap bitmap, int maxSize) {
        int w = bitmap.getWidth();
        int h = bitmap.getHeight();
        float ratio = (float)w/h;
        if(ratio>1){w=maxSize;h=(int)(w/ratio);}else{h=maxSize;w=(int)(h*ratio);}
        Bitmap resized = Bitmap.createScaledBitmap(bitmap, w, h, true);
        ByteArrayOutputStream stream = new ByteArrayOutputStream();
        resized.compress(Bitmap.CompressFormat.JPEG, 60, stream);
        return stream.toByteArray();
    }

    private void loadAvatar() {
        byte[] img = db.getUserAvatar(userId);
        if (img != null && img.length > 0) {
            Bitmap bitmap = BitmapFactory.decodeByteArray(img, 0, img.length);
            imgAvatar.setImageBitmap(bitmap);
        }
    }

    private void saveBackgroundInternal(Bitmap bitmap) {
        try {
            Bitmap resized = Bitmap.createScaledBitmap(bitmap, 720, 1280, true);
            File file = new File(getFilesDir(), "bg_profile_" + userId + ".jpg");
            FileOutputStream fos = new FileOutputStream(file);
            resized.compress(Bitmap.CompressFormat.JPEG, 70, fos);
            fos.close();
        } catch (Exception e) { e.printStackTrace(); }
    }

    private void loadBackground() {
        File file = new File(getFilesDir(), "bg_profile_" + userId + ".jpg");
        if(file.exists()){
            Bitmap bitmap = BitmapFactory.decodeFile(file.getAbsolutePath());
            rootLayout.setBackground(new BitmapDrawable(getResources(), bitmap));
        }
    }

    // --- LOGIC CŨ (GIỮ NGUYÊN) ---
    private void loadStatistics() {
        int t = db.getTotalWorkouts(userId);
        tvTotalWorkouts.setText(String.valueOf(t));
        int s = db.getTotalDuration(userId);
        tvTotalMinutes.setText(String.valueOf(s/60));
        tvTotalCalories.setText(String.valueOf(s/60*5));
        String r;
        if(t<5)r="Thành viên Mới"; else if(t<20)r="Hạng Đồng"; else if(t<50)r="Hạng Bạc"; else r="Hạng Vàng";
        tvRole.setText(r);
    }

    private void loadBodyStats() {
        int[] s = db.getBodyStats(userId);
        if(s[0]>0){edtWeight.setText(String.valueOf(s[0])); edtHeight.setText(String.valueOf(s[1])); calculateBMI(s[0],s[1]);}
    }

    private void calculateBMI(int w, int h) {
        float hm=h/100f; float b=w/(hm*hm); String st; int c;
        if(b<18.5){st=" (Thiếu)";c=Color.parseColor("#FFC107");}
        else if(b<24.9){st=" (Chuẩn)";c=Color.parseColor("#4CAF50");}
        else{st=" (Thừa)";c=Color.parseColor("#F44336");}
        tvBMIResult.setText("BMI: "+String.format("%.1f",b)+st);
        tvBMIResult.setTextColor(c);
    }

    private void loadWaterData() {
        SharedPreferences p = getSharedPreferences("GymLogWater", MODE_PRIVATE);
        String d = p.getString("date","");
        String c = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
        int w = 0;
        if(d.equals(c)){w=p.getInt("water_"+userId,0);} else {p.edit().putString("date",c).putInt("water_"+userId,0).apply();}
        updateWaterUI(w);
    }

    private void updateWater(int a) {
        SharedPreferences p = getSharedPreferences("GymLogWater", MODE_PRIVATE);
        int w = p.getInt("water_"+userId,0)+a;
        if(w<0)w=0;
        p.edit().putInt("water_"+userId,w).apply();
        updateWaterUI(w);
    }

    private void updateWaterUI(int a) {
        tvWaterCount.setText(a+" / 2000 ml");
        progressWater.setProgress(a);
        if(a>=2000)tvWaterCount.setTextColor(Color.parseColor("#4CAF50")); else tvWaterCount.setTextColor(Color.parseColor("#2196F3"));
    }

    private void loadAttendance() {
        ArrayList<AttendanceItem> l = new ArrayList<>();
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        for(int i=0;i<7;i++){
            Calendar cal=Calendar.getInstance(); cal.add(Calendar.DATE,-i);
            String d=sdf.format(cal.getTime());
            boolean h=db.checkAttendanceDate(userId,d);
            String s; boolean p=h;
            if(i==0){s=h?"Đã điểm danh!":"Hôm nay chưa tập"; if(!h)p=false;} else{s=h?"Có mặt":"Vắng"; if(!h)p=false;}
            l.add(new AttendanceItem(d,s,p));
        }
        lvAttendance.setAdapter(new AttendanceAdapter(this, l));
    }

    private void showHistoryDetailDialog(String d) {
        ArrayList<String> l=db.getHistoryDetailsByDate(userId,d);
        StringBuilder m=new StringBuilder();
        if(l.isEmpty())m.append("Không có dữ liệu."); else for(String s:l)m.append(s).append("\n\n");
        new AlertDialog.Builder(this).setTitle("Lịch sử "+d).setMessage(m.toString()).setPositiveButton("Đóng",null).show();
    }
}