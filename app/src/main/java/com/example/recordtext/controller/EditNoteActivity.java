package com.example.recordtext.controller;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.provider.Settings;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.TimePicker;
import android.widget.Toast;
import android.widget.ImageButton;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.bumptech.glide.Glide;
import com.example.recordtext.R;
import com.example.recordtext.model.Category;
import com.example.recordtext.model.Note;
import com.example.recordtext.model.dao.CategoryDao;
import com.example.recordtext.model.dao.NoteDao;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;

/**
 * 编辑笔记活动
 */
public class EditNoteActivity extends BaseActivity {
    private static final String TAG = "EditNoteActivity";
    private static final int REQUEST_IMAGE_PICK = 100;

    private EditText etTitle, etContent;
    private Spinner spinnerCategory;
    private androidx.appcompat.widget.Toolbar toolbar;
    private ImageView ivNoteImage;
    private CheckBox cbTodo;
    private TextView tvReminderTime, tvToolbarTitle;
    private LinearLayout layoutReminderTime, layoutAddImage;
    private ImageButton btnBack, btnDelete, btnSave;
    
    private NoteDao noteDao;
    private CategoryDao categoryDao;
    private Note currentNote;
    private long noteId = -1;
    private List<Category> categories;
    private Uri selectedImageUri = null;
    private Calendar reminderCalendar = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        try {
            setContentView(R.layout.activity_edit_note);

            // 初始化控件
            initViews();
            
            // 初始化DAO
            noteDao = new NoteDao(this);
            categoryDao = new CategoryDao(this);
            
            // 获取传入的笔记ID
            noteId = getIntent().getLongExtra("NOTE_ID", -1);
            
            // 加载分类数据
            loadCategories();
            
            // 如果是编辑已有笔记，则加载笔记数据
            if (noteId != -1) {
                loadNoteData(noteId);
                tvToolbarTitle.setText("编辑笔记");
                btnDelete.setVisibility(View.VISIBLE);
            } else {
                tvToolbarTitle.setText("新建笔记");
                btnDelete.setVisibility(View.GONE);
                // 创建新笔记对象
                currentNote = new Note();
                currentNote.setCreateTime(new Date());
            }

            // 设置保存按钮点击事件
            btnSave.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    saveNote();
                }
            });
            
            // 设置添加图片点击事件
            layoutAddImage.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    openImagePicker();
                }
            });
            
            // 设置设置提醒点击事件
            layoutReminderTime.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showDateTimePicker();
                }
            });
            
            // 设置返回按钮点击事件
            btnBack.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    finish();
                }
            });
            
            // 设置删除按钮点击事件
            btnDelete.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showDeleteConfirmDialog();
                }
            });
            
            // 为底部内容添加内边距，避免被导航栏遮挡
            applyNavigationInsets();
        } catch (Exception e) {
            Log.e(TAG, "onCreate失败", e);
            Toast.makeText(this, "初始化界面失败", Toast.LENGTH_SHORT).show();
            finish();
        }
    }
    
    /**
     * 为底部内容添加内边距，避免被导航栏遮挡
     */
    private void applyNavigationInsets() {
        try {
            View rootView = findViewById(R.id.coordinator_layout);
            if (rootView != null) {
                ViewCompat.setOnApplyWindowInsetsListener(rootView, (v, insets) -> {
                    // 为底部添加内边距，避免内容被导航栏遮挡
                    int navigationBarHeight = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom;
                    View contentLayout = findViewById(R.id.content_layout);
                    if (contentLayout != null) {
                        contentLayout.setPadding(0, 0, 0, navigationBarHeight);
                    }
                    
                    return insets;
                });
            }
        } catch (Exception e) {
            Log.e(TAG, "设置窗口内边距失败", e);
        }
    }

    /**
     * 初始化控件
     */
    private void initViews() {
        etTitle = findViewById(R.id.et_note_title);
        etContent = findViewById(R.id.et_note_content);
        spinnerCategory = findViewById(R.id.spinner_category);
        toolbar = findViewById(R.id.toolbar);
        ivNoteImage = findViewById(R.id.iv_note_image);
        cbTodo = findViewById(R.id.cb_todo);
        tvReminderTime = findViewById(R.id.tv_reminder_time);
        layoutReminderTime = findViewById(R.id.layout_reminder_time);
        layoutAddImage = findViewById(R.id.layout_add_image);
        btnBack = findViewById(R.id.btn_back);
        btnDelete = findViewById(R.id.btn_delete);
        btnSave = findViewById(R.id.btn_save);
        tvToolbarTitle = findViewById(R.id.toolbar_title);
        
        // 设置分类编辑按钮点击事件
        ImageButton btnEditCategory = findViewById(R.id.btn_edit_category);
        btnEditCategory.setOnClickListener(v -> showCategoryOptionsDialog());
        
        // 设置Toolbar背景颜色为主题色
        toolbar.setBackgroundColor(getResources().getColor(R.color.colorPrimary));
    }

    /**
     * 加载分类数据
     */
    private void loadCategories() {
        try {
            categories = categoryDao.getAllCategories();
            
            // 确保分类列表不为空
            if (categories == null || categories.isEmpty()) {
                Log.w(TAG, "没有找到分类数据");
                categories = new ArrayList<>();
                Category defaultCategory = new Category();
                defaultCategory.setId(1);
                defaultCategory.setName("默认");
                defaultCategory.setColor("#2196F3");
                categories.add(defaultCategory);
            }
            
            // 准备分类名称列表
            List<String> categoryNames = new ArrayList<>();
            for (Category category : categories) {
                categoryNames.add(category.getName());
            }
            
            // 使用更简单的适配器设置
            try {
                ArrayAdapter<String> adapter = new ArrayAdapter<>(
                        this, android.R.layout.simple_spinner_item, categoryNames);
                adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                spinnerCategory.setAdapter(adapter);
                
                // 添加选择监听器
                spinnerCategory.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
                    @Override
                    public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long id) {
                        Log.d(TAG, "分类选择: " + position + ", " + categoryNames.get(position));
                        // 无需额外处理，只需确保不崩溃
                    }

                    @Override
                    public void onNothingSelected(android.widget.AdapterView<?> parent) {
                        Log.d(TAG, "没有选择分类");
                    }
                });
            } catch (Exception e) {
                Log.e(TAG, "设置Spinner适配器失败", e);
                Toast.makeText(this, "设置分类下拉菜单失败", Toast.LENGTH_SHORT).show();
            }
            
        } catch (Exception e) {
            Log.e(TAG, "加载分类数据失败", e);
            Toast.makeText(this, "加载分类失败", Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * 加载笔记数据
     * @param noteId 笔记ID
     */
    private void loadNoteData(long noteId) {
        try {
            // 获取笔记
            currentNote = noteDao.getNoteById(noteId);
            if (currentNote == null) {
                Log.e(TAG, "无法加载ID为 " + noteId + " 的笔记");
                Toast.makeText(this, "无法加载笔记", Toast.LENGTH_SHORT).show();
                finish();
                return;
            }
            
            // 设置标题和内容
            etTitle.setText(currentNote.getTitle() != null ? currentNote.getTitle() : "");
            etContent.setText(currentNote.getContent() != null ? currentNote.getContent() : "");
            
            // 设置分类
            int categoryPosition = getCategoryPosition(currentNote.getCategoryId());
            if (categoryPosition >= 0 && spinnerCategory != null) {
                spinnerCategory.setSelection(categoryPosition);
            }
            
            // 设置是否为待办事项
            cbTodo.setChecked(currentNote.isTodo());
            
            // 设置提醒时间
            if (currentNote.getReminderTime() > 0) {
                reminderCalendar = Calendar.getInstance();
                reminderCalendar.setTimeInMillis(currentNote.getReminderTime());
                updateReminderTimeText();
                Log.d(TAG, "设置提醒时间: " + reminderCalendar.getTime());
            }
            
            // 设置图片
            if (currentNote.getImageUri() != null && !currentNote.getImageUri().isEmpty()) {
                try {
                    selectedImageUri = Uri.parse(currentNote.getImageUri());
                    Log.d(TAG, "图片URI: " + selectedImageUri);
                    
                    // 首先检查是否有图片数据，如果有则优先使用图片数据
                    if (currentNote.hasImageData()) {
                        Log.d(TAG, "使用存储在数据库中的图片数据");
                        loadImageFromData();
                    } else if (selectedImageUri != null) {
                        // 尝试检查URI是否可访问
                        boolean isUriAccessible = false;
                        try {
                            isUriAccessible = isUriAccessible(selectedImageUri);
                        } catch (Exception e) {
                            Log.e(TAG, "检查URI可访问性失败: " + e.getMessage());
                            isUriAccessible = false;
                        }
                        
                        if (isUriAccessible) {
                            // 如果URI可访问，直接通过URI显示图片
                            displayImageFromUri(selectedImageUri);
                        } else {
                            Log.d(TAG, "URI不可访问，尝试替代加载方法");
                            handleInaccessibleImage();
                        }
                    } else {
                        Log.e(TAG, "解析URI失败: " + currentNote.getImageUri());
                        // 如果URI解析失败，尝试从数据库加载图片数据
                        loadImageFromData();
                    }
                } catch (Exception e) {
                    Log.e(TAG, "加载图片失败: " + e.getMessage(), e);
                    // 出现异常时，尝试其他方法加载图片
                    handleInaccessibleImage();
                }
            } else {
                // 如果没有URI但有图片数据，从数据库加载图片
                loadImageFromData();
            }
        } catch (Exception e) {
            Log.e(TAG, "加载笔记数据失败: " + e.getMessage(), e);
            Toast.makeText(this, "加载笔记失败: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            finish();
        }
    }
    
    /**
     * 从笔记对象的图片数据加载图片
     */
    private void loadImageFromData() {
        if (currentNote != null && currentNote.hasImageData()) {
            try {
                byte[] imageData = currentNote.getImageData();
                Log.d(TAG, "从数据库加载图片数据，大小: " + (imageData.length / 1024) + "KB");
                
                // 使用Glide加载图片数据而不是直接解码为Bitmap
                Glide.with(this)
                    .load(imageData)
                    .into(ivNoteImage);
                ivNoteImage.setVisibility(View.VISIBLE);
                Log.d(TAG, "从数据库加载图片成功");
            } catch (Exception e) {
                Log.e(TAG, "加载图片数据失败: " + e.getMessage(), e);
                ivNoteImage.setVisibility(View.GONE);
            }
        } else {
            Log.d(TAG, "笔记没有图片数据");
            ivNoteImage.setVisibility(View.GONE);
        }
    }
    
    /**
     * 打开图片选择器
     */
    private void openImagePicker() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        startActivityForResult(intent, REQUEST_IMAGE_PICK);
    }
    
    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode == RESULT_OK) {
            if (requestCode == REQUEST_IMAGE_PICK && data != null) {
                try {
                    selectedImageUri = data.getData();
                    Log.d(TAG, "选择的图片URI: " + selectedImageUri);
                    
                    // 检查URI是否有效
                    if (selectedImageUri != null) {
                        // 无论URI是否可访问，都尝试读取图片数据并保存
                        saveImageData(selectedImageUri);
                    } else {
                        Toast.makeText(this, "无法获取所选图片", Toast.LENGTH_SHORT).show();
                    }
                } catch (Exception e) {
                    Log.e(TAG, "处理图片选择结果时出错: " + e.getMessage(), e);
                    Toast.makeText(this, "处理图片时出错: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    selectedImageUri = null;
                }
            }
        }
    }
    
    /**
     * 保存图片数据
     */
    private void saveImageData(Uri imageUri) {
        try {
            Log.d(TAG, "开始保存图片数据");
            // 将图片转换为字节数组
            InputStream inputStream = getContentResolver().openInputStream(imageUri);
            if (inputStream != null) {
                try {
                    // 对图片进行压缩处理，减小存储大小
                    Bitmap bitmap = BitmapFactory.decodeStream(inputStream);
                    inputStream.close();
                    
                    if (bitmap != null) {
                        // 根据屏幕宽度调整图片大小，保持比例
                        int maxWidth = 800; // 最大宽度
                        if (bitmap.getWidth() > maxWidth) {
                            float aspectRatio = (float) bitmap.getHeight() / bitmap.getWidth();
                            int newHeight = Math.round(maxWidth * aspectRatio);
                            bitmap = Bitmap.createScaledBitmap(bitmap, maxWidth, newHeight, true);
                        }
                        
                        // 压缩质量
                        ByteArrayOutputStream baos = new ByteArrayOutputStream();
                        bitmap.compress(Bitmap.CompressFormat.JPEG, 70, baos);
                        byte[] imageData = baos.toByteArray();
                        
                        // 检查图片数据大小
                        Log.d(TAG, "图片数据大小: " + (imageData.length / 1024) + "KB");
                        
                        // 如果当前Note对象为空，创建一个新的
                        if (currentNote == null) {
                            currentNote = new Note();
                        }
                        
                        // 设置图片URI和数据
                        currentNote.setImageUri(imageUri.toString());
                        currentNote.setImageData(imageData);
                        
                        // 显示图片
                        ivNoteImage.setImageBitmap(bitmap);
                        ivNoteImage.setVisibility(View.VISIBLE);
                        
                        // 显示成功提示
                        Toast.makeText(this, "图片已添加", Toast.LENGTH_SHORT).show();
                        Log.d(TAG, "图片数据保存成功");
                    } else {
                        Log.e(TAG, "无法解码图片");
                        Toast.makeText(this, "无法处理所选图片", Toast.LENGTH_SHORT).show();
                    }
                } catch (Exception e) {
                    Log.e(TAG, "处理图片数据失败: " + e.getMessage(), e);
                    Toast.makeText(this, "处理图片失败: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    
                    // 尝试使用Glide加载
                    try {
                        Glide.with(this)
                            .load(imageUri)
                            .into(ivNoteImage);
                        ivNoteImage.setVisibility(View.VISIBLE);
                        
                        // 设置图片URI（没有数据）
                        if (currentNote == null) {
                            currentNote = new Note();
                        }
                        currentNote.setImageUri(imageUri.toString());
                        
                        Toast.makeText(this, "图片已添加（仅保存引用）", Toast.LENGTH_SHORT).show();
                    } catch (Exception ex) {
                        Log.e(TAG, "Glide加载图片失败: " + ex.getMessage(), ex);
                    }
                }
            } else {
                Log.e(TAG, "无法打开图片输入流");
                Toast.makeText(this, "无法读取图片数据", Toast.LENGTH_SHORT).show();
            }
        } catch (Exception e) {
            Log.e(TAG, "保存图片数据失败: " + e.getMessage(), e);
            Toast.makeText(this, "保存图片失败: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * 显示日期时间选择器
     */
    private void showDateTimePicker() {
        try {
            final Calendar calendar = Calendar.getInstance();
            // 设置默认时间为当前时间后1小时
            calendar.add(Calendar.HOUR_OF_DAY, 1);
            
            if (reminderCalendar != null) {
                calendar.setTimeInMillis(reminderCalendar.getTimeInMillis());
            }
            
            // 创建一个底部弹出的对话框
            View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_datetime_picker, null);
            final DatePicker datePicker = dialogView.findViewById(R.id.date_picker);
            final TimePicker timePicker = dialogView.findViewById(R.id.time_picker);
            Button btnCancel = dialogView.findViewById(R.id.btn_cancel);
            Button btnOk = dialogView.findViewById(R.id.btn_ok);
            Button btnClear = dialogView.findViewById(R.id.btn_clear);
            
            // 设置当前选中的日期和时间
            datePicker.init(
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH),
                null
            );
            
            timePicker.setIs24HourView(true);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                timePicker.setHour(calendar.get(Calendar.HOUR_OF_DAY));
                timePicker.setMinute(calendar.get(Calendar.MINUTE));
            } else {
                timePicker.setCurrentHour(calendar.get(Calendar.HOUR_OF_DAY));
                timePicker.setCurrentMinute(calendar.get(Calendar.MINUTE));
            }
            
            AlertDialog.Builder builder = new AlertDialog.Builder(this);
            builder.setView(dialogView);
            
            final AlertDialog dialog = builder.create();
            
            // 设置确定按钮
            btnOk.setOnClickListener(v -> {
                int year = datePicker.getYear();
                int month = datePicker.getMonth();
                int day = datePicker.getDayOfMonth();
                
                int hour, minute;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    hour = timePicker.getHour();
                    minute = timePicker.getMinute();
                } else {
                    hour = timePicker.getCurrentHour();
                    minute = timePicker.getCurrentMinute();
                }
                
                Calendar selectedCalendar = Calendar.getInstance();
                selectedCalendar.set(year, month, day, hour, minute, 0);
                selectedCalendar.set(Calendar.MILLISECOND, 0);
                
                // 确保选择的时间在当前时间之后
                if (selectedCalendar.getTimeInMillis() <= System.currentTimeMillis()) {
                    Toast.makeText(EditNoteActivity.this, "提醒时间必须在当前时间之后", Toast.LENGTH_SHORT).show();
                    return;
                }
                
                reminderCalendar = selectedCalendar;
                updateReminderTimeText();
                
                // 设置系统提醒
                scheduleNotification(selectedCalendar.getTimeInMillis());
                
                dialog.dismiss();
            });
            
            // 设置取消按钮
            btnCancel.setOnClickListener(v -> dialog.dismiss());
            
            // 设置清除按钮
            btnClear.setOnClickListener(v -> {
                reminderCalendar = null;
                updateReminderTimeText();
                dialog.dismiss();
                
                // 如果原来有设置提醒，则取消提醒
                if (currentNote != null && currentNote.isReminder()) {
                    cancelNotification();
                }
            });
            
            dialog.show();
        } catch (Exception e) {
            Log.e(TAG, "显示日期时间选择器失败", e);
            Toast.makeText(this, "设置提醒时间失败", Toast.LENGTH_SHORT).show();
        }
    }
    
    /**
     * 设置通知提醒
     * @param timeInMillis 提醒时间（毫秒）
     */
    private void scheduleNotification(long timeInMillis) {
        try {
            Log.d(TAG, "开始设置提醒，时间戳: " + timeInMillis + "，时间: " + new Date(timeInMillis));
            
            // 检查提醒时间是否已过期
            if (timeInMillis <= System.currentTimeMillis()) {
                Log.w(TAG, "提醒时间已过期，跳过设置: " + new Date(timeInMillis));
                Toast.makeText(this, "提醒时间已过期，将不会设置提醒", Toast.LENGTH_SHORT).show();
                return;
            }
            
            AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
            if (alarmManager == null) {
                Log.e(TAG, "AlarmManager不可用");
                return;
            }
            
            // 创建Intent
            Intent intent = new Intent(this, com.example.recordtext.receiver.AlarmReceiver.class);
            
            // 设置要传递的数据
            if (currentNote != null) {
                intent.putExtra("NOTE_ID", currentNote.getId());
                intent.putExtra("NOTE_TITLE", currentNote.getTitle());
                intent.putExtra("NOTE_CONTENT", currentNote.getContent());
                Log.d(TAG, "设置提醒数据: ID=" + currentNote.getId() + ", 标题=" + currentNote.getTitle());
            } else {
                String title = etTitle.getText().toString();
                String content = etContent.getText().toString();
                intent.putExtra("NOTE_TITLE", title);
                intent.putExtra("NOTE_CONTENT", content);
                Log.d(TAG, "设置提醒数据(新笔记): 标题=" + title);
            }
            
            // 添加一个唯一标识，确保Intent不被覆盖
            intent.setAction("com.example.recordtext.ALARM_ACTION");
            intent.setDataAndType(
                Uri.parse("recordtext://alarm/" + System.currentTimeMillis()),
                "application/alarm"
            );
            
            // 使用唯一的requestCode，这样每个提醒都是独立的
            int requestCode;
            if (currentNote != null && currentNote.getId() > 0) {
                requestCode = (int) currentNote.getId();
            } else {
                requestCode = (int) System.currentTimeMillis();
            }
            
            // 确保唤醒设备
            intent.addFlags(Intent.FLAG_INCLUDE_STOPPED_PACKAGES);
            
            // 使用FLAG_IMMUTABLE标志，确保安全性
            PendingIntent pendingIntent = PendingIntent.getBroadcast(
                    this,
                    requestCode,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            );
            
            Log.d(TAG, "准备设置提醒: 时间=" + new Date(timeInMillis) + ", requestCode=" + requestCode 
                  + ", Action=" + intent.getAction() + ", Data=" + intent.getDataString());
            
            // 确保用户已授予精确闹钟权限
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                // 请求精确闹钟权限
                Intent alarmPermissionIntent = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
                startActivity(alarmPermissionIntent);
                
                // 尽可能尝试设置闹钟
                Toast.makeText(this, "需要精确闹钟权限以确保提醒准时触发", Toast.LENGTH_LONG).show();
            }
            
            // 根据Android版本设置闹钟
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                // Android 12及以上，检查是否有权限设置精确闹钟
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(
                            AlarmManager.RTC_WAKEUP,
                            timeInMillis,
                            pendingIntent
                    );
                    Log.d(TAG, "Android 12+: 已设置精确闹钟, 时间=" + new Date(timeInMillis) 
                          + ", Action=" + intent.getAction() 
                          + ", Data=" + intent.getDataString());
                } else {
                    Log.w(TAG, "没有精确闹钟权限，请求用户授权");
                    
                    // 使用普通闹钟作为备选
                    alarmManager.set(
                            AlarmManager.RTC_WAKEUP,
                            timeInMillis,
                            pendingIntent
                    );
                    Log.d(TAG, "Android 12+: 已设置普通闹钟（备选）, 时间=" + new Date(timeInMillis)
                          + ", Action=" + intent.getAction()
                          + ", Data=" + intent.getDataString());
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                // Android 6.0到Android 12
                alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        timeInMillis,
                        pendingIntent
                );
                Log.d(TAG, "Android 6-12: 已设置精确闹钟（允许空闲）, 时间=" + new Date(timeInMillis)
                      + ", Action=" + intent.getAction()
                      + ", Data=" + intent.getDataString());
            } else {
                // 较早的版本
                alarmManager.setExact(
                        AlarmManager.RTC_WAKEUP,
                        timeInMillis,
                        pendingIntent
                );
                Log.d(TAG, "Android <6: 已设置精确闹钟, 时间=" + new Date(timeInMillis)
                      + ", Action=" + intent.getAction()
                      + ", Data=" + intent.getDataString());
            }
            
            Log.d(TAG, "已设置提醒闹钟，时间: " + new Date(timeInMillis).toString());
            Toast.makeText(this, "提醒已设置: " + new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(new Date(timeInMillis)), Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Log.e(TAG, "设置提醒失败: " + e.getMessage(), e);
            Toast.makeText(this, "设置提醒失败: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }
    
    /**
     * 取消提醒
     */
    private void cancelNotification() {
        try {
            if (currentNote == null || !currentNote.isReminder()) {
                return;
            }
            
            AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
            if (alarmManager == null) {
                return;
            }
            
            // 创建与设置时相同的PendingIntent
            Intent intent = new Intent(this, com.example.recordtext.receiver.AlarmReceiver.class);
            PendingIntent pendingIntent = PendingIntent.getBroadcast(
                    this,
                    (int) currentNote.getId(),
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            );
            
            // 取消闹钟
            alarmManager.cancel(pendingIntent);
            Log.d(TAG, "已取消闹钟提醒");
        } catch (Exception e) {
            Log.e(TAG, "取消提醒失败", e);
        }
    }

    /**
     * 更新提醒时间文本
     */
    private void updateReminderTimeText() {
        if (reminderCalendar != null) {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy年MM月dd日 HH:mm", Locale.getDefault());
            tvReminderTime.setText(sdf.format(reminderCalendar.getTime()));
            tvReminderTime.setVisibility(View.VISIBLE);
        } else {
            tvReminderTime.setText("点击设置");
        }
    }

    /**
     * 保存笔记
     */
    private void saveNote() {
        try {
            // 获取用户输入
            String title = etTitle.getText().toString().trim();
            String content = etContent.getText().toString().trim();

            // 基本验证
            if (title.isEmpty()) {
                Toast.makeText(this, "请输入标题", Toast.LENGTH_SHORT).show();
                return;
            }

            if (content.isEmpty()) {
                Toast.makeText(this, "请输入内容", Toast.LENGTH_SHORT).show();
                return;
            }

            // 创建或使用现有笔记对象
            if (currentNote == null) {
                currentNote = new Note();
                currentNote.setCreateTime(new Date());
                Log.d(TAG, "创建新笔记对象");
            } else {
                Log.d(TAG, "更新现有笔记对象: " + currentNote.getId());
            }

            // 设置笔记属性
            currentNote.setTitle(title);
            currentNote.setContent(content);
            
            // 获取选中的分类ID
            int categoryId = 1; // 默认分类ID
            try {
                if (spinnerCategory != null && categories != null && !categories.isEmpty()) {
                    int position = spinnerCategory.getSelectedItemPosition();
                    if (position >= 0 && position < categories.size()) {
                        categoryId = categories.get(position).getId();
                        Log.d(TAG, "选中的分类ID: " + categoryId + ", 位置: " + position);
                    }
                }
            } catch (Exception e) {
                Log.e(TAG, "获取分类ID失败，使用默认分类: " + e.getMessage());
                // 使用默认分类ID (1)
            }
            currentNote.setCategoryId(categoryId);
            
            // 设置优先级（如果有的话，默认为中等优先级）
            currentNote.setPriority(1);
            
            // 设置更新时间
            currentNote.setUpdateTime(new Date());
            
            // 设置是否为待办事项
            currentNote.setTodo(cbTodo.isChecked());
            
            // 设置提醒时间
            if (reminderCalendar != null) {
                currentNote.setReminder(true);
                currentNote.setReminderTime(reminderCalendar.getTimeInMillis());
            } else {
                currentNote.setReminder(false);
                currentNote.setReminderTime(0);
            }

            // 处理图片URI
            if (selectedImageUri != null) {
                try {
                    // 检查URI是否仍然可访问
                    boolean isUriAccessible = false;
                    try (Cursor cursor = getContentResolver().query(selectedImageUri, null, null, null, null)) {
                        isUriAccessible = (cursor != null && cursor.moveToFirst());
                    }

                    if (isUriAccessible) {
                        // 检测是否为MIUI图库URI
                        boolean isMiuiGallery = selectedImageUri.toString().contains("com.miui.gallery");
                        if (isMiuiGallery) {
                            Log.i(TAG, "检测到MIUI图库URI: " + selectedImageUri);
                        }
                        
                        // 保存图片URI
                        currentNote.setImageUri(selectedImageUri.toString());
                        Log.d(TAG, "图片URI已保存: " + selectedImageUri);
                        
                        // 如果图片数据还未设置，尝试读取并设置图片数据
                        if (!currentNote.hasImageData()) {
                            try {
                                InputStream inputStream = getContentResolver().openInputStream(selectedImageUri);
                                if (inputStream != null) {
                                    // 压缩处理图片
                                    Bitmap bitmap = BitmapFactory.decodeStream(inputStream);
                                    inputStream.close();
                                    
                                    // 缩放图片
                                    int maxWidth = 800;
                                    if (bitmap.getWidth() > maxWidth) {
                                        float aspectRatio = (float) bitmap.getHeight() / bitmap.getWidth();
                                        int newHeight = Math.round(maxWidth * aspectRatio);
                                        bitmap = Bitmap.createScaledBitmap(bitmap, maxWidth, newHeight, true);
                                    }
                                    
                                    // 压缩质量并转换为字节数组
                                    ByteArrayOutputStream baos = new ByteArrayOutputStream();
                                    bitmap.compress(Bitmap.CompressFormat.JPEG, 70, baos);
                                    byte[] imageData = baos.toByteArray();
                                    
                                    // 设置图片数据
                                    currentNote.setImageData(imageData);
                                    Log.d(TAG, "图片数据已保存，大小: " + (imageData.length / 1024) + "KB");
                                }
                            } catch (Exception e) {
                                Log.e(TAG, "保存图片数据时出错: " + e.getMessage(), e);
                            }
                        }
                        
                        // 再次尝试获取持久权限（如果之前未成功）
                        try {
                            final int takeFlags = Intent.FLAG_GRANT_READ_URI_PERMISSION;
                            getContentResolver().takePersistableUriPermission(selectedImageUri, takeFlags);
                            Log.d(TAG, "在保存前再次获取了图片的持久权限");
                        } catch (SecurityException e) {
                            // 对于MIUI，这是预期行为，我们仍然保存URI
                            if (isMiuiGallery) {
                                Log.i(TAG, "MIUI图库不支持持久权限，这是正常的: " + e.getMessage());
                                // 向用户提示MIUI的特殊情况
                                Toast.makeText(this, "MIUI图库图片在应用重启后可能无法访问", Toast.LENGTH_LONG).show();
                            } else {
                                Log.w(TAG, "保存时无法获取持久权限: " + e.getMessage());
                            }
                        }
                    } else {
                        Log.w(TAG, "保存时图片URI不可访问，将不保存图片");
                        currentNote.setImageUri(null);
                        // 如果URI不可访问但有图片数据，则保留图片数据
                        if (!currentNote.hasImageData()) {
                            Toast.makeText(this, "图片不可访问，将不包含图片", Toast.LENGTH_SHORT).show();
                        }
                    }
                } catch (Exception e) {
                    Log.e(TAG, "保存图片URI时出错: " + e.getMessage(), e);
                    currentNote.setImageUri(null);
                    // 如果URI出错但有图片数据，则保留图片数据
                    if (!currentNote.hasImageData()) {
                        Toast.makeText(this, "处理图片时出错，将不包含图片", Toast.LENGTH_SHORT).show();
                    }
                }
            } else if (currentNote.getImageUri() != null && !currentNote.getImageUri().isEmpty()) {
                // 如果有原来的图片URI，检查是否仍然可访问
                try {
                    Uri existingUri = Uri.parse(currentNote.getImageUri());
                    boolean isUriAccessible = false;
                    try (Cursor cursor = getContentResolver().query(existingUri, null, null, null, null)) {
                        isUriAccessible = (cursor != null && cursor.moveToFirst());
                    }
                    
                    if (!isUriAccessible) {
                        Log.w(TAG, "原有图片URI不可访问，将移除: " + currentNote.getImageUri());
                        currentNote.setImageUri(null);
                        // 如果URI不可访问但有图片数据，保留图片数据
                        if (!currentNote.hasImageData()) {
                            Toast.makeText(this, "原有图片不再可访问，已移除", Toast.LENGTH_SHORT).show();
                        }
                    }
                } catch (Exception e) {
                    Log.e(TAG, "检查原有图片URI时出错: " + e.getMessage(), e);
                    currentNote.setImageUri(null);
                }
            }

            // 保存到数据库
            boolean success;
            if (noteId == -1) {
                // 创建新笔记
                long newId = noteDao.addNote(currentNote);
                success = newId > 0;
                if (success) {
                    Log.d(TAG, "成功创建新笔记，ID: " + newId);
                    currentNote.setId(newId);
                } else {
                    Log.e(TAG, "创建笔记失败");
                }
            } else {
                // 更新现有笔记
                success = noteDao.updateNote(currentNote);
                if (success) {
                    Log.d(TAG, "成功更新笔记，ID: " + currentNote.getId());
                } else {
                    Log.e(TAG, "更新笔记失败");
                }
            }

            if (success) {
                Toast.makeText(this, noteId == -1 ? "笔记创建成功" : "笔记更新成功", Toast.LENGTH_SHORT).show();
                setResult(RESULT_OK);
                finish();
            } else {
                Toast.makeText(this, "保存失败，请重试", Toast.LENGTH_SHORT).show();
            }
        } catch (Exception e) {
            Log.e(TAG, "保存笔记时发生异常: " + e.getMessage(), e);
            Toast.makeText(this, "保存失败: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        // 不再使用菜单方式
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        // 不再使用菜单方式
        return super.onOptionsItemSelected(item);
    }

    /**
     * 显示删除确认对话框
     */
    private void showDeleteConfirmDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("删除笔记");
        builder.setMessage("确定要删除此笔记吗？");
        builder.setPositiveButton("确定", (dialog, which) -> {
            // 执行删除
            if (noteDao.deleteNote(noteId)) {
                Toast.makeText(EditNoteActivity.this, "删除成功", Toast.LENGTH_SHORT).show();
                finish();
            } else {
                Toast.makeText(EditNoteActivity.this, "删除失败", Toast.LENGTH_SHORT).show();
            }
        });
        builder.setNegativeButton("取消", null);
        builder.show();
    }

    /**
     * 处理无法访问的图片
     */
    private void handleInaccessibleImage() {
        try {
            // 首先尝试从数据库中读取图片数据
            if (currentNote != null && currentNote.hasImageData()) {
                loadImageFromData();
                return;
            }
            
            if (selectedImageUri == null || currentNote == null || currentNote.getImageUri() == null) {
                return;
            }
            
            Log.d(TAG, "尝试替代方法加载不可访问的图片");
            
            // 使用Glide统一处理所有图片加载情况
            try {
                Glide.with(this)
                    .load(selectedImageUri)
                    .error(R.drawable.ic_broken_image) // 加载失败时显示错误图片
                    .into(ivNoteImage);
                ivNoteImage.setVisibility(View.VISIBLE);
                Log.d(TAG, "通过Glide加载图片成功");
                return;
            } catch (Exception e) {
                Log.e(TAG, "Glide加载失败: " + e.getMessage());
            }
            
            // 如果Glide加载失败，尝试从文件系统加载
            try {
                File imgFile = new File(selectedImageUri.getPath());
                if (imgFile.exists()) {
                    Glide.with(this)
                        .load(imgFile)
                        .error(R.drawable.ic_broken_image)
                        .into(ivNoteImage);
                    ivNoteImage.setVisibility(View.VISIBLE);
                    Log.d(TAG, "通过文件路径加载图片成功");
                    return;
                } else {
                    Log.d(TAG, "图片文件不存在: " + selectedImageUri.getPath());
                }
            } catch (Exception e) {
                Log.d(TAG, "文件系统加载失败: " + e.getMessage());
            }
            
            // 图片不可访问，隐藏图片视图
            ivNoteImage.setVisibility(View.GONE);
            Log.d(TAG, "所有图片加载方法都失败，隐藏图片视图");
            
        } catch (Exception e) {
            Log.e(TAG, "处理不可访问图片失败: " + e.getMessage(), e);
            ivNoteImage.setVisibility(View.GONE);
        }
    }

    /**
     * 获取分类在spinner中的位置
     * @param categoryId 分类ID
     * @return 在spinner中的位置，如果未找到则返回-1
     */
    private int getCategoryPosition(int categoryId) {
        if (categories != null && !categories.isEmpty()) {
            for (int i = 0; i < categories.size(); i++) {
                if (categories.get(i).getId() == categoryId) {
                    return i;
                }
            }
        }
        return -1;
    }

    /**
     * 显示分类操作选项对话框
     */
    private void showCategoryOptionsDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("分类操作");
        String[] options = {"编辑当前分类", "删除当前分类", "新建分类"};
        
        builder.setItems(options, (dialog, which) -> {
            Category currentCategory = getCurrentCategory();
            if (currentCategory == null && which != 2) {
                Toast.makeText(this, "请先选择一个分类", Toast.LENGTH_SHORT).show();
                return;
            }
            
            switch (which) {
                case 0: // 编辑当前分类
                    if (currentCategory != null) {
                        showEditCategoryDialog(currentCategory);
                    }
                    break;
                case 1: // 删除当前分类
                    if (currentCategory != null) {
                        showDeleteCategoryConfirmDialog(currentCategory);
                    }
                    break;
                case 2: // 新建分类
                    showAddCategoryDialog();
                    break;
            }
        });
        
        builder.show();
    }

    /**
     * 显示编辑分类对话框
     */
    private void showEditCategoryDialog(Category category) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("编辑分类");
        
        View view = getLayoutInflater().inflate(R.layout.dialog_edit_category, null);
        EditText etCategoryName = view.findViewById(R.id.et_category_name);
        etCategoryName.setText(category.getName());
        
        builder.setView(view);
        builder.setPositiveButton("保存", (dialog, which) -> {
            String newName = etCategoryName.getText().toString().trim();
            if (newName.isEmpty()) {
                Toast.makeText(this, "分类名称不能为空", Toast.LENGTH_SHORT).show();
                return;
            }
            
            category.setName(newName);
            if (categoryDao.updateCategory(category)) {
                Toast.makeText(this, "更新成功", Toast.LENGTH_SHORT).show();
                loadCategories(); // 重新加载分类列表
            } else {
                Toast.makeText(this, "更新失败", Toast.LENGTH_SHORT).show();
            }
        });
        builder.setNegativeButton("取消", null);
        builder.show();
    }

    /**
     * 显示删除分类确认对话框
     */
    private void showDeleteCategoryConfirmDialog(Category category) {
        // 先检查分类下是否有笔记
        if (categoryDao.hasNotes(category.getId())) {
            AlertDialog.Builder builder = new AlertDialog.Builder(this);
            builder.setTitle("无法删除");
            builder.setMessage("该分类下有笔记，不能删除。请先删除该分类下的所有笔记，或将笔记移动到其他分类。");
            builder.setPositiveButton("确定", null);
            builder.show();
            return;
        }
        
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("删除分类");
        builder.setMessage("确定要删除分类\"" + category.getName() + "\"吗？");
        builder.setPositiveButton("删除", (dialog, which) -> {
            if (categoryDao.deleteCategory(category.getId())) {
                Toast.makeText(this, "删除成功", Toast.LENGTH_SHORT).show();
                loadCategories(); // 重新加载分类列表
            } else {
                Toast.makeText(this, "删除失败", Toast.LENGTH_SHORT).show();
            }
        });
        builder.setNegativeButton("取消", null);
        builder.show();
    }

    /**
     * 显示添加分类对话框
     */
    private void showAddCategoryDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("新建分类");
        
        View view = getLayoutInflater().inflate(R.layout.dialog_edit_category, null);
        EditText etCategoryName = view.findViewById(R.id.et_category_name);
        
        builder.setView(view);
        builder.setPositiveButton("保存", (dialog, which) -> {
            String name = etCategoryName.getText().toString().trim();
            if (name.isEmpty()) {
                Toast.makeText(this, "分类名称不能为空", Toast.LENGTH_SHORT).show();
                return;
            }
            
            Category newCategory = new Category();
            newCategory.setName(name);
            newCategory.setColor("#2196F3"); // 默认使用主题色
            
            long id = categoryDao.addCategory(newCategory);
            if (id > 0) {
                Toast.makeText(this, "添加成功", Toast.LENGTH_SHORT).show();
                loadCategories(); // 重新加载分类列表
            } else {
                Toast.makeText(this, "添加失败", Toast.LENGTH_SHORT).show();
            }
        });
        builder.setNegativeButton("取消", null);
        builder.show();
    }

    /**
     * 获取当前选中的分类
     */
    private Category getCurrentCategory() {
        if (spinnerCategory != null && categories != null && !categories.isEmpty()) {
            int position = spinnerCategory.getSelectedItemPosition();
            if (position >= 0 && position < categories.size()) {
                return categories.get(position);
            }
        }
        return null;
    }

    /**
     * 检查URI是否可访问
     */
    private boolean isUriAccessible(Uri uri) {
        try {
            if (uri == null) return false;
            
            // 对于小米图库的特殊URI处理
            if (uri.toString().contains("com.miui.gallery")) {
                Log.d(TAG, "检测到小米图库URI，直接返回false以使用图片数据");
                return false;
            }
            
            // 尝试使用ContentResolver查询
            Cursor cursor = getContentResolver().query(uri, null, null, null, null);
            boolean accessible = (cursor != null);
            if (cursor != null) {
                cursor.close();
            }
            return accessible;
        } catch (Exception e) {
            Log.e(TAG, "检查URI可访问性时出错: " + e.getMessage());
            return false;
        }
    }

    /**
     * 通过URI显示图片
     */
    private void displayImageFromUri(Uri uri) {
        try {
            Glide.with(this)
                 .load(uri)
                 .error(R.drawable.ic_broken_image)
                 .into(ivNoteImage);
            ivNoteImage.setVisibility(View.VISIBLE);
            Log.d(TAG, "通过URI加载图片成功");
        } catch (Exception e) {
            Log.e(TAG, "通过URI显示图片失败: " + e.getMessage());
            // 失败时尝试其他方法
            handleInaccessibleImage();
        }
    }
}