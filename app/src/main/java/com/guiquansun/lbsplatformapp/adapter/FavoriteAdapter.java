package com.guiquansun.lbsplatformapp.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.guiquansun.lbsplatformapp.R;
import com.guiquansun.lbsplatformapp.data.entity.FavoriteEntity;

import java.util.ArrayList;
import java.util.List;

/**
 * 把FavoriteEntity数据，转换成RecyclerView中一行一行的UI
 */
public class FavoriteAdapter extends RecyclerView.Adapter<FavoriteAdapter.FavViewHolder> {

    public interface OnItemClickListener {
        void onItemClick(FavoriteEntity item);
    }

    private final List<FavoriteEntity> items = new ArrayList<>();
    private final OnItemClickListener listener;

    public FavoriteAdapter(OnItemClickListener listener) {
        this.listener = listener;
    }

    /**
     * 更新列表数据,用新的收藏数据，更新RecyclerView
     * @param newItems
     */
    public void submitList(List<FavoriteEntity> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    /**
     * 创建行视图
     * @param parent   The ViewGroup into which the new View will be added after it is bound to
     *                 an adapter position.
     * @param viewType The view type of the new View.
     * @return
     */
    @NonNull
    @Override
    public FavViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_favorite, parent, false);
        return new FavViewHolder(view);
    }

    /**
     * 绑定数据
     * @param holder
     * @param position
     */
    @Override
    public void onBindViewHolder(@NonNull FavViewHolder holder, int position) {
        FavoriteEntity item = items.get(position);
        holder.bind(item, listener);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class FavViewHolder extends RecyclerView.ViewHolder {

        TextView tvName;
        TextView tvAddress;

        public FavViewHolder(@NonNull View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tvFavName);
            tvAddress = itemView.findViewById(R.id.tvFavAddress);
        }

        void bind(FavoriteEntity item, OnItemClickListener listener) {
            tvName.setText(item.name != null ? item.name : "Unnamed service");
            tvAddress.setText(item.address != null ? item.address : "");

            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onItemClick(item);
                }
            });
        }
    }
}

