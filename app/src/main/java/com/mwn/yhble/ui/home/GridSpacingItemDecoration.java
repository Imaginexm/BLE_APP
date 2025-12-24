package com.mwn.yhble.ui.home;

import android.graphics.Rect;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

public class GridSpacingItemDecoration extends RecyclerView.ItemDecoration {
    private final int spanCount;
    private final int spacing;
    private final boolean includeEdge;
    private final boolean centerItems;
    private final int headerHeight; // 顶部间距

    public GridSpacingItemDecoration(int spanCount, int spacing,
                                     boolean includeEdge, boolean centerItems, int headerHeight) {
        this.spanCount = spanCount;
        this.spacing = spacing;
        this.includeEdge = includeEdge;
        this.centerItems = centerItems;
        this.headerHeight = headerHeight;
    }

    @Override
    public void getItemOffsets(@NonNull Rect outRect, @NonNull View view,
                               @NonNull RecyclerView parent, @NonNull RecyclerView.State state) {
        int position = parent.getChildAdapterPosition(view);
        if (position == RecyclerView.NO_POSITION) return;

        int column = position % spanCount;

        // 关键修改：始终为第一个可见项添加顶部间距
        if (position == 0) {
            outRect.top = headerHeight;
        }


        // 其他间距保持不变
        if (includeEdge) {
            if (centerItems) {
                int totalWidth = parent.getWidth();
                int itemWidth = (totalWidth - spacing * (spanCount - 1)) / spanCount;
                int horizontalOffset = (totalWidth - itemWidth * spanCount - spacing * (spanCount - 1)) / 2;

                outRect.left = column == 0 ? horizontalOffset : spacing / 2;
                outRect.right = column == spanCount - 1 ? horizontalOffset : spacing / 2;
            } else {
                outRect.left = spacing - column * spacing / spanCount;
                outRect.right = (column + 1) * spacing / spanCount;
            }

            // 所有行都添加 bottom spacing（统一行间距）
            outRect.bottom = spacing;
        } else {
            outRect.left = column * spacing / spanCount;
            outRect.right = spacing - (column + 1) * spacing / spanCount;
            if (position >= spanCount) {
                outRect.top = spacing;
            }
        }
    }
}