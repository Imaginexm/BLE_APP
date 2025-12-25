package com.mwn.yhble.ui.home;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.LinearSnapHelper;
import androidx.recyclerview.widget.RecyclerView;
import com.mwn.yhble.databinding.FragmentBottomSheetSetTimeBinding;
import com.mwn.yhble.ui.home.adapter.TimeSlotAdapter;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class SetTimeBottomSheet extends BottomSheetDialogFragment {
    
    private FragmentBottomSheetSetTimeBinding binding;
    private final String pillBoxName;
    private final Map<String, String> initialTimes; // 传入的初始数据：例如 {"上午": "08:00", "中午": "12:00"}
    private final OnSaveListener onSave; // 回调：返回修改后的数据
    
    // 只是为了方便列表显示，把 Map 的 Key 转成 List
    private final List<String> slotKeys;
    // 用一个可变的 Map 来记录用户的修改
    private final Map<String, String> currentTimes;
    
    private int currentSelectedSlotIndex = 0;

    public interface OnSaveListener {
        void onSave(Map<String, String> newTimes);
    }

    public SetTimeBottomSheet(String pillBoxName, Map<String, String> initialTimes, OnSaveListener onSave) {
        this.pillBoxName = pillBoxName;
        this.initialTimes = initialTimes;
        this.onSave = onSave;
        this.slotKeys = new ArrayList<>(initialTimes.keySet());
        this.currentTimes = new LinkedHashMap<>(initialTimes);
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentBottomSheetSetTimeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding.tvPillboxName.setText(pillBoxName);

        setupTimePickers();
        setupWheel();

        binding.btnClose.setOnClickListener(v -> dismiss());
        binding.btnConfirm.setOnClickListener(v -> {
            // 保存当前的修改
            saveCurrentPickerValueToMap();
            // 打印日志验证一下
            System.out.println("DEBUG: 弹窗传出的数据: " + currentTimes);

            // 校验时间顺序约束（例如：早餐前 < 早餐后 < 晚餐后）
            if (!validateTimeOrder()) {
                // 如果校验失败，不关闭弹窗，提示用户
                if (getContext() != null) {
                    android.widget.Toast.makeText(getContext(), "请确保：早餐前 < 早餐后，并且早餐后 < 晚餐后", android.widget.Toast.LENGTH_LONG).show();
                }
                return;
            }

            if (onSave != null) {
                onSave.onSave(currentTimes);
            }
            dismiss();
        });
    }

    private void setupWheel() {
        TimeSlotAdapter adapter = new TimeSlotAdapter(slotKeys, position -> {
            // 点击某一项，平滑滚动过去
            binding.recyclerViewWheel.smoothScrollToPosition(position);
        });

        LinearLayoutManager layoutManager = new LinearLayoutManager(getContext(), LinearLayoutManager.HORIZONTAL, false);
        binding.recyclerViewWheel.setLayoutManager(layoutManager);
        binding.recyclerViewWheel.setAdapter(adapter);

        // 1. 使用 SnapHelper 让滚动停止时自动居中
        LinearSnapHelper snapHelper = new LinearSnapHelper();
        snapHelper.attachToRecyclerView(binding.recyclerViewWheel);

        // 2. 监听滚动，实现"中间放大，两边变小"的效果，并更新选中的 Slot
        binding.recyclerViewWheel.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(RecyclerView recyclerView, int dx, int dy) {
                super.onScrolled(recyclerView, dx, dy);
                // 计算缩放效果 (视觉优化)
                scaleCenterItem(layoutManager);
            }

            @Override
            public void onScrollStateChanged(RecyclerView recyclerView, int newState) {
                super.onScrollStateChanged(recyclerView, newState);
                if (newState == RecyclerView.SCROLL_STATE_IDLE) {
                    // 滚动停止，找到中间是哪个 View
                    View centerView = snapHelper.findSnapView(layoutManager);
                    if (centerView != null) {
                        int pos = layoutManager.getPosition(centerView);

                        if (pos != RecyclerView.NO_POSITION && pos != currentSelectedSlotIndex) {
                            // 保存上一个 Slot 的时间
                            saveCurrentPickerValueToMap();

                            // 切换到新的 Slot
                            currentSelectedSlotIndex = pos;
                            updatePickerToValues(slotKeys.get(pos));
                        }
                    }
                }
            }
        });

        // 初始选中第一个
        if (!slotKeys.isEmpty()) {
            updatePickerToValues(slotKeys.get(0));
        }
    }

    // 视觉特效：让中间的文字变大
    private void scaleCenterItem(LinearLayoutManager layoutManager) {
        float centerX = binding.recyclerViewWheel.getWidth() / 2f;
        for (int i = 0; i < layoutManager.getChildCount(); i++) {
            View child = layoutManager.getChildAt(i);
            if (child == null) continue;
            
            float childCenterX = (child.getLeft() + child.getRight()) / 2f;
            float distanceFromCenter = Math.abs(centerX - childCenterX);

            // 距离越近，缩放越大 (1.0 -> 1.5)
            float scale = 1f + (1f - Math.min(1f, distanceFromCenter / 150f)) * 0.5f;
            child.setScaleX(scale);
            child.setScaleY(scale);
            child.setAlpha(scale > 1.2f ? 1f : 0.5f); // 距离远的变淡
        }
    }

    private void setupTimePickers() {
        binding.pickerHour.setMinValue(0);
        binding.pickerHour.setMaxValue(23);
        binding.pickerHour.setFormatter(value -> String.format("%02d", value));

        binding.pickerMinute.setMinValue(0);
        binding.pickerMinute.setMaxValue(59);
        binding.pickerMinute.setFormatter(value -> String.format("%02d", value));
    }

    // 根据 Slot (如 "上午") 更新时间滚轮
    private void updatePickerToValues(String slotKey) {
        String timeStr = currentTimes.get(slotKey);
        if (timeStr == null) timeStr = "08:00"; // 格式 "HH:mm"
        
        String[] parts = timeStr.split(":");
        if (parts.length == 2) {
            try {
                binding.pickerHour.setValue(Integer.parseInt(parts[0]));
                binding.pickerMinute.setValue(Integer.parseInt(parts[1]));
            } catch (NumberFormatException e) {
                // 如果解析失败，使用默认值
                binding.pickerHour.setValue(8);
                binding.pickerMinute.setValue(0);
            }
        }
    }

    // 将当前滚轮的值保存回 Map
    private void saveCurrentPickerValueToMap() {
        if (currentSelectedSlotIndex >= 0 && currentSelectedSlotIndex < slotKeys.size()) {
            String currentSlot = slotKeys.get(currentSelectedSlotIndex);
            String newTime = String.format("%02d:%02d", binding.pickerHour.getValue(), binding.pickerMinute.getValue());
            currentTimes.put(currentSlot, newTime);
            System.out.println("DEBUG: 更新 Map -> " + currentSlot + " : " + newTime);
        }
    }

    // 校验时间顺序约束
    private boolean validateTimeOrder() {
        try {
            // 辅助：把 "HH:mm" 解析为从午夜起的分钟数
            java.util.function.Function<String, Integer> toMinutes = t -> {
                if (t == null || !t.contains(":")) return null;
                String[] p = t.split(":");
                try {
                    int h = Integer.parseInt(p[0]);
                    int m = Integer.parseInt(p[1]);
                    return h * 60 + m;
                } catch (Exception ex) {
                    return null;
                }
            };

            Integer breakfastBefore = null;
            Integer breakfastAfter = null;
            Integer dinnerAfter = null;

            if (currentTimes.containsKey("早餐前")) breakfastBefore = toMinutes.apply(currentTimes.get("早餐前"));
            if (currentTimes.containsKey("早餐后")) breakfastAfter = toMinutes.apply(currentTimes.get("早餐后"));
            if (currentTimes.containsKey("晚餐后")) dinnerAfter = toMinutes.apply(currentTimes.get("晚餐后"));

            // 校验：早餐前 < 早餐后
            if (breakfastBefore != null && breakfastAfter != null) {
                if (breakfastBefore >= breakfastAfter) return false;
            }

            // 校验：早餐后 < 晚餐后
            if (breakfastAfter != null && dinnerAfter != null) {
                if (breakfastAfter >= dinnerAfter) return false;
            }

            return true;
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
