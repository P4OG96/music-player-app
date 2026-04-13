package com.example.music;

import android.graphics.Bitmap;
import android.net.Uri;

public class SongInfo {
    public Uri uri;
    public String title;
    public String artist;
    public Bitmap artwork;

    public SongInfo(Uri uri, String title, String artist, Bitmap artwork) {
        this.uri = uri;
        this.title = title;
        this.artist = artist;
        this.artwork = artwork;
    }
}
