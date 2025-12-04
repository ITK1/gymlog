package com.example.gymlog;

import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.drawable.BitmapDrawable;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SearchView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.io.ByteArrayOutputStream;
import java.util.ArrayList;

public class MainActivity extends AppCompatActivity {
    TextView txtWelcome;
    LinearLayout layoutAdminInput;
    EditText edtName, edtVideoLink, edtReps;
    Spinner spinnerCategory;
    SearchView searchView;

    // Thêm nút Fav
    Button btnAdd, btnLogout, btnPickImage, btnProfile, btnFav;
    ImageView imgPreview;
    RecyclerView recyclerView;

    Button btnAll, btnFullBody, btnAbs, btnChest, btnArm, btnLeg;
    String currentCategory = "Tất cả";

    // Biến kiểm tra xem có đang xem danh sách yêu thích không
    boolean isShowOnlyFavorites = false;

    GymDatabaseHelper db;
    ExerciseAdapter adapter;
    ArrayList<Exercise> list;
    String currentRole, currentUser;

    ActivityResultLauncher<String> imagePickerLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // 1. ÁNH XẠ VIEW
        initViews();

        // 2. SETUP SỰ KIỆN CHUYỂN TRANG
        btnProfile.setOnClickListener(v -> {
            Intent i = new Intent(MainActivity.this, ProfileActivity.class);
            i.putExtra("USERNAME", currentUser);
            startActivity(i);
        });

        btnLogout.setOnClickListener(v -> {
            startActivity(new Intent(MainActivity.this, LoginActivity.class));
            finish();
        });

        // 3. LẤY DỮ LIỆU USER
        Intent intent = getIntent();
        currentRole = intent.getStringExtra("ROLE");
        currentUser = intent.getStringExtra("USERNAME");
        if(currentUser == null) currentUser = "admin";

        // 4. SETUP DATABASE & LIST
        db = new GymDatabaseHelper(this);
        list = new ArrayList<>();

