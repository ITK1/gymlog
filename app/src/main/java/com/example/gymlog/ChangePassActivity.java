package com.example.gymlog;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

public class ChangePassActivity extends AppCompatActivity {
    EditText edtOld, edtNew;
    Button btnSave, btnCancel;
    GymDatabaseHelper db;
    String currentUser;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_change_pass);

        db = new GymDatabaseHelper(this);
        currentUser = getIntent().getStringExtra("USERNAME");

        edtOld = findViewById(R.id.edtOldPass);
        edtNew = findViewById(R.id.edtNewPass);
        btnSave = findViewById(R.id.btnSavePass);
        btnCancel = findViewById(R.id.btnCancel);

        btnSave.setOnClickListener(v -> {
            String oldP = edtOld.getText().toString();
            String newP = edtNew.getText().toString();

            if (oldP.isEmpty() || newP.isEmpty()) {
                Toast.makeText(this, "Vui lòng nhập đủ thông tin", Toast.LENGTH_SHORT).show();
                return;
            }

            if (db.changePassword(currentUser, oldP, newP)) {
                Toast.makeText(this, "Đổi mật khẩu thành công!", Toast.LENGTH_SHORT).show();
                finish();
            } else {
                Toast.makeText(this, "Mật khẩu cũ không đúng!", Toast.LENGTH_SHORT).show();
            }
        });

        btnCancel.setOnClickListener(v -> finish());
    }
}