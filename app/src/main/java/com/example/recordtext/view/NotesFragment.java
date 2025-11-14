package com.example.recordtext.view;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.Log;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.StaggeredGridLayoutManager;

import com.example.recordtext.R;
import com.example.recordtext.controller.EditNoteActivity;
import com.example.recordtext.controller.NoteAdapter;
import com.example.recordtext.model.Note;
import com.example.recordtext.model.dao.NoteDao;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * 笔记列表Fragment
 */
public class NotesFragment extends Fragment {

    private static final String TAG = "NotesFragment";
    private RecyclerView notesRecyclerView;
    private NoteAdapter noteAdapter;
    private NoteDao noteDao;
    private FloatingActionButton fabAddNote;
    private List<Note> currentNoteList;
    private String currentSortOrder = "更新时间"; // 默认排序方式
    private String currentSearchQuery = ""; // 当前搜索关键词
    private EditText etSearch;
    private ImageView btnClearSearch;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_notes, container, false);
        
        // 初始化视图
        initViews(view);
        
        // 初始化DAO
        noteDao = new NoteDao(requireContext());
        
        // 设置笔记列表
        setupNotesList();
        
        // 设置添加笔记按钮点击事件
        fabAddNote.setOnClickListener(view1 -> {
            Intent intent = new Intent(requireContext(), EditNoteActivity.class);
            startActivity(intent);
        });
        
        // 设置搜索功能
        setupSearch();
        
        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        // 每次恢复时刷新笔记列表
        refreshNotesList();
    }
    
    /**
     * 初始化视图
     */
    private void initViews(View view) {
        notesRecyclerView = view.findViewById(R.id.recycler_view_notes);
        fabAddNote = view.findViewById(R.id.fab_add_note);
        etSearch = view.findViewById(R.id.et_search);
        btnClearSearch = view.findViewById(R.id.btn_clear_search);
    }
    
    /**
     * 设置搜索功能
     */
    private void setupSearch() {
        // 设置输入文本监听器，实现实时搜索
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                String query = s.toString().trim();
                currentSearchQuery = query;
                
                // 根据输入内容控制清除按钮的显示
                btnClearSearch.setVisibility(query.isEmpty() ? View.GONE : View.VISIBLE);
                
                // 实时搜索
                performSearch(query);
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
        
        // 设置输入法搜索按钮监听
        etSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                performSearch(etSearch.getText().toString().trim());
                return true;
            }
            return false;
        });
        
        // 设置清除按钮点击事件
        btnClearSearch.setOnClickListener(v -> {
            etSearch.setText("");
            currentSearchQuery = "";
            refreshNotesList();
            btnClearSearch.setVisibility(View.GONE);
        });
    }
    
    /**
     * 执行搜索
     */
    private void performSearch(String query) {
        if (TextUtils.isEmpty(query)) {
            // 如果搜索关键词为空，显示全部笔记
            refreshNotesList();
        } else {
            // 否则执行搜索
            List<Note> searchResults = noteDao.searchNotes(query);
            currentNoteList = searchResults;
            
            // 应用当前排序
            applySorting(currentNoteList);
            
            // 更新适配器
            noteAdapter.updateNotes(currentNoteList);
            Log.d(TAG, "搜索结果数量: " + currentNoteList.size() + ", 关键词: " + query);
        }
    }
    
    /**
     * 设置笔记列表
     */
    private void setupNotesList() {
        // 获取所有笔记
        currentNoteList = noteDao.getAllNotes();
        
        // 设置布局管理器为瀑布流
        StaggeredGridLayoutManager layoutManager = new StaggeredGridLayoutManager(2, StaggeredGridLayoutManager.VERTICAL);
        notesRecyclerView.setLayoutManager(layoutManager);
        
        // 设置适配器
        noteAdapter = new NoteAdapter(requireContext(), currentNoteList);
        notesRecyclerView.setAdapter(noteAdapter);
    }
    
    /**
     * 刷新笔记列表
     */
    public void refreshNotesList() {
        try {
            if (noteDao != null && noteAdapter != null) {
                // 如果有搜索关键词，则显示搜索结果
                if (!currentSearchQuery.isEmpty()) {
                    currentNoteList = noteDao.searchNotes(currentSearchQuery);
                } else {
                    // 否则显示所有笔记
                    currentNoteList = noteDao.getAllNotes();
                }
                
                // 应用当前排序
                applySorting(currentNoteList);
                
                // 更新适配器
                noteAdapter.updateNotes(currentNoteList);
                Log.d(TAG, "笔记列表已刷新，数量: " + currentNoteList.size());
            }
        } catch (Exception e) {
            Log.e(TAG, "刷新笔记列表失败", e);
        }
    }
    
    /**
     * 显示排序选项对话框
     */
    public void showSortOptionsDialog() {
        try {
            String[] sortOptions = {"更新时间", "创建时间", "标题", "优先级"};
            androidx.appcompat.app.AlertDialog.Builder builder = new androidx.appcompat.app.AlertDialog.Builder(requireContext());
            builder.setTitle("排序方式");
            
            // 找到当前排序方式的索引
            int currentSortIndex = 0;
            for (int i = 0; i < sortOptions.length; i++) {
                if (sortOptions[i].equals(currentSortOrder)) {
                    currentSortIndex = i;
                    break;
                }
            }
            
            builder.setSingleChoiceItems(sortOptions, currentSortIndex, (dialog, which) -> {
                currentSortOrder = sortOptions[which];
                dialog.dismiss();
                
                // 应用排序
                applySorting(currentNoteList);
                noteAdapter.updateNotes(currentNoteList);
                Log.d(TAG, "应用排序: " + currentSortOrder);
            });
            
            builder.show();
        } catch (Exception e) {
            Log.e(TAG, "显示排序选项对话框失败", e);
        }
    }
    
    /**
     * 应用排序
     * @param noteList 要排序的笔记列表
     */
    private void applySorting(List<Note> noteList) {
        if (noteList == null || noteList.isEmpty()) {
            return;
        }
        
        switch (currentSortOrder) {
            case "更新时间":
                Collections.sort(noteList, (note1, note2) -> 
                    note2.getUpdateTime().compareTo(note1.getUpdateTime()));
                break;
            case "创建时间":
                Collections.sort(noteList, (note1, note2) -> 
                    note2.getCreateTime().compareTo(note1.getCreateTime()));
                break;
            case "标题":
                Collections.sort(noteList, (note1, note2) -> 
                    note1.getTitle().compareToIgnoreCase(note2.getTitle()));
                break;
            case "优先级":
                Collections.sort(noteList, (note1, note2) -> 
                    Integer.compare(note2.getPriority(), note1.getPriority()));
                break;
        }
    }
} 