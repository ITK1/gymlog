package com.example.gymlog;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import java.util.ArrayList;

public class AttendanceAdapter extends ArrayAdapter<AttendanceItem> {

    public AttendanceAdapter(Context context, ArrayList<AttendanceItem> list) {
        super(context, 0, list);
    }

    @NonNull
    @Override
    public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
        // Kiểm tra xem view có được tái sử dụng không, nếu không thì nạp layout mới
        if (convertView == null) {
            convertView = LayoutInflater.from(getContext()).inflate(R.layout.item_attendance, parent, false);
        }

        // Lấy dữ liệu tại vị trí hiện tại
        AttendanceItem item = getItem(position);

        // Ánh xạ View
        TextView tvDate = convertView.findViewById(R.id.tvDate);
        TextView tvNote = convertView.findViewById(R.id.tvNote);
        ImageView imgStatus = convertView.findViewById(R.id.imgStatus);

        // Gán dữ liệu
        if (item != null) {
            tvDate.setText(item.getDate());
            tvNote.setText(item.getStatus());

            // Xử lý màu sắc dựa trên trạng thái
            if (item.isPresent()) {
                // CÓ MẶT -> MÀU XANH
                imgStatus.setImageResource(android.R.drawable.checkbox_on_background);
                imgStatus.setColorFilter(Color.parseColor("#4CAF50")); // Xanh lá
                tvNote.setTextColor(Color.parseColor("#4CAF50"));
            } else {
                // VẮNG -> MÀU ĐỎ HOẶC CAM
                if (item.getStatus().contains("Hôm nay")) {
                    // Hôm nay chưa tập -> Màu Cam
                    imgStatus.setImageResource(android.R.drawable.ic_menu_help);
                    imgStatus.setColorFilter(Color.parseColor("#FF9800"));
                    tvNote.setTextColor(Color.parseColor("#FF9800"));
                } else {
                    // Quá khứ bỏ tập -> Màu Đỏ
                    imgStatus.setImageResource(android.R.drawable.ic_delete);
                    imgStatus.setColorFilter(Color.parseColor("#F44336")); // Đỏ
                    tvNote.setTextColor(Color.parseColor("#F44336"));
                }
            }
        }

        return convertView;
    }
}