        adapter = new ExerciseAdapter(list, db, currentUser, new ExerciseAdapter.OnItemClickListener() {
            @Override
            public void onItemClick(Exercise item) {
                Intent i = new Intent(MainActivity.this, DetailActivity.class);
                i.putExtra("EXERCISE", item);
                i.putExtra("USERNAME", currentUser);
                startActivity(i);
            }
            @Override
            public void onItemLongClick(Exercise item) {
                if ("admin".equals(currentRole)) showDeleteDialog(item);
            }
        });

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        // 5. SETUP SPINNER & FILTER
        String[] cats = {"Full Body", "Abs (Bụng)", "Chest (Ngực)", "Arm (Tay)", "Leg (Chân)"};
        ArrayAdapter<String> catAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, cats);
        spinnerCategory.setAdapter(catAdapter);

        setupFilterButtons();

        // 6. PHÂN QUYỀN
        if ("user".equals(currentRole)) {
            // Ẩn CardView chứa Admin Input
            ((View)layoutAdminInput.getParent()).setVisibility(View.GONE);
            txtWelcome.setText("Welcome: " + currentUser);
        } else {
            txtWelcome.setText("ADMIN PANEL");
        }

        // 7. XỬ LÝ ẢNH
        imagePickerLauncher = registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
            if (uri != null) {
                imgPreview.setImageURI(uri);
                imgPreview.setTag("hasImage");
            }
        });
        btnPickImage.setOnClickListener(v -> imagePickerLauncher.launch("image/*"));

        // 8. THÊM BÀI TẬP
        btnAdd.setOnClickListener(v -> {
            String name = edtName.getText().toString();
            String reps = edtReps.getText().toString();
            String videoUrl = edtVideoLink.getText().toString();
            String category = spinnerCategory.getSelectedItem().toString();

            if (name.isEmpty() || reps.isEmpty()) {
                Toast.makeText(this, "Nhập thiếu thông tin!", Toast.LENGTH_SHORT).show();
                return;
            }
            if (videoUrl.isEmpty()) videoUrl = "https://www.youtube.com";

            byte[] imageBytes = null;
            if (imgPreview.getTag() != null) {
                try {
                    Bitmap bitmap = ((BitmapDrawable) imgPreview.getDrawable()).getBitmap();
                    imageBytes = getBytesFromBitmap(bitmap);
                } catch (Exception e) {}
            } else {
                Toast.makeText(this, "Vui lòng chọn ảnh!", Toast.LENGTH_SHORT).show();
                return;
            }

            if (db.addExercise(name, reps, imageBytes, videoUrl, category)) {
                Toast.makeText(this, "Đã thêm!", Toast.LENGTH_SHORT).show();
                edtName.setText(""); edtReps.setText(""); edtVideoLink.setText("");
                imgPreview.setImageResource(R.drawable.ic_launcher_background);
                imgPreview.setTag(null);
                loadData();
            }
        });

        // 9. TÌM KIẾM
        if (searchView != null) {
            searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
                @Override
                public boolean onQueryTextSubmit(String query) { return false; }

                @Override
                public boolean onQueryTextChange(String newText) {
                    if (newText.isEmpty()) {
                        loadData();
                    } else {
                        list.clear();
                        list.addAll(db.searchExercises(newText));
                        adapter.notifyDataSetChanged();
                    }
                    return true;
                }
            });
        }

        setupNotification();
    }

    private void initViews() {
        txtWelcome = findViewById(R.id.txtWelcome);
        layoutAdminInput = findViewById(R.id.layoutAdminInput);
        edtName = findViewById(R.id.edtExerciseName);
        edtVideoLink = findViewById(R.id.edtVideoLink);
        edtReps = findViewById(R.id.edtReps);
        spinnerCategory = findViewById(R.id.spinnerCategory);
        searchView = findViewById(R.id.searchView);

        btnAdd = findViewById(R.id.btnAdd);
        btnPickImage = findViewById(R.id.btnPickImage);
        imgPreview = findViewById(R.id.imgPreview);
        recyclerView = findViewById(R.id.recyclerView);
        btnLogout = findViewById(R.id.btnLogout);
        btnProfile = findViewById(R.id.btnProfile);

        // Nút lọc
        btnFav = findViewById(R.id.btnFav); // Nút Yêu thích
        btnAll = findViewById(R.id.btnAll);
        btnFullBody = findViewById(R.id.btnFullBody);
        btnAbs = findViewById(R.id.btnAbs);
        btnChest = findViewById(R.id.btnChest);
        btnArm = findViewById(R.id.btnArm);
        btnLeg = findViewById(R.id.btnLeg);
    }

    private void setupFilterButtons() {
        View.OnClickListener listener = v -> {
            Button b = (Button) v;
            String text = b.getText().toString();

            // Nếu bấm nút "Đã lưu"
            if (b.getId() == R.id.btnFav) {
                isShowOnlyFavorites = true;
                Toast.makeText(this, "Danh sách bài tập yêu thích", Toast.LENGTH_SHORT).show();
            } else {
                // Bấm các nút khác
                isShowOnlyFavorites = false;
                if (text.equals("All")) currentCategory = "Tất cả";
                else currentCategory = text;
                Toast.makeText(this, "Đang xem: " + currentCategory, Toast.LENGTH_SHORT).show();
            }

            if(searchView != null) searchView.setQuery("", false);
            loadData();
        };

        btnFav.setOnClickListener(listener);
        btnAll.setOnClickListener(listener);
        btnFullBody.setOnClickListener(listener);
        btnAbs.setOnClickListener(listener);
        btnChest.setOnClickListener(listener);
        btnArm.setOnClickListener(listener);
        btnLeg.setOnClickListener(listener);
    }

    private void loadData() {
        list.clear();
        int userId = db.getUserId(currentUser);
        // Gọi hàm có hỗ trợ Favorites
        list.addAll(db.getExercisesByCategory(currentCategory, userId, isShowOnlyFavorites));
        adapter.notifyDataSetChanged();
    }

    private void setupNotification() {
        try {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                android.app.NotificationChannel channel = new android.app.NotificationChannel(
                        "gym_channel", "Gym Reminder", android.app.NotificationManager.IMPORTANCE_HIGH);
                getSystemService(android.app.NotificationManager.class).createNotificationChannel(channel);
            }
            android.app.AlarmManager alarmManager = (android.app.AlarmManager) getSystemService(ALARM_SERVICE);
            android.content.Intent intentAlarm = new android.content.Intent(this, ReminderReceiver.class);
            android.app.PendingIntent pendingIntent = android.app.PendingIntent.getBroadcast(
                    this, 0, intentAlarm, android.app.PendingIntent.FLAG_IMMUTABLE);
            long time = System.currentTimeMillis() + 10000;
            alarmManager.set(android.app.AlarmManager.RTC_WAKEUP, time, pendingIntent);
        } catch (Exception e) { e.printStackTrace(); }
    }

    private byte[] getBytesFromBitmap(Bitmap bitmap) {
        int maxSize = 600;
        int w = bitmap.getWidth();
        int h = bitmap.getHeight();
        float ratio = (float)w / (float)h;
        if (ratio > 1) { w = maxSize; h = (int) (w / ratio); } else { h = maxSize; w = (int) (h * ratio); }
        Bitmap resized = Bitmap.createScaledBitmap(bitmap, w, h, true);
        ByteArrayOutputStream stream = new ByteArrayOutputStream();
        resized.compress(Bitmap.CompressFormat.JPEG, 50, stream);
        return stream.toByteArray();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadData();
    }

    private void showDeleteDialog(Exercise item) {
        new AlertDialog.Builder(this)
                .setTitle("Xóa?")
                .setMessage("Xóa bài " + item.getName() + "?")
                .setPositiveButton("Xóa", (d, w) -> {
                    db.deleteExercise(item.getId());
                    loadData();
                })
                .setNegativeButton("Hủy", null).show();
    }
}