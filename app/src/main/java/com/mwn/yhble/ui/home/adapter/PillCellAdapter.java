package com.mwn.yhble.ui.home.adapter;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.recyclerview.widget.RecyclerView;
import com.mwn.yhble.R;
import com.mwn.yhble.data.model.CellState;
import com.mwn.yhble.data.model.PillCell;
import com.mwn.yhble.databinding.ItemCellPillBinding;

import java.util.List;

public class PillCellAdapter extends RecyclerView.Adapter<PillCellAdapter.ViewHolder> {
    
    private List<PillCell> cells;
    private OnCellClickListener clickListener;

    public interface OnCellClickListener {
        void onCellClick(int position, PillCell cell);
    }

    public PillCellAdapter(List<PillCell> cells) {
        this.cells = cells;
    }

    public void setOnCellClickListener(OnCellClickListener listener) {
        this.clickListener = listener;
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        public final ItemCellPillBinding binding;
        
        public ViewHolder(ItemCellPillBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }

    @Override
    public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        ItemCellPillBinding binding = ItemCellPillBinding.inflate(
            LayoutInflater.from(parent.getContext()), parent, false
        );
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(ViewHolder holder, int position) {
        PillCell cell = cells.get(position);

        // 1. 设置时间文本 (注意：使用 displayTime)
        holder.binding.textViewTime.setText(cell.getDisplayTime());

        // 2. 初始化状态 (重置所有视图)
        holder.binding.cardViewCellBackground.setStrokeWidth(0);
        holder.binding.cardViewCellBackground.setCardBackgroundColor(Color.parseColor("#5E5E5E")); // 默认深灰

        holder.binding.textViewTime.setVisibility(View.VISIBLE);
        holder.binding.textViewTime.setTextColor(Color.WHITE);

        holder.binding.imageViewMedIcon.setVisibility(View.VISIBLE); // 默认显示药丸
        holder.binding.imageViewMedIcon.setImageResource(R.drawable.ic_med);

        holder.binding.imageViewStatus.setVisibility(View.GONE); // 默认不显示状态标
        holder.binding.imageViewStatus.setColorFilter(null);   // 清除颜色滤镜

        // 3. 根据状态配置 UI
        switch (cell.getState()) {
            case EMPTY:
                // 空：全部隐藏，但保持深灰色背景
                holder.binding.cardViewCellBackground.setCardBackgroundColor(Color.parseColor("#5E5E5E"));
                holder.binding.textViewTime.setVisibility(View.GONE);
                holder.binding.imageViewMedIcon.setVisibility(View.GONE);
                holder.binding.imageViewStatus.setVisibility(View.GONE);
                break;
                
            case IDLE:
                // 闲置：只显示药丸图标 (淡淡的)
                // 你可以选择是否显示时间，根据你的上一个需求，这里不显示时间
                holder.binding.textViewTime.setVisibility(View.GONE);
                holder.binding.imageViewMedIcon.setAlpha(0.8f);
                break;
                
            case UPCOMING:
                // 预告：显示时间 + 药丸 + 空心方框（未服药）
                holder.binding.imageViewMedIcon.setAlpha(0.3f); // 药丸变淡做背景

                holder.binding.imageViewStatus.setVisibility(View.VISIBLE);
                holder.binding.imageViewStatus.setImageResource(R.drawable.ic_check_box_outline); // 空心方框
                holder.binding.imageViewStatus.setColorFilter(Color.GREEN);
                break;
                
            case ACTIVE:
                // 提醒中：绿色背景 + 时间 + 药丸 + 空心方框（未服药）
                holder.binding.cardViewCellBackground.setCardBackgroundColor(Color.parseColor("#4CAF50"));
                holder.binding.imageViewMedIcon.setAlpha(0.3f);

                holder.binding.imageViewStatus.setVisibility(View.VISIBLE);
                holder.binding.imageViewStatus.setImageResource(R.drawable.ic_check_box_outline); // 空心方框
                holder.binding.imageViewStatus.setColorFilter(Color.GREEN);
                break;
                
            case MISSED:
                // 漏服：时间 + 红叉 (隐藏药丸，避免乱)
                holder.binding.imageViewMedIcon.setVisibility(View.GONE);

                holder.binding.imageViewStatus.setVisibility(View.VISIBLE);
                holder.binding.imageViewStatus.setImageResource(R.drawable.ic_close); // 红叉
                holder.binding.imageViewStatus.setColorFilter(Color.RED);
                break;
                
            case TAKEN:
                // 已服：时间 + 绿勾 (隐藏药丸)
                holder.binding.cardViewCellBackground.setCardBackgroundColor(Color.parseColor("#808080"));
                holder.binding.imageViewMedIcon.setVisibility(View.GONE);

                holder.binding.imageViewStatus.setVisibility(View.VISIBLE);
                holder.binding.imageViewStatus.setImageResource(R.drawable.ic_confirm); // 对勾
                holder.binding.imageViewStatus.setColorFilter(Color.GREEN);
                break;
        }

        // 4. 设置点击监听器 - 只有 UPCOMING 和 ACTIVE 状态可以点击标记为已服药
        if (cell.getState() == CellState.UPCOMING || cell.getState() == CellState.ACTIVE) {
            holder.binding.getRoot().setOnClickListener(v -> {
                if (clickListener != null) {
                    clickListener.onCellClick(position, cell);
                }
            });
            // 设置点击反馈效果
            holder.binding.getRoot().setForeground(
                holder.binding.getRoot().getContext().getDrawable(android.R.drawable.list_selector_background)
            );
        } else {
            // 其他状态不可点击
            holder.binding.getRoot().setOnClickListener(null);
            holder.binding.getRoot().setForeground(null);
        }
    }

    @Override
    public int getItemCount() {
        return cells.size();
    }
}
