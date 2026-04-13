package com.example.music;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import com.example.music.ui.BackgroudUtil;

public class PlaylistActivity extends AppCompatActivity {

    private RecyclerView playlistRecycler;
    private EditText searchEditText;
    private PlaylistAdapter adapter;
    private ArrayList<SongInfo> audioFiles;
    private LinearLayout rootLayout;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_playlist);

        rootLayout = findViewById(R.id.rootLayout);
        playlistRecycler = findViewById(R.id.playlistRecycler);
        searchEditText = findViewById(R.id.searchEditText);

        // RecyclerView Setup
        playlistRecycler.setLayoutManager(new LinearLayoutManager(this));

        // Adapter Setup
        adapter = new PlaylistAdapter(this, new ArrayList<>(MusicRepository.songs), uri -> {
            Intent result = new Intent();
            result.putExtra("selectedTrackUri", uri.toString());
            setResult(RESULT_OK, result);
            finish();
        });
        playlistRecycler.setAdapter(adapter);

        // Live-Filter beim Tippen
        searchEditText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) { }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                adapter.filter(s.toString()); // Filter sofort bei jedem Buchstaben
            }

            @Override
            public void afterTextChanged(Editable s) { }
        });

        // Hint setzen
        int songCount = MusicRepository.songs.size();
        searchEditText.setHint("Suche aus " + songCount + " Songs...");

        // UI Farben
        getWindow().setStatusBarColor(android.graphics.Color.TRANSPARENT);
        getWindow().setNavigationBarColor(0x01000000);

        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
        );

        // Scrollen und Gradient
        int currentIndex = getIntent().getIntExtra("current_track_index", 0);
        if (!MusicRepository.songs.isEmpty()) {
            playlistRecycler.scrollToPosition(currentIndex);
            BackgroudUtil.applyFromBitmap(
                    rootLayout,
                    MusicRepository.songs.get(currentIndex).artwork
            );
        } else {
            BackgroudUtil.applyDefault(rootLayout);
        }

    }

}
