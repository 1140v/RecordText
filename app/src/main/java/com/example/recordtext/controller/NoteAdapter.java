package com.example.recordtext.controller;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.text.TextUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.RecyclerView;

import com.example.recordtext.R;
import com.example.recordtext.model.Category;
import com.example.recordtext.model.Note;
import com.example.recordtext.model.dao.CategoryDao;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * 笔记适配器
 */
public class NoteAdapter extends RecyclerView.Adapter<NoteAdapter.NoteViewHolder> {
    private static final String TAG = "NoteAdapter";
    private Context context;
    private List<Note> noteList;
    private CategoryDao categoryDao;
    private SimpleDateFormat dateFormat;
    private SimpleDateFormat reminderFormat;

    public NoteAdapter(Context context, List<Note> noteList) {
        this.context = context;
        this.noteList = noteList;
        this.categoryDao = new CategoryDao(context);
        this.dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());
        this.reminderFormat = new SimpleDateFormat("MM月dd日 HH:mm", Locale.getDefault());
    }

    @NonNull
    @Override
    public NoteViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_note_new, parent, false);
        return new NoteViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull NoteViewHolder holder, int position) {
        try {
            Note note = noteList.get(position);
            
            // 设置标题和内容
            holder.tvTitle.setText(note.getTitle());
            holder.tvContent.setText(note.getContent());
            
            // 处理图片显示
            if (note.hasImageData()) {
                byte[] imageData = note.getImageData();
                if (imageData != null && imageData.length > 0) {
                    Bitmap bitmap = BitmapFactory.decodeByteArray(imageData, 0, imageData.length);
                    if (bitmap != null) {
                        holder.ivNoteImage.setImageBitmap(bitmap);
                        holder.ivNoteImage.setVisibility(View.VISIBLE);
                    } else {
                        holder.ivNoteImage.setVisibility(View.GONE);
                    }
                } else {
                    holder.ivNoteImage.setVisibility(View.GONE);
                }
            } else if (!TextUtils.isEmpty(note.getImageUri())) {
                // TODO: 使用图片加载库（如Glide）加载图片URI
                holder.ivNoteImage.setVisibility(View.VISIBLE);
            } else {
                holder.ivNoteImage.setVisibility(View.GONE);
            }
            
            // 构建并设置信息文本（类别、更新时间、提醒时间）
            StringBuilder infoBuilder = new StringBuilder();
            
            // 添加分类名称
            try {
                Category category = categoryDao.getCategoryById(note.getCategoryId());
                if (category != null) {
                    infoBuilder.append("[").append(category.getName()).append("] ");
                }
            } catch (Exception e) {
                Log.e(TAG, "获取分类失败", e);
            }
            
            // 添加更新时间
            infoBuilder.append(dateFormat.format(note.getUpdateTime()));
            
            // 如果是待办事项且有提醒时间，显示提醒时间
            if (note.isReminder() && note.getReminderTime() > 0) {
                Date reminderDate = new Date(note.getReminderTime());
                Date now = new Date();
                
                // 判断提醒时间是否已过期（忽略秒和毫秒）
                String reminderStatus;
                Calendar reminderCal = Calendar.getInstance();
                reminderCal.setTime(reminderDate);
                reminderCal.set(Calendar.SECOND, 0);
                reminderCal.set(Calendar.MILLISECOND, 0);
                
                Calendar nowCal = Calendar.getInstance();
                nowCal.setTime(now);
                nowCal.set(Calendar.SECOND, 0);
                nowCal.set(Calendar.MILLISECOND, 0);
                
                if (reminderCal.getTimeInMillis() < nowCal.getTimeInMillis()) {
                    reminderStatus = " [已过期]";
                } else {
                    reminderStatus = " [提醒]";
                }
                
                infoBuilder.append("\n提醒: ").append(reminderFormat.format(reminderDate)).append(reminderStatus);
            }
            
            holder.tvUpdateTime.setText(infoBuilder.toString());
            
            // 设置优先级标识
            int priority = note.getPriority();
            switch (priority) {
                case 1:
                    holder.viewPriority.setBackgroundResource(R.color.priority_low);
                    break;
                case 2:
                    holder.viewPriority.setBackgroundResource(R.color.priority_medium);
                    break;
                case 3:
                    holder.viewPriority.setBackgroundResource(R.color.priority_high);
                    break;
            }
            
            // 设置卡片点击事件
            holder.cardNote.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    try {
                        int clickedPosition = holder.getAdapterPosition();
                        if (clickedPosition != RecyclerView.NO_POSITION) {
                            Note clickedNote = noteList.get(clickedPosition);
                            long noteId = clickedNote.getId();
                            
                            if (noteId <= 0) {
                                Log.e(TAG, "无效的笔记ID: " + noteId);
                                Toast.makeText(context, "无法打开笔记: 无效的ID", Toast.LENGTH_SHORT).show();
                                return;
                            }
                            
                            Log.d(TAG, "点击笔记，标题: " + clickedNote.getTitle() + ", ID: " + noteId);
                            
                            // 跳转到编辑笔记界面
                            Intent intent = new Intent(context, EditNoteActivity.class);
                            intent.putExtra("NOTE_ID", noteId);
                            context.startActivity(intent);
                        } else {
                            Log.e(TAG, "无效的列表位置");
                        }
                    } catch (Exception e) {
                        Log.e(TAG, "打开编辑笔记失败: " + e.getMessage(), e);
                        Toast.makeText(context, "无法打开笔记", Toast.LENGTH_SHORT).show();
                    }
                }
            });
        } catch (Exception e) {
            Log.e(TAG, "绑定视图失败", e);
        }
    }

    @Override
    public int getItemCount() {
        return noteList.size();
    }

    /**
     * 更新笔记列表
     * @param newNoteList 新的笔记列表
     */
    public void updateNotes(List<Note> newNoteList) {
        this.noteList = newNoteList;
        notifyDataSetChanged();
    }

    /**
     * 笔记ViewHolder
     */
    public static class NoteViewHolder extends RecyclerView.ViewHolder {
        CardView cardNote;
        TextView tvTitle, tvContent, tvUpdateTime;
        View viewPriority;
        ImageView ivNoteImage;

        public NoteViewHolder(@NonNull View itemView) {
            super(itemView);
            cardNote = itemView.findViewById(R.id.card_note);
            tvTitle = itemView.findViewById(R.id.tv_note_title);
            tvContent = itemView.findViewById(R.id.tv_note_content);
            tvUpdateTime = itemView.findViewById(R.id.tv_update_time);
            viewPriority = itemView.findViewById(R.id.view_priority);
            ivNoteImage = itemView.findViewById(R.id.iv_note_image);
        }
    }
} 