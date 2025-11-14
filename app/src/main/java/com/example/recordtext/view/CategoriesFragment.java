package com.example.recordtext.view;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;

import com.example.recordtext.R;
import com.example.recordtext.model.Category;
import com.example.recordtext.model.dao.CategoryDao;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.skydoves.colorpickerview.ColorPickerDialog;
import com.skydoves.colorpickerview.ColorPickerView;
import com.skydoves.colorpickerview.listeners.ColorEnvelopeListener;
import com.skydoves.colorpickerview.listeners.ColorListener;

import java.util.ArrayList;
import java.util.List;

/**
 * 分类Fragment
 */
public class CategoriesFragment extends Fragment {

    private static final String TAG = "CategoriesFragment";
    private ListView listViewCategories;
    private FloatingActionButton fabAddCategory;
    private CategoryDao categoryDao;
    private List<Category> categories;
    private View rootView;
    private String[] predefinedColors = {
        "#FF5252", "#FF4081", "#E040FB", "#7C4DFF", 
        "#536DFE", "#448AFF", "#40C4FF", "#18FFFF",
        "#64FFDA", "#69F0AE", "#B2FF59", "#EEFF41",
        "#FFD740", "#FFAB40", "#FF6E40"
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        rootView = inflater.inflate(R.layout.fragment_categories, container, false);
        
        // 初始化控件
        listViewCategories = rootView.findViewById(R.id.list_view_categories);
        fabAddCategory = rootView.findViewById(R.id.fab_add_category);
        
        // 初始化DAO
        categoryDao = new CategoryDao(getContext());
        
        // 加载分类数据
        loadCategories();
        
        // 设置添加分类按钮点击事件
        fabAddCategory.setOnClickListener(v -> showAddCategoryDialog());
        
        // 设置列表项点击事件
        listViewCategories.setOnItemClickListener((parent, view1, position, id) -> {
            showEditCategoryDialog(position);
        });
        
        // 处理状态栏内边距
        applyWindowInsets();
        
        return rootView;
    }
    
    /**
     * 处理状态栏内边距
     */
    private void applyWindowInsets() {
        Log.d(TAG, "应用窗口内边距");
        ViewCompat.setOnApplyWindowInsetsListener(rootView, (v, insets) -> {
            int statusBarHeight = insets.getInsets(WindowInsetsCompat.Type.statusBars()).top;
            Log.d(TAG, "状态栏高度: " + statusBarHeight);
            
            // 设置内边距，避免内容被状态栏遮挡
            int paddingLeft = rootView.getPaddingLeft();
            int paddingRight = rootView.getPaddingRight();
            int paddingBottom = rootView.getPaddingBottom();
            rootView.setPadding(paddingLeft, statusBarHeight, paddingRight, paddingBottom);
            
            return insets;
        });
    }

