package com.example.music;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.io.File;
import java.util.List;

public class FolderAdapter extends RecyclerView.Adapter<FolderAdapter.ViewHolder> {

    private final Context context;
    private final List<File> folders;
    private final OnFolderClickListener clickListener;
    private final OnFolderSelectListener selectListener;

    public interface OnFolderClickListener {
        void onClick(File folder);
    }

    public interface OnFolderSelectListener {
        void onSelect(File folder);
    }

    public FolderAdapter(Context context, List<File> folders,
                         OnFolderClickListener clickListener,
                         OnFolderSelectListener selectListener) {
        this.context = context;
        this.folders = folders;
        this.clickListener = clickListener;
        this.selectListener = selectListener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_library, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        File folder = folders.get(position);
        holder.title.setText(folder.getName());

        holder.itemView.setOnClickListener(v -> {
            if (selectListener != null) selectListener.onSelect(folder);
        });
    }

    @Override
    public int getItemCount() {
        return folders.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView title;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.itemTitle);
        }
    }
}
