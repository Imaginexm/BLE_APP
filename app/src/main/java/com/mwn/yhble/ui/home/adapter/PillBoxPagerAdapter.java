package com.mwn.yhble.ui.home.adapter;

import android.view.LayoutInflater;
import android.view.ViewGroup;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.mwn.yhble.R;
import com.mwn.yhble.data.model.PillBox;
import com.mwn.yhble.databinding.ItemPagePillboxBinding;
import com.mwn.yhble.ui.home.GridSpacingItemDecoration;

import java.util.List;

public class PillBoxPagerAdapter extends RecyclerView.Adapter<PillBoxPagerAdapter.ViewHolder> {
    
    private List<PillBox> pillBoxes;
    private OnCellClickListener cellClickListener;

    public interface OnCellClickListener {
        void onCellClick(String pillBoxId, int cellIndex, com.mwn.yhble.data.model.PillCell cell);
    }

    public PillBoxPagerAdapter(List<PillBox> pillBoxes) {
        this.pillBoxes = pillBoxes;
    }

    public void setOnCellClickListener(OnCellClickListener listener) {
        this.cellClickListener = listener;
    }

    // ViewHolder 就像是每个页面的"管家"，它持有这个页面的所有UI控件
    public static class ViewHolder extends RecyclerView.ViewHolder {
        public final ItemPagePillboxBinding binding;
        
        public ViewHolder(ItemPagePillboxBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }

    // 当 ViewPager2 需要创建一个新的页面时，这个方法会被调用
    @Override
    public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        // 1. 加载 item_page_pillbox.xml 这个布局文件
        ItemPagePillboxBinding binding = ItemPagePillboxBinding.inflate(
            LayoutInflater.from(parent.getContext()), parent, false
        );
        // 2. 创建并返回一个管家 (ViewHolder)
        return new ViewHolder(binding);
    }

    // 当 ViewPager2 要显示一个具体的页面时，这个方法会被调用
    @Override
    public void onBindViewHolder(ViewHolder holder, int position) {
        // 1. 根据当前页面的位置 (position)，从数据列表里拿出对应的药盒数据
        PillBox pillBox = pillBoxes.get(position);

        // 2. 把药盒数据显示到UI上
        holder.binding.textViewPillboxName.setText(pillBox.getNickname());

        // 在这里你可以根据 pillBox.isConnected 和 pillBox.batteryLevel
        // 来更新连接状态小圆点和电池图标
        // 例如:
        // if (pillBox.isConnected()) { ... }
        // holder.binding.imageViewBattery.setImageResource(...)

        // --- 核心：为内部的 RecyclerView (药格网格) 设置 Adapter ---

        // 3. 创建药格网格的 Adapter (PillCellAdapter)，并把当前药盒的"格子列表"传给它
        PillCellAdapter cellAdapter = new PillCellAdapter(pillBox.getCells());
        
        // 设置药格点击监听器
        cellAdapter.setOnCellClickListener((cellIndex, cell) -> {
            if (cellClickListener != null) {
                cellClickListener.onCellClick(pillBox.getPillBoxId(), cellIndex, cell);
            }
        });

        // 4. 配置内部的 RecyclerView
        holder.binding.recyclerViewCells.setAdapter(cellAdapter);

        // 设置间距 (ItemDecoration)
        // 检查一下，防止因为 ViewHolder 复用而重复添加
        if (holder.binding.recyclerViewCells.getItemDecorationCount() == 0) {
            int spacingInPixels = holder.itemView.getResources().getDimensionPixelSize(R.dimen.grid_cell_spacing);
            holder.binding.recyclerViewCells.addItemDecoration(new GridSpacingItemDecoration(4, spacingInPixels, true, false, 0));
        }

        // 设置布局管理器 (虽然XML里有，但代码里设置更保险)
        holder.binding.recyclerViewCells.setLayoutManager(new GridLayoutManager(holder.itemView.getContext(), 4)); // 4列的网格
    }

    // 告诉 ViewPager2 总共有多少个页面需要滑动
    @Override
    public int getItemCount() {
        return pillBoxes.size();
    }

    // 提供一个公开的方法，让外部 (Fragment) 可以在获取到新数据时，更新这个 Adapter
    public void updateData(List<PillBox> newPillBoxes) {
        this.pillBoxes = newPillBoxes;
        notifyDataSetChanged(); // 通知 ViewPager2："数据变了，请刷新所有页面！"
    }
}