    /**
     * 加载分类数据
     */
    private void loadCategories() {
        try {
            categories = categoryDao.getAllCategories();
            
            if (categories == null) {
                categories = new ArrayList<>();
            }
            
            // 创建自定义适配器，而不是使用SimpleAdapter
            CategoryAdapter categoryAdapter = new CategoryAdapter(getContext(), categories);
            listViewCategories.setAdapter(categoryAdapter);
            
            Log.d(TAG, "成功加载分类数据，数量: " + categories.size());
        } catch (Exception e) {
            Log.e(TAG, "加载分类数据失败", e);
            Toast.makeText(getContext(), "加载分类数据失败: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * 自定义适配器，用于显示分类列表
     */
    private class CategoryAdapter extends android.widget.BaseAdapter {
        private Context context;
        private List<Category> categoryList;
        private LayoutInflater inflater;
        
        public CategoryAdapter(Context context, List<Category> categoryList) {
            this.context = context;
            this.categoryList = categoryList;
            this.inflater = LayoutInflater.from(context);
        }
        
        @Override
        public int getCount() {
            return categoryList.size();
        }
        
        @Override
        public Object getItem(int position) {
            return categoryList.get(position);
        }
        
        @Override
        public long getItemId(int position) {
            return position;
        }
        
        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            ViewHolder holder;
            
            if (convertView == null) {
                convertView = inflater.inflate(R.layout.item_category, parent, false);
                holder = new ViewHolder();
                holder.colorView = convertView.findViewById(R.id.view_category_color);
                holder.nameTextView = convertView.findViewById(R.id.tv_category_name);
                convertView.setTag(holder);
            } else {
                holder = (ViewHolder) convertView.getTag();
            }
            
            Category category = categoryList.get(position);
            
            try {
                // 设置分类颜色
                GradientDrawable bgShape = (GradientDrawable) holder.colorView.getBackground();
                bgShape.setColor(Color.parseColor(category.getColor()));
            } catch (Exception e) {
                Log.e(TAG, "解析颜色失败: " + category.getColor(), e);
                // 出错时使用默认橙色
                GradientDrawable bgShape = (GradientDrawable) holder.colorView.getBackground();
                bgShape.setColor(Color.parseColor("#FF9800"));
            }
            
            // 设置分类名称
            holder.nameTextView.setText(category.getName());
            
            return convertView;
        }
        
        private class ViewHolder {
            View colorView;
            TextView nameTextView;
        }
    }

    /**
     * 生成随机颜色
     */
    private String getRandomColor() {
        int index = (int)(Math.random() * predefinedColors.length);
        return predefinedColors[index];
    }

    /**
     * 显示添加分类对话框
     */
    private void showAddCategoryDialog() {
        View dialogView = LayoutInflater.from(getContext()).inflate(R.layout.dialog_add_category, null);
        EditText etCategoryName = dialogView.findViewById(R.id.et_category_name);
        Button btnColorPicker = dialogView.findViewById(R.id.btn_color_picker);
        
        // 默认颜色
        final String[] selectedColor = {getRandomColor()};
        btnColorPicker.setBackgroundColor(Color.parseColor(selectedColor[0]));
        
        // 设置颜色选择按钮点击事件
        btnColorPicker.setOnClickListener(v -> {
            // 使用 ColorPickerDialog 显示颜色选择器
            new ColorPickerDialog.Builder(requireContext())
                    .setTitle("选择颜色")
                    .setPreferenceName("MyColorPickerDialog")
                    .setPositiveButton("确定", (ColorEnvelopeListener) (envelope, fromUser) -> {
                        // 获取选择的颜色十六进制值
                        String hexColor = "#" + envelope.getHexCode();
                        selectedColor[0] = hexColor;
                        
                        // 设置按钮背景色
                        btnColorPicker.setBackgroundColor(Color.parseColor(hexColor));
                    })
                    .setNegativeButton("取消", (dialogInterface, i) -> {
                        // 取消时使用随机颜色
                        selectedColor[0] = getRandomColor();
                        btnColorPicker.setBackgroundColor(Color.parseColor(selectedColor[0]));
                        dialogInterface.dismiss();
                    })
                    .attachAlphaSlideBar(false) // 不需要透明度滑块
                    .attachBrightnessSlideBar(true) // 需要亮度滑块
                    .setBottomSpace(12) // 底部间距
                    .show();
        });
        
        // 创建对话框
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        builder.setTitle("添加分类");
        builder.setView(dialogView);
        builder.setPositiveButton("添加", (dialog, which) -> {
            String name = etCategoryName.getText().toString().trim();
            if (name.isEmpty()) {
                Toast.makeText(getContext(), "分类名称不能为空", Toast.LENGTH_SHORT).show();
                return;
            }
            
            // 创建新分类
            Category category = new Category(name, selectedColor[0]);
            long result = categoryDao.addCategory(category);
            
            if (result > 0) {
                Toast.makeText(getContext(), "添加成功", Toast.LENGTH_SHORT).show();
                // 刷新列表
                loadCategories();
            } else {
                Toast.makeText(getContext(), "添加失败", Toast.LENGTH_SHORT).show();
            }
        });
        builder.setNegativeButton("取消", null);
        builder.show();
    }

    /**
     * 显示编辑分类对话框
     * @param position 列表位置
     */
    private void showEditCategoryDialog(int position) {
        Category category = categories.get(position);
        
        // 创建对话框
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        builder.setTitle("编辑分类");
        builder.setItems(new String[]{"编辑", "删除"}, (dialog, which) -> {
            if (which == 0) {
                // 编辑分类
                showEditCategoryNameDialog(category);
            } else if (which == 1) {
                // 删除分类
                showDeleteCategoryConfirmDialog(category);
            }
        });
        builder.show();
    }

    /**
     * 显示编辑分类名称对话框
     * @param category 分类对象
     */
    private void showEditCategoryNameDialog(Category category) {
        View dialogView = LayoutInflater.from(getContext()).inflate(R.layout.dialog_add_category, null);
        EditText etCategoryName = dialogView.findViewById(R.id.et_category_name);
        Button btnColorPicker = dialogView.findViewById(R.id.btn_color_picker);
        
        // 设置当前值
        etCategoryName.setText(category.getName());
        btnColorPicker.setBackgroundColor(Color.parseColor(category.getColor()));
        
        // 当前颜色
        final String[] selectedColor = {category.getColor()};
        
        // 设置颜色选择按钮点击事件
        btnColorPicker.setOnClickListener(v -> {
            // 使用 ColorPickerDialog 显示颜色选择器
            new ColorPickerDialog.Builder(requireContext())
                    .setTitle("选择颜色")
                    .setPreferenceName("MyColorPickerDialog")
                    .setPositiveButton("确定", (ColorEnvelopeListener) (envelope, fromUser) -> {
                        // 获取选择的颜色十六进制值
                        String hexColor = "#" + envelope.getHexCode();
                        selectedColor[0] = hexColor;
                        
                        // 设置按钮背景色
                        btnColorPicker.setBackgroundColor(Color.parseColor(hexColor));
                    })
                    .setNegativeButton("取消", (dialogInterface, i) -> dialogInterface.dismiss())
                    .attachAlphaSlideBar(false) // 不需要透明度滑块
                    .attachBrightnessSlideBar(true) // 需要亮度滑块
                    .setBottomSpace(12) // 底部间距
                    .show();
        });
        
        // 创建对话框
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        builder.setTitle("编辑分类");
        builder.setView(dialogView);
        builder.setPositiveButton("保存", (dialog, which) -> {
            String name = etCategoryName.getText().toString().trim();
            if (name.isEmpty()) {
                Toast.makeText(getContext(), "分类名称不能为空", Toast.LENGTH_SHORT).show();
                return;
            }
            
            // 更新分类
            category.setName(name);
            category.setColor(selectedColor[0]);
            boolean result = categoryDao.updateCategory(category);
            
            if (result) {
                Toast.makeText(getContext(), "更新成功", Toast.LENGTH_SHORT).show();
                // 刷新列表
                loadCategories();
            } else {
                Toast.makeText(getContext(), "更新失败", Toast.LENGTH_SHORT).show();
            }
        });
        builder.setNegativeButton("取消", null);
        builder.show();
    }

    /**
     * 显示删除分类确认对话框
     * @param category 分类对象
     */
    private void showDeleteCategoryConfirmDialog(Category category) {
        // 先检查分类下是否有笔记
        if (categoryDao.hasNotes(category.getId())) {
            // 如果有笔记，提示用户不能删除
            AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
            builder.setTitle("无法删除");
            builder.setMessage("该分类下有笔记，不能删除。请先删除该分类下的所有笔记，或将笔记移动到其他分类。");
            builder.setPositiveButton("确定", null);
            builder.show();
            return;
        }
        
        // 如果没有笔记，显示确认删除对话框
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        builder.setTitle("删除分类");
        builder.setMessage("确定要删除分类\"" + category.getName() + "\"吗？");
        builder.setPositiveButton("删除", (dialog, which) -> {
            boolean result = categoryDao.deleteCategory(category.getId());
            if (result) {
                Toast.makeText(getContext(), "删除成功", Toast.LENGTH_SHORT).show();
                // 刷新列表
                loadCategories();
            } else {
                Toast.makeText(getContext(), "删除失败", Toast.LENGTH_SHORT).show();
            }
        });
        builder.setNegativeButton("取消", null);
        builder.show();
    }

    @Override
    public void onResume() {
        super.onResume();
        // 刷新分类列表
        loadCategories();
    }
} 