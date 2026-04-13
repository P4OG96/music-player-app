package com.example.music;

import android.content.Intent;
import android.os.Bundle;
import android.os.Environment;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.music.ui.BackgroudUtil;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class LibraryActivity extends AppCompatActivity {

    private RecyclerView libraryRecycler;
    private EditText searchEditText;
    private FolderAdapter adapter;
    private List<File> folderList = new ArrayList<>();
    private List<File> filteredList = new ArrayList<>();
    private LinearLayout rootLayout;
    private File currentFolder;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_library);

        // ----------------- UI -----------------
        rootLayout = findViewById(R.id.rootLayout);

        int index = getIntent().getIntExtra("current_track_index", 0);

        if (!MusicRepository.songs.isEmpty()
                && index < MusicRepository.songs.size()) {
            BackgroudUtil.applyFromBitmap(
                    rootLayout,
                    MusicRepository.songs.get(index).artwork
            );
        } else {
            BackgroudUtil.applyDefault(rootLayout);
        }

        libraryRecycler = findViewById(R.id.libraryRecycler);
        searchEditText = findViewById(R.id.searchEditText);
        libraryRecycler.setLayoutManager(new LinearLayoutManager(this));

        // ----------------- Startordner -----------------
        currentFolder = new File(Environment.getExternalStorageDirectory(), "Songs");
        if (!currentFolder.exists()) currentFolder.mkdirs();

        // Ordner laden
        loadFolders(currentFolder);

        // ----------------- Adapter erstellen -----------------
        filteredList.clear();
        filteredList.addAll(folderList); // Adapter-Liste vorbereiten

        adapter = new FolderAdapter(this, filteredList,
                null, // kein clickListener nötig
                selectedFolder -> {
                    Intent result = new Intent();
                    result.putExtra("folder_path", selectedFolder.getAbsolutePath());
                    setResult(RESULT_OK, result);
                    finish();
                });

        libraryRecycler.setAdapter(adapter);

        // ----------------- Initial filtern -----------------
        filterFolders(searchEditText.getText().toString());

        // ----------------- Suchfunktion -----------------
        searchEditText.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterFolders(s.toString());
            }
            @Override public void afterTextChanged(android.text.Editable s) {}
        });

        // ----------------- UI Status & Navigation Bar transparent -----------------
        getWindow().setStatusBarColor(android.graphics.Color.TRANSPARENT);
        getWindow().setNavigationBarColor(0x01000000);
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE |
                        View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN |
                        View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
        );
    }


    private void loadFolders(File parent) {
        folderList.clear();
        File[] files = parent.listFiles();
        if (files == null) return;

        for (File f : files) {
            if (f.isDirectory() && !f.isHidden()) {
                folderList.add(f);
            }
        }
    }

    private void filterFolders(String query) {
        filteredList.clear();
        if (query.isEmpty()) {
            filteredList.addAll(folderList);
        } else {
            String lower = query.toLowerCase();
            for (File f : folderList) {
                if (f.getName().toLowerCase().contains(lower)) filteredList.add(f);
            }
        }
        adapter.notifyDataSetChanged();
    }

}
