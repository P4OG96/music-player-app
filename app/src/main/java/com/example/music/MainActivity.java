package com.example.music;

import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.view.MotionEvent;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.SeekBar;
import android.widget.TextView;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.media3.common.MediaItem;
import androidx.media3.common.Player;
import androidx.media3.session.MediaController;
import androidx.media3.session.SessionToken;
import com.google.common.util.concurrent.ListenableFuture;
import com.example.music.ui.BackgroudUtil;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@androidx.media3.common.util.UnstableApi
public class MainActivity extends AppCompatActivity {

    private static final int PICK_FOLDER = 1002;
    private static final int PLAYLIST_REQUEST_CODE = 2001;
    private static final int REQUEST_STORAGE_PERMISSION = 101;
    private List<Uri> audioFiles = new ArrayList<>();
    private ImageView imgArtwork;
    private TextView txtTitle, txtArtist, txtCurrentTime, txtTotalTime;
    private SeekBar seekBar;
    private ImageButton btnPlayPause, btnNext, btnPrev, btnLibrary, btnPlaylist;
    private Handler handler = new Handler();
    private Runnable updateSeekBar;
    private boolean isSeeking = false;
    private MediaController controller;
    private SharedPreferences prefs;
    private ListenableFuture<MediaController> controllerFuture;
    private float downX;
    private int currentTrackIndex = 0;
    private PlaylistAdapter playlistAdapter;
    private final ExecutorService backgroundExecutor = Executors.newSingleThreadExecutor();
    private View rootLayout;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences("music_player", MODE_PRIVATE);
        setContentView(R.layout.activity_main);

        checkStoragePermission();

