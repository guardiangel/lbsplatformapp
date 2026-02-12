package com.guiquansun.lbsplatformapp.adapter;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.guiquansun.lbsplatformapp.data.entity.ServiceEntity;
import com.guiquansun.lbsplatformapp.databinding.ItemServiceBinding;

/**
 * 基于ListAdapter的RecyclerView 适配器,用于展示本地生活服务列表
 */
public class ServiceListAdapter
        extends ListAdapter<ServiceEntity, ServiceListAdapter.ViewDataHolder> {

    //定义一个接口，用来把点击事件从Adapter回传到外部调用层
    public interface OnServiceClickListener {
        void onServiceClick(ServiceEntity item);
    }

    private final OnServiceClickListener listener;

    public ServiceListAdapter(OnServiceClickListener listener) {
        //把 DiffUtil规则交给ListAdapter，用来只刷新变动的行。
        super(DIFF_CALLBACK);
        this.listener = listener;
    }

    private static final DiffUtil.ItemCallback<ServiceEntity> DIFF_CALLBACK =
            new DiffUtil.ItemCallback<>() {
                //是不是同一个对象
                @Override
                public boolean areItemsTheSame(@NonNull ServiceEntity oldItem,
                                               @NonNull ServiceEntity newItem) {
                    return oldItem.serverId != null &&
                            oldItem.serverId.equals(newItem.serverId);
                }

                //内容有没有变
                @Override
                public boolean areContentsTheSame(@NonNull ServiceEntity oldItem,
                                                  @NonNull ServiceEntity newItem) {
                    return oldItem.name.equals(newItem.name)
                            && oldItem.rating == newItem.rating
                            && oldItem.distanceMeters == newItem.distanceMeters;
                }
            };

    @NonNull
    @Override
    public ViewDataHolder onCreateViewHolder(@NonNull ViewGroup parent,
                                 int viewType) {

        ItemServiceBinding binding = ItemServiceBinding.inflate(
                LayoutInflater.from(parent.getContext()),
                parent,
                false
        );
        return new ViewDataHolder(binding);
    }

    //绑定数据，ListAdapter内部已经维护数据源
    //RecyclerView 绑定某一行数据时调用
    @Override
    public void onBindViewHolder(@NonNull ViewDataHolder holder,
                                 int position) {
        holder.bind(getItem(position), listener);
    }

    /**
     * 持有列表项的View,避免每次滚动都重新findViewById，从而提升性能
     */
    static class ViewDataHolder extends RecyclerView.ViewHolder {

        private final ItemServiceBinding binding;

        ViewDataHolder(ItemServiceBinding binding) {
            //把item的根布局View传给 RecyclerView.ViewHolder
            super(binding.getRoot());
            this.binding = binding;
        }

        //设置文本内容
        void bind(ServiceEntity item, OnServiceClickListener listener) {
            binding.tvName.setText(item.name);
            binding.tvCategory.setText(item.category);
            binding.tvRating.setText(
                    String.format("%.1f (%d)", item.rating, item.ratingCount)
            );
            binding.tvDistance.setText(String.format("%.0f 米", item.distanceMeters));
            binding.tvAddress.setText(item.address);

            //点击回调
            binding.getRoot().setOnClickListener(v -> {
                if (listener != null) {
                    //调用外部传入的监听器，把当前 item回传给Fragment/Activity
                    listener.onServiceClick(item);
                }
            });
        }
    }
}
