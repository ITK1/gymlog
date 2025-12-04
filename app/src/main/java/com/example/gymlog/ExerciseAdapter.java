package com.example.gymlog;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast; // Nhớ thêm import Toast
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;

public class ExerciseAdapter extends RecyclerView.Adapter<ExerciseAdapter.ViewHolder> {
    ArrayList<Exercise> list;
    OnItemClickListener listener;
    GymDatabaseHelper db;
    String currentUsername;

    public interface OnItemClickListener {
        void onItemClick(Exercise item);
        void onItemLongClick(Exercise item);
    }

    public ExerciseAdapter(ArrayList<Exercise> list, GymDatabaseHelper db, String username, OnItemClickListener listener) {
        this.list = list;
        this.db = db;
        this.currentUsername = username;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_exercise, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Exercise item = list.get(position);

        // 1. Gán Tên và làm chữ Hoa
        holder.txtName.setText(item.getName().toUpperCase());

        // 2. Gán Reps và Category
        holder.txtReps.setText(item.getReps());
        holder.txtCategory.setText(item.getCategory());

        // 3. Xử lý ảnh từ BLOB
        byte[] img = item.getImage();
        if (img != null && img.length > 0) {
            Bitmap bitmap = BitmapFactory.decodeByteArray(img, 0, img.length);
            holder.imgExercise.setImageBitmap(bitmap);
        } else {
            holder.imgExercise.setImageResource(R.drawable.ic_launcher_background);
        }

        // Lấy ID user hiện tại
        int userId = db.getUserId(currentUsername);

        // --- 4. XỬ LÝ YÊU THÍCH (MỚI THÊM) ---
        // Kiểm tra xem đã thích chưa để hiện icon
        if (db.isFavorite(userId, item.getId())) {
            holder.imgFav.setImageResource(android.R.drawable.star_big_on); // Sao vàng
        } else {
            holder.imgFav.setImageResource(android.R.drawable.star_big_off); // Sao xám
        }

        // Sự kiện bấm vào trái tim/ngôi sao
        holder.imgFav.setOnClickListener(v -> {
            if (db.isFavorite(userId, item.getId())) {
                // Đang thích -> Bấm để bỏ thích
                db.removeFavorite(userId, item.getId());
                holder.imgFav.setImageResource(android.R.drawable.star_big_off);
                Toast.makeText(holder.itemView.getContext(), "Đã bỏ thích", Toast.LENGTH_SHORT).show();
            } else {
                // Chưa thích -> Bấm để thêm thích
                db.addFavorite(userId, item.getId());
                holder.imgFav.setImageResource(android.R.drawable.star_big_on);
                Toast.makeText(holder.itemView.getContext(), "Đã thêm vào Yêu thích", Toast.LENGTH_SHORT).show();
            }
        });
        // -------------------------------------

        // 5. Xử lý Dấu tích xanh (Trạng thái đã tập trong ngày)
        if (db.isDoneToday(userId, item.getId())) {
            holder.imgStatus.setImageResource(android.R.drawable.checkbox_on_background);
            holder.imgStatus.setColorFilter(Color.parseColor("#4CAF50")); // Xanh lá
        } else {
            holder.imgStatus.setImageResource(android.R.drawable.checkbox_off_background);
            holder.imgStatus.setColorFilter(Color.GRAY);
        }

        // 6. Sự kiện Click vào cả dòng (để xem chi tiết)
        holder.itemView.setOnClickListener(v -> listener.onItemClick(item));
        holder.itemView.setOnLongClickListener(v -> {
            listener.onItemLongClick(item);
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return list.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView txtName, txtReps, txtCategory;
        ImageView imgExercise, imgStatus, imgFav; // Thêm imgFav

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            txtName = itemView.findViewById(R.id.txtName);
            txtReps = itemView.findViewById(R.id.txtReps);
            txtCategory = itemView.findViewById(R.id.txtCategory);
            imgExercise = itemView.findViewById(R.id.imgExercise);
            imgStatus = itemView.findViewById(R.id.imgStatus);
            imgFav = itemView.findViewById(R.id.imgFav); // Ánh xạ imgFav từ XML
        }
    }
}