        // Status & Navigation Bar transparent
        getWindow().setStatusBarColor(0x00000000);
        getWindow().setNavigationBarColor(0x01000000);
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE |
                        View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN |
                        View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
        );

        initUI();
        btnPlayPause.setEnabled(false);
        btnNext.setEnabled(false);
        btnPrev.setEnabled(false);

        startPlaybackService();
        setupMediaController();
    }

    // ==================== UI ====================

    private void initUI() {
        imgArtwork = findViewById(R.id.imgArtwork);
        txtTitle = findViewById(R.id.txtTitle);
        txtArtist = findViewById(R.id.txtArtist);
        txtCurrentTime = findViewById(R.id.txtCurrentTime);
        txtTotalTime = findViewById(R.id.txtTotalTime);
        seekBar = findViewById(R.id.seekBar);

        btnPlayPause = findViewById(R.id.btnPlayPause);
        btnNext = findViewById(R.id.btnNext);
        btnPrev = findViewById(R.id.btnPrev);
        btnLibrary = findViewById(R.id.btnLibrary);
        btnPlaylist = findViewById(R.id.btnPlaylist);

        txtArtist.setSelected(true);
        rootLayout = findViewById(R.id.rootLayout);
        BackgroudUtil.applyDefault(rootLayout);

        // Swipe-Gesten
        imgArtwork.setOnTouchListener((v, event) -> {
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    downX = event.getX();
                    return true;
                case MotionEvent.ACTION_UP:
                    float diff = event.getX() - downX;
                    if (Math.abs(diff) > 100) {
                        if (diff > 0) playPrevious();
                        else playNext();
                        return true;
                    }
                    break;
            }
            return false;
        });

        // SeekBar
        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                if (fromUser) txtCurrentTime.setText(formatTime(progress));
            }
            @Override
            public void onStartTrackingTouch(SeekBar sb) {
                isSeeking = true;
                handler.removeCallbacks(updateSeekBar);
            }
            @Override
            public void onStopTrackingTouch(SeekBar sb) {
                isSeeking = false;
                if (controller != null) controller.seekTo(sb.getProgress());
                startSeekBarUpdate();
            }
        });

        btnLibrary.setOnClickListener(v -> {
            Intent intent = new Intent(this, LibraryActivity.class);
            int currentIndex = controller != null
                    ? controller.getCurrentMediaItemIndex()
                    : 0;
            intent.putExtra("current_track_index", currentIndex);
            startActivityForResult(intent, PICK_FOLDER);
        });
        btnPlaylist.setOnClickListener(v -> openPlaylist());
    }

    // ==================== PlaybackService ====================

    private void startPlaybackService() {
        Intent serviceIntent = new Intent(this, PlaybackService.class);
        startService(serviceIntent);

    }

    // ==================== MediaController ====================

    private void setupMediaController() {
        SessionToken token = new SessionToken(this, new ComponentName(this, PlaybackService.class));
        controllerFuture = new MediaController.Builder(this, token).buildAsync();

        controllerFuture.addListener(() -> {
            try {
                controller = controllerFuture.get();
                controller.setRepeatMode(Player.REPEAT_MODE_ALL);
                btnPlayPause.setEnabled(true);
                setupControllerListeners();

                // Prüfen, ob Playlist schon existiert
                if (!audioFiles.isEmpty()) {
                    setupControllerWithPlaylist(audioFiles);
                } else {
                    // gespeicherter Ordner
                    String savedFolderPath = prefs.getString("folder_uri", null);
                    if (savedFolderPath != null) {
                        File folder = new File(savedFolderPath);
                        backgroundExecutor.execute(() -> prepareRandomPlaylist(folder));
                    }

                }

            } catch (Exception e) { e.printStackTrace(); }
        }, ContextCompat.getMainExecutor(this));
    }

    // ==================== Playlist laden ====================

    private void setupControllerWithPlaylist(List<Uri> playlist) {
        if (playlist == null || playlist.isEmpty() || controller == null) return;

        List<MediaItem> items = new ArrayList<>();
        for (Uri uri : playlist) items.add(MediaItem.fromUri(uri));

        controller.setMediaItems(items, 0, 0); // Index 0
        controller.prepare();

        // Jetzt den ersten Track sofort anzeigen
        currentTrackIndex = 0;
        updateTrackMetadata(playlist.get(0));
    }

    // ==================== Controller Listener ====================

    private void setupControllerListeners() {
        controller.addListener(new Player.Listener() {
            @Override
            public void onPlaybackStateChanged(int state) {
                if (state == Player.STATE_READY && !audioFiles.isEmpty()) {
                    btnPlayPause.setEnabled(true);
                    btnNext.setEnabled(true);
                    btnPrev.setEnabled(true);
                    updatePlayPauseButton();

                    int dur = (int) controller.getDuration();
                    if (dur > 0) {
                        seekBar.setMax(dur);
                        txtTotalTime.setText(formatTime(dur));
                    }
                    startSeekBarUpdate();
                }
            }

            @Override
            public void onMediaItemTransition(@Nullable MediaItem item, int reason) {
                if (item == null) return;
                currentTrackIndex = controller.getCurrentMediaItemIndex();
                if (!audioFiles.isEmpty() && currentTrackIndex >= 0 && currentTrackIndex < audioFiles.size()) {
                    Uri uri = audioFiles.get(currentTrackIndex);
                    prefs.edit().putString("last_track_uri", uri.toString()).apply();
                    updateTrackMetadata(uri);
                }
                seekBar.setProgress(0);
                txtCurrentTime.setText(formatTime(0));
                isSeeking = false;
                startSeekBarUpdate();
            }

            @Override
            public void onPositionDiscontinuity(int reason) {
                int pos = (int) controller.getCurrentPosition();
                seekBar.setProgress(pos);
                txtCurrentTime.setText(formatTime(pos));
            }

            @Override
            public void onIsPlayingChanged(boolean isPlaying) {
                updatePlayPauseButton();
            }
        });

        btnPlayPause.setOnClickListener(v -> {
            if (controller == null) return;
            if (controller.isPlaying()) controller.pause();
            else controller.play();
        });

        btnNext.setOnClickListener(v -> playNext());
        btnPrev.setOnClickListener(v -> playPrevious());
    }

    // ==================== Play / Next / Prev ====================

    private void playNext() {
        if (audioFiles.isEmpty() || controller == null) return;
        int nextIndex = (currentTrackIndex + 1) % audioFiles.size();
        playTrackAtIndex(nextIndex);
    }

    private void playPrevious() {
        if (audioFiles.isEmpty() || controller == null) return;
        int prevIndex = (currentTrackIndex - 1 + audioFiles.size()) % audioFiles.size();
        playTrackAtIndex(prevIndex);
    }

    private void playTrackAtIndex(int index) {
        if (controller == null || audioFiles.isEmpty()) return;
        currentTrackIndex = index;
        controller.seekTo(index, 0); // Media3 interpretiert index+position korrekt
        controller.play();          // Player reagiert sofort
        updateTrackMetadata(audioFiles.get(index));
    }

    // ==================== SeekBar ====================

    private void startSeekBarUpdate() {
        if (updateSeekBar != null) handler.removeCallbacks(updateSeekBar);

        updateSeekBar = () -> {
            if (controller != null && controller.getPlaybackState() == Player.STATE_READY) {
                int pos = (int) controller.getCurrentPosition();
                seekBar.setProgress(pos);
                txtCurrentTime.setText(formatTime(pos));
            }
            handler.postDelayed(updateSeekBar, 500);
        };
        handler.post(updateSeekBar);
    }

    // ==================== Metadata ====================

    private void updateTrackMetadata(Uri uri) {
        backgroundExecutor.execute(() -> {
            SongInfo song = loadSongInfo(uri, true);
            runOnUiThread(() -> {
                txtTitle.setText(song.title);
                txtArtist.setText(song.artist);
                if (song.artwork != null) imgArtwork.setImageBitmap(song.artwork);
                else imgArtwork.setImageResource(R.drawable.ic_launcher_foreground);
                BackgroudUtil.applyFromBitmap(rootLayout, song.artwork);
            });
        });
    }

    private SongInfo loadSongInfo(Uri uri, boolean fullArtwork) {
        MediaMetadataRetriever mmr = new MediaMetadataRetriever();
        String title = "Unbekannter Titel";
        String artist = "Unbekannter Künstler";
        Bitmap artwork = null;
        try {
            mmr.setDataSource(this, uri);
            String t = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE);
            String a = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST);
            if (t != null) title = t;
            if (a != null) artist = a;
            byte[] artBytes = mmr.getEmbeddedPicture();
            if (artBytes != null) {
                BitmapFactory.Options options = new BitmapFactory.Options();
                options.inSampleSize = fullArtwork ? 1 : 4;
                artwork = BitmapFactory.decodeByteArray(artBytes, 0, artBytes.length, options);
            }
        } catch (Exception ignored) {} finally {
            try { mmr.release(); } catch (Exception ignored) {}
        }
        return new SongInfo(uri, title, artist, artwork);
    }

    private SongInfo loadSongInfoWithoutArtwork(Uri uri) {
        MediaMetadataRetriever mmr = new MediaMetadataRetriever();
        String title = "Unbekannter Titel";
        String artist = "Unbekannter Künstler";
        try {
            mmr.setDataSource(this, uri);
            String t = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE);
            String a = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST);
            if (t != null) title = t;
            if (a != null) artist = a;
        } catch (Exception ignored) {} finally {
            try { mmr.release(); } catch (Exception ignored) {}
        }
        return new SongInfo(uri, title, artist, null);
    }

    private void loadRemainingArtworksParallel() {
        int threadCount = 3; // 3 Threads gleichzeitig
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);

        for (int i = 1; i < MusicRepository.songs.size(); i++) {
            final int index = i;
            executor.execute(() -> {
                SongInfo song = MusicRepository.songs.get(index);
                if (song.artwork != null) return; // schon geladen

                SongInfo fullSong = loadSongInfo(song.uri, true); // Artwork laden
                song.artwork = fullSong.artwork;
                song.title = fullSong.title;
                song.artist = fullSong.artist;
            });
        }

        executor.shutdown();

        // UI-Update alle 500ms, damit RecyclerView nicht zu oft refresh wird
        new Thread(() -> {
            try {
                while (!executor.isTerminated()) {
                    Thread.sleep(500);
                    runOnUiThread(() -> {
                        if (playlistAdapter != null) playlistAdapter.notifyDataSetChanged();
                    });
                }
            } catch (InterruptedException ignored) {}
            runOnUiThread(() -> {
                if (playlistAdapter != null) playlistAdapter.notifyDataSetChanged(); // final refresh
            });
        }).start();
    }

    // ==================== Utils ====================

    private String formatTime(int ms) {
        return String.format("%d:%02d", (ms / 1000) / 60, (ms / 1000) % 60);
    }

    // ==================== Lifecycle ====================

    @Override
    protected void onPause() {
        super.onPause();
        if (controller != null && controller.getCurrentMediaItem() != null) {
            prefs.edit().putString("last_track_uri",
                    controller.getCurrentMediaItem().localConfiguration.uri.toString()).apply();
        }
        if (updateSeekBar != null) handler.removeCallbacks(updateSeekBar);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (controller != null && controller.isPlaying()) startSeekBarUpdate();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        if (controller != null) controller.release();
        backgroundExecutor.shutdownNow();
        stopService(new Intent(this, PlaybackService.class));
        super.onDestroy();
    }

    // ==================== Others ====================

    private void updatePlayPauseButton() {
        if (controller != null && controller.getPlaybackState() == Player.STATE_READY) {
            btnPlayPause.setImageResource(controller.isPlaying() ? R.drawable.ic_pause : R.drawable.ic_play);
            btnPlayPause.setEnabled(true);
        } else {
            btnPlayPause.setEnabled(false);
        }
    }

    private void prepareRandomPlaylist(File folder) {
        // 1️⃣ Songs im Ordner abrufen
        File[] files = folder.listFiles();
        if (files == null || files.length == 0) return;

        audioFiles.clear();
        for (File f : files) {
            if (f.isFile() && !f.isHidden()) {
                String name = f.getName().toLowerCase();
                if (name.endsWith(".mp3") || name.endsWith(".m4a") || name.endsWith(".wav") || name.endsWith(".flac")) {
                    audioFiles.add(Uri.fromFile(f));
                }
            }
        }

        if (audioFiles.isEmpty()) return;

        Collections.shuffle(audioFiles);
        MusicRepository.songs.clear();
        SongInfo firstSong = loadSongInfo(audioFiles.get(0), true);
        MusicRepository.songs.add(firstSong);
        runOnUiThread(() -> {
            setupControllerWithPlaylist(audioFiles);
            updateTrackMetadata(MusicRepository.songs.get(0).uri);
        });
        backgroundExecutor.execute(() -> {
            for (int i = 1; i < audioFiles.size(); i++) {
                Uri uri = audioFiles.get(i);
                SongInfo song = loadSongInfoWithoutArtwork(uri);
                MusicRepository.songs.add(song);

                int index = i;
                runOnUiThread(() -> {
                    if (playlistAdapter != null) playlistAdapter.notifyItemInserted(index);
                });
            }
            loadRemainingArtworksParallel();
        });
    }
    private void openPlaylist() {
        Intent intent = new Intent(this, PlaylistActivity.class);
        int currentIndex = 0;
        if (controller != null) currentIndex = controller.getCurrentMediaItemIndex();
        intent.putExtra("current_track_index", currentIndex);
        startActivityForResult(intent, PLAYLIST_REQUEST_CODE);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == PICK_FOLDER && resultCode == RESULT_OK && data != null) {
            String folderPath = data.getStringExtra("folder_path");
            if (folderPath != null) {
                File folder = new File(folderPath);
                if (folder.exists() && folder.isDirectory()) {
                    backgroundExecutor.execute(() -> prepareRandomPlaylist(folder));
                    prefs.edit().putString("folder_uri", folder.getAbsolutePath()).apply();
                }
            }
        }

        if (requestCode == PLAYLIST_REQUEST_CODE && resultCode == RESULT_OK && data != null) {
            String uriString = data.getStringExtra("selectedTrackUri");
            if (uriString != null && controller != null) {
                Uri uri = Uri.parse(uriString);

                int index = audioFiles.indexOf(uri);
                if (index >= 0) {
                    playTrackAtIndex(index);
                }
            }
        }


    }
    private void loadAudioFromFolderFileApi(File folder) {
        audioFiles.clear();
        if (folder == null || !folder.isDirectory()) return;

        File[] files = folder.listFiles();
        if (files == null) return;

        for (File f : files) {
            if (f.isHidden()) continue; // versteckte Ordner ignorieren
            if (f.isDirectory()) continue; // Unterordner werden in Main nicht rekursiv geladen
            String name = f.getName().toLowerCase();
            if (name.endsWith(".mp3") ||
                    name.endsWith(".m4a") ||
                    name.endsWith(".wav") ||
                    name.endsWith(".flac")) {
                audioFiles.add(Uri.fromFile(f));
            }
        }
    }

    private void checkStoragePermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) { // Android 13+
            if (ContextCompat.checkSelfPermission(this,
                    android.Manifest.permission.READ_MEDIA_AUDIO) !=
                    PackageManager.PERMISSION_GRANTED) {
                    requestPermissions(
                        new String[]{android.Manifest.permission.READ_MEDIA_AUDIO},
                        REQUEST_STORAGE_PERMISSION
                    );
            }
        } else { // Android 12 und niedriger
            if (ContextCompat.checkSelfPermission(this,
                    android.Manifest.permission.READ_EXTERNAL_STORAGE) !=
                    PackageManager.PERMISSION_GRANTED) {
                requestPermissions(
                        new String[]{android.Manifest.permission.READ_EXTERNAL_STORAGE},
                        REQUEST_STORAGE_PERMISSION
                );
            }
        }
    }


    // Ergebnis der Permission-Abfrage abfangen
    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_STORAGE_PERMISSION) {
            if (grantResults.length > 0 && grantResults[0] ==
                    android.content.pm.PackageManager.PERMISSION_GRANTED) {
                // Permission erteilt, evtl. Ordner laden
                String savedFolderPath = prefs.getString("folder_uri", null);
                if (savedFolderPath != null) {
                    File folder = new File(savedFolderPath);
                    backgroundExecutor.execute(() -> prepareRandomPlaylist(folder));
                }
            } else {
                // Permission abgelehnt
                // Optional: Hinweis anzeigen, dass die App ohne Zugriff nicht funktioniert
            }
        }
    }


}
