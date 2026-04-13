package com.example.music;

import android.content.Context;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class PlaylistAdapter extends RecyclerView.Adapter<PlaylistAdapter.ViewHolder> {

    private final Context context;
    private final OnItemClickListener listener;
    private final List<SongInfo> originalList;
    private final List<SongInfo> filteredList;


    public interface OnItemClickListener {
        void onItemClick(Uri uri);
    }

    public PlaylistAdapter(Context context, List<SongInfo> audioFiles, OnItemClickListener listener) {
        this.context = context;
        this.listener = listener;
        this.originalList = new ArrayList<>(audioFiles);
        this.filteredList = new ArrayList<>(audioFiles);
    }


    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_playlist, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        SongInfo song = filteredList.get(position);

        holder.title.setText(song.title);
        holder.artist.setText(song.artist);
        holder.artist.setSelected(true); // marquee

        if (song.artwork != null) {
            holder.artwork.setImageBitmap(song.artwork);
        } else {
            holder.artwork.setImageResource(R.mipmap.ic_launcher);
        }

        holder.itemView.setOnClickListener(v -> listener.onItemClick(song.uri));
    }


    @Override
    public int getItemCount() {
        return filteredList.size();
    }

    public void filter(String query) {
        new Thread(() -> {
            List<SongInfo> result = new ArrayList<>();
            if (query == null || query.isEmpty()) {
                result.addAll(originalList);
            } else {
                String lower = query.toLowerCase();
                for (SongInfo song : originalList) {
                    if (song.title.toLowerCase().contains(lower) || song.artist.toLowerCase().contains(lower)) {
                        result.add(song);
                    }
                }
            }

            ((PlaylistActivity) context).runOnUiThread(() -> {
                filteredList.clear();
                filteredList.addAll(result);
                notifyDataSetChanged();
            });
        }).start();
    }



    public static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView artwork;
        TextView title, artist;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            artwork = itemView.findViewById(R.id.itemArtwork);
            title = itemView.findViewById(R.id.itemTitle);
            artist = itemView.findViewById(R.id.itemArtist);
        }
    }


}
