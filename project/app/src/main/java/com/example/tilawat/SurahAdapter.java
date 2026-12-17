package com.example.tilawat;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class SurahAdapter extends RecyclerView.Adapter<SurahAdapter.VH> {
    public interface Listener {
        void onPlay(int position);
        void onFavorite(int id, int adapterPos);
    }

    private final Context ctx;
    private final List<Surah> items;
    private final Listener listener;
    private int currentPos = -1;

    public SurahAdapter(Context ctx, List<Surah> items, Listener l) {
        this.ctx = ctx;
        this.items = items;
        this.listener = l;
    }

    public void setCurrentPos(int pos) {
        int old = this.currentPos;
        this.currentPos = pos;
        // نستخدم payload لتحديث الخلفية فقط بدون إعادة رسم كاملة
        if (old >= 0 && old < items.size()) notifyItemChanged(old, "bg-only");
        if (pos >= 0 && pos < items.size()) notifyItemChanged(pos, "bg-only");
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(ctx).inflate(R.layout.item_surah, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position, @NonNull List<Object> payloads) {
        // لو فيه payload: نحدّث الخلفية فقط (بدون وميض)
        if (!payloads.isEmpty() && payloads.contains("bg-only")) {
            h.itemView.setBackgroundResource(position == currentPos ? R.drawable.bg_card_active : R.drawable.bg_card);
            return;
        }
        // تحديث كامل
        onBindViewHolder(h, position);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Surah s = items.get(position);
        h.number.setText(String.valueOf(s.id));
        h.title.setText(s.title);
        h.reader.setText(s.reader);
        h.favBtn.setImageResource(Store.isFavorite(ctx, s.id)
                ? R.drawable.ic_heart_filled
                : R.drawable.ic_heart_outline);
        h.itemView.setBackgroundResource(position == currentPos ? R.drawable.bg_card_active : R.drawable.bg_card);
        h.itemView.setOnClickListener(v -> listener.onPlay(position));
        h.favBtn.setOnClickListener(v -> {
            boolean added = Store.toggleFavorite(ctx, s.id);
            h.favBtn.setImageResource(added ? R.drawable.ic_heart_filled : R.drawable.ic_heart_outline);
            listener.onFavorite(s.id, position);
        });
    }

    @Override
    public int getItemCount() { return items.size(); }

    static class VH extends RecyclerView.ViewHolder {
        TextView number, title, reader;
        ImageView favBtn;
        VH(@NonNull View v) {
            super(v);
            number = v.findViewById(R.id.number);
            title = v.findViewById(R.id.title);
            reader = v.findViewById(R.id.reader);
            favBtn = v.findViewById(R.id.favBtn);
        }
    }
}
