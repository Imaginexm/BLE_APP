package com.mwn.yhble.ui.home;

import android.app.Application;
import android.util.Log;
import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.mwn.yhble.data.model.CellState;
import com.mwn.yhble.data.model.Medication;
import com.mwn.yhble.data.model.PillBox;
import com.mwn.yhble.data.model.PillCell;
import com.mwn.yhble.data.model.Prescription;
import com.mwn.yhble.data.repository.LocalDataRepository;
import com.mwn.yhble.utils.AlarmScheduler;
import com.mwn.yhble.utils.NotificationHelper;
import com.mwn.yhble.utils.SharedPreferencesUtil;
import android.util.Pair;

// 蓝牙相关导入
import com.mwn.yhble.ui.base.BaseBleViewModel;
import com.mwn.yhble.utils.BleDeviceManager;
import com.mwn.yhble.utils.BluetoothCommandUtils;
import com.mwn.yhble.utils.MyUtils;
import com.mwn.yhble.service.BluetoothLeService;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Date;
import java.text.SimpleDateFormat;
import java.util.Locale;
import android.os.Handler;
import android.os.Looper;

public class HomeViewModel extends BaseBleViewModel {
    private static final String TAG = "HomeViewModel";
    
    // 创建 Repository 实例
    private final LocalDataRepository repository;

    // --- LiveData 定义 ---
    
    // 蓝牙通讯相关
    private final MutableLiveData<byte[]> receivedData = new MutableLiveData<>();
    private final MutableLiveData<byte[]> sendData = new MutableLiveData<>();
    private final MutableLiveData<String> ble_ack = new MutableLiveData<>();

    // 私有的、可变的 LiveData，只在 ViewModel 内部进行修改
    private final MutableLiveData<List<PillBox>> pillBoxes = new MutableLiveData<>();
    private final MutableLiveData<String> connectionStatus = new MutableLiveData<>();
    
    // 弹窗数据：Pair<药盒名, 时间Map>
    private final MutableLiveData<Pair<String, Map<String, String>>> alarmTimesData = new MutableLiveData<>();

    public HomeViewModel(@NonNull Application application) {
        super(application);
        repository = LocalDataRepository.getInstance(application);
        SharedPreferencesUtil.init(application);
        NotificationHelper.createNotificationChannel(application);
        
        // 设置每日5点更新检查
        setupDailyUpdateChecker();
        
        loadHomePageData();
    }

    // 公开的Getter方法
    public LiveData<List<PillBox>> getPillBoxes() { return pillBoxes; }
    public LiveData<String> getConnectionStatus() { return connectionStatus; }
    public LiveData<Pair<String, Map<String, String>>> getAlarmTimesData() { return alarmTimesData; }
    
    // 蓝牙相关的公开方法
    public LiveData<byte[]> getReceivedData() { return receivedData; }
    public LiveData<byte[]> getSendData() { return sendData; }
    public LiveData<String> getBleAck() { return ble_ack; }

    /**
     * 异步加载主页所需的所有数据。
     */
    private void loadHomePageData() {
        new Thread(() -> {
            try {
                String currentUserId = "user_001";

                // 1. 先拿到原始的药盒列表 (此时里面的 cells 都是空的)
                List<PillBox> rawPillBoxes = repository.getWatchedPillBoxesForUser(currentUserId);

                // 2. 遍历每个药盒，计算它真实的格子数据
                List<PillBox> calculatedPillBoxes = new ArrayList<>();
                for (PillBox pillBox : rawPillBoxes) {
                    // 获取该药盒的处方信息
                    Prescription prescription = repository.getActivePrescriptionForPillBox(pillBox.getPillBoxId());
                    
                    Map<String, String> alarmTimes;
                    if (prescription != null && prescription.getReminderTimes() != null && !prescription.getReminderTimes().isEmpty()) {
                        alarmTimes = prescription.getReminderTimes();
                    } else {
                        // 如果没有处方，使用默认的闹钟时间
                        alarmTimes = getDefaultAlarmTimes();
                    }
                    
                    // 生成格子数据
                    List<PillCell> cells = generatePillCells(pillBox.getPillBoxId(), alarmTimes);
                    
                    // 创建新的PillBox对象并设置计算后的cells
                    PillBox calculatedPillBox = new PillBox(
                        pillBox.getPillBoxId(),
                        pillBox.getOwnerUserId(), 
                        pillBox.getNickname(),
                        pillBox.getBatteryLevel(),
                        pillBox.isConnected(),
                        cells,
                        pillBox.getDaysRemaining()
                    );
                    
                    calculatedPillBoxes.add(calculatedPillBox);
                }

                // 3. 把计算好的数据发送给 UI
                pillBoxes.postValue(calculatedPillBoxes);

                // 4. 更新连接状态
                String statusText;
                if (!calculatedPillBoxes.isEmpty()) {
                    PillBox firstBox = calculatedPillBoxes.get(0);
                    if (firstBox.isConnected()) {
                        statusText = "已连接：" + firstBox.getNickname();
                    } else {
                        statusText = "未连接";
                    }
                } else {
                    statusText = "暂无绑定设备";
                }
                connectionStatus.postValue(statusText);

            } catch (Exception e) {
                Log.e(TAG, "加载主页数据失败", e);
                connectionStatus.postValue("加载数据失败");
            }
        }).start();
    }

    // --- 闹钟时间处理逻辑 ---

    public void loadAlarmTimesFor(String pillBoxId, String pillBoxName) {
        new Thread(() -> {
            try {
                // 1. 获取处方
                Prescription prescription = repository.getActivePrescriptionForPillBox(pillBoxId);

                Map<String, String> finalTimesMap;

                if (prescription != null && prescription.getReminderTimes() != null && !prescription.getReminderTimes().isEmpty()) {
                    finalTimesMap = prescription.getReminderTimes();
                } else {
                    // 如果没有处方，使用默认时间
                    finalTimesMap = getDefaultAlarmTimes();
                }

                Log.d(TAG, "ViewModel 加载到的时间: " + finalTimesMap);
                // 发送给UI
                alarmTimesData.postValue(new Pair<>(pillBoxName, finalTimesMap));

            } catch (Exception e) {
                Log.e(TAG, "加载闹钟时间失败", e);
            }
        }).start();
    }

    /**
     * 获取默认的闹钟时间设置
     */
    private Map<String, String> getDefaultAlarmTimes() {
        Map<String, String> defaultTimes = new LinkedHashMap<>();
        defaultTimes.put("早餐前", "07:30");
        defaultTimes.put("午餐前", "11:30");
        defaultTimes.put("晚餐前", "17:30");
        return defaultTimes;
    }

    /**
     * 核心算法：根据药品列表计算需要的时间槽
     */
    private Map<String, String> calculateDefaultAlarmTimes(List<Medication> medications) {
        // 1. 定义标准时间轴（排序顺序）和默认时间
        Map<String, String> standardTimeline = new LinkedHashMap<>();
        standardTimeline.put("早餐前", "07:30");
        standardTimeline.put("早餐后", "08:30");
        standardTimeline.put("午餐前", "11:30");
        standardTimeline.put("午餐后", "12:30");
        standardTimeline.put("晚餐前", "17:30");
        standardTimeline.put("晚餐后", "18:30");

        // 用一个 Set 来收集所有需要的时刻（自动去重）
        List<String> requiredSlots = new ArrayList<>();

        // 2. 遍历每种药，收集时间槽
        if (medications != null) {
            for (Medication med : medications) {
                String takingMethod = med.getMealRelation();
                if (takingMethod != null) {
                    if (takingMethod.contains("餐前")) {
                        if (!requiredSlots.contains("早餐前")) requiredSlots.add("早餐前");
                        if (!requiredSlots.contains("午餐前")) requiredSlots.add("午餐前");
                        if (!requiredSlots.contains("晚餐前")) requiredSlots.add("晚餐前");
                    } else if (takingMethod.contains("餐后")) {
                        if (!requiredSlots.contains("早餐后")) requiredSlots.add("早餐后");
                        if (!requiredSlots.contains("午餐后")) requiredSlots.add("午餐后");
                        if (!requiredSlots.contains("晚餐后")) requiredSlots.add("晚餐后");
                    }
                }
            }
        }

        // 3. 排序并生成最终 Map
        Map<String, String> sortedMap = new LinkedHashMap<>();
        for (String slotName : standardTimeline.keySet()) {
            if (requiredSlots.contains(slotName)) {
                sortedMap.put(slotName, standardTimeline.get(slotName));
            }
        }

        Log.d(TAG, "正在计算闹钟，药品数量: " + (medications != null ? medications.size() : 0));

        // 兜底：如果算出是空的（比如没药，或者逻辑覆盖不到），默认给个早餐后
        if (sortedMap.isEmpty()) {
            sortedMap.put("早餐后", "08:30");
        }

        return sortedMap;
    }

    // 保存闹钟时间并刷新药格状态
    public void saveAlarmTimes(String pillBoxId, Map<String, String> newTimes) {
        new Thread(() -> {
            try {
                // 1. 保存到SharedPreferences（临时存储）
                StringBuilder sb = new StringBuilder();
                for (Map.Entry<String, String> entry : newTimes.entrySet()) {
                    if (sb.length() > 0) sb.append(";");
                    sb.append(entry.getKey()).append(":").append(entry.getValue());
                }
                SharedPreferencesUtil.saveString("alarm_times_" + pillBoxId, sb.toString());

                // 2. 更新处方数据
                Prescription prescription = repository.getActivePrescriptionForPillBox(pillBoxId);
                if (prescription != null) {
                    prescription.setReminderTimes(newTimes);
                    // 这里应该调用repository的更新方法，但现在CSV是只读的，所以暂时跳过
                }

                // 3. 设置系统闹钟
                if (AlarmScheduler.canScheduleExactAlarms(getApplication())) {
                    AlarmScheduler.scheduleAlarms(getApplication(), pillBoxId, newTimes);
                }

                Log.d(TAG, "保存闹钟时间: " + pillBoxId + " -> " + newTimes);

                // 4. ⭐ 刷新药盒数据，重新计算药格状态
                refreshPillBoxCells(pillBoxId, newTimes);

            } catch (Exception e) {
                Log.e(TAG, "保存闹钟时间失败", e);
            }
        }).start();
    }

    /**
     * 刷新指定药盒的药格状态
     * @param pillBoxId 药盒ID
     * @param newTimes 新的闹钟时间
     */
    private void refreshPillBoxCells(String pillBoxId, Map<String, String> newTimes) {
        List<PillBox> currentList = pillBoxes.getValue();
        if (currentList == null || currentList.isEmpty()) {
            return;
        }

        List<PillBox> updatedList = new ArrayList<>();
        for (PillBox pillBox : currentList) {
            if (pillBox.getPillBoxId().equals(pillBoxId)) {
                // 重新生成该药盒的格子数据
                List<PillCell> newCells = generatePillCells(pillBoxId, newTimes);
                
                // 创建新的PillBox对象
                PillBox updatedPillBox = new PillBox(
                    pillBox.getPillBoxId(),
                    pillBox.getOwnerUserId(),
                    pillBox.getNickname(),
                    pillBox.getBatteryLevel(),
                    pillBox.isConnected(),
                    newCells,
                    pillBox.getDaysRemaining()
                );
                updatedList.add(updatedPillBox);
                Log.d(TAG, "已刷新药盒 " + pillBoxId + " 的药格状态");
            } else {
                updatedList.add(pillBox);
            }
        }

        // 更新LiveData，通知UI刷新
        pillBoxes.postValue(updatedList);
    }

    /**
     * 核心功能：根据 闹钟配置 和 服药记录，生成 28 个格子的状态
     * @param pillBoxId 药盒ID
     * @param alarmTimes 闹钟配置 Map (例如 {"早餐": "08:00", "晚餐": "18:00"})
     */
    private List<PillCell> generatePillCells(String pillBoxId, Map<String, String> alarmTimes) {
        // 检查是否需要每日更新
        if (shouldPerformDailyUpdate()) {
            performDailyUpdate();
            return new ArrayList<>(); // 返回空列表，等待重新加载
        }

        List<PillCell> cellList = new ArrayList<>();
        long currentTime = System.currentTimeMillis();

        // 1. 获取已服用的记录（从 SharedPreferences 读取）
        Map<Integer, Long> takenRecords = new LinkedHashMap<>();
        for (int i = 0; i < 28; i++) {
            long takenTime = SharedPreferencesUtil.getTakenRecord(getApplication(), pillBoxId, i);
            if (takenTime > 0) {
                takenRecords.put(i, takenTime);
            }
        }

        // 2. 将闹钟时间排序 (按时间先后，保持键值对应关系)
        List<Map.Entry<String, String>> sortedEntries = new ArrayList<>(alarmTimes.entrySet());
        Collections.sort(sortedEntries, new Comparator<Map.Entry<String, String>>() {
            @Override
            public int compare(Map.Entry<String, String> a, Map.Entry<String, String> b) {
                return a.getValue().compareTo(b.getValue()); // 按时间值排序 "08:00" < "12:00"
            }
        });
        int dosesPerDay = sortedEntries.size(); // 一天几顿

        // 3. 获取今天的开始时间（用于判断是否为今日药格）
        Calendar todayStart = Calendar.getInstance();
        todayStart.set(Calendar.HOUR_OF_DAY, 0);
        todayStart.set(Calendar.MINUTE, 0);
        todayStart.set(Calendar.SECOND, 0);
        todayStart.set(Calendar.MILLISECOND, 0);
        long todayStartMillis = todayStart.getTimeInMillis();
        long tomorrowStartMillis = todayStartMillis + 24 * 60 * 60 * 1000L;

        // 4. 开始生成 28 个格子 (7天 * 4列)
        for (int row = 0; row < 7; row++) { // 7天
            for (int col = 0; col < 4; col++) { // 4列
                int index = row * 4 + col;
                
                // 计算这个格子对应的时间
                long dayOffset = row * 24 * 60 * 60 * 1000L; // 天数偏移（毫秒）
                long cellDayStart = todayStartMillis + dayOffset;
                
                // 判断是否为今日药格
                boolean isTodayCell = (cellDayStart >= todayStartMillis && cellDayStart < tomorrowStartMillis);
                
                String displayTime = "";
                long planTime = 0;
                
                if (col < dosesPerDay && col < sortedEntries.size()) {
                    // 有对应的服药时间
                    String timeStr = sortedEntries.get(col).getValue(); // 格式 "08:00"
                    String[] parts = timeStr.split(":");
                    if (parts.length == 2) {
                        try {
                            int hour = Integer.parseInt(parts[0]);
                            int minute = Integer.parseInt(parts[1]);
                            
                            planTime = todayStartMillis + dayOffset + hour * 60 * 60 * 1000L + minute * 60 * 1000L;
                            displayTime = timeStr;
                        } catch (NumberFormatException e) {
                            // 时间格式错误，使用默认值
                            displayTime = "";
                        }
                    }
                } else {
                    // 没有对应的服药时间，格子为空
                    displayTime = "";
                }
                
                // 判断格子状态 (使用新的状态判断逻辑)
                CellState state = determineCellState(index, planTime, currentTime, takenRecords, displayTime.isEmpty(), isTodayCell);
                
                PillCell cell = new PillCell(index, displayTime, planTime, state, false);
                cellList.add(cell);
            }
        }

        // 5. 计算 isNext (找到第一个 "UPCOMING" 或 "ACTIVE" 或 "MISSED" 的格子)
        boolean foundNext = false;
        for (int i = 0; i < cellList.size(); i++) {
            PillCell cell = cellList.get(i);
            if (!foundNext && (cell.getState() == CellState.UPCOMING || 
                             cell.getState() == CellState.ACTIVE || 
                             cell.getState() == CellState.MISSED)) {
                cell.setNext(true);
                foundNext = true;
            }
        }

        return cellList;
    }

    /**
     * 辅助方法：判断单个格子的基本状态
     * @param isTodayCell 是否为今日药格
     */
    private CellState determineCellState(int index, long planTime, long now, 
                                       Map<Integer, Long> records, boolean isEmpty, boolean isTodayCell) {
        // 1. 如果没有计划时间，格子为空
        if (isEmpty || planTime == 0) {
            return CellState.EMPTY;
        }
        
        // 2. 检查是否已服 (优先级最高) - 已服药的格子变为空格子
        if (records.containsKey(index)) {
            return CellState.EMPTY;
        }

        // 3. 检查是否漏服 (超过30分钟)
        if (now > planTime + 30 * 60 * 1000) {
            return CellState.MISSED;
        }

        // 4. 检查是否正在提醒中 (到了时间但还没漏服)
        if (now >= planTime && now <= planTime + 30 * 60 * 1000) {
            return CellState.ACTIVE;
        }

        // 5. 新逻辑：今天的药格显示UPCOMING，其他显示IDLE
        if (isTodayCell && now < planTime) {
            return CellState.UPCOMING;  // 今天待服药
        } else {
            return CellState.IDLE;      // 未来的药格
        }
    }

    // 模拟获取通知
    public List<String> getNotifications() {
        return java.util.Arrays.asList("电量低提醒", "服药提醒");
    }

    // 模拟绑定设备
    public void bindDevice(String id) {
        loadHomePageData(); // 刷新
    }

    /**
     * (可选) 提供一个下拉刷新的方法。
     * Fragment 可以调用这个方法来强制重新加载数据。
     */
    public void onRefresh() {
        loadHomePageData();
    }

    /**
     * 标记某个药格为已服药
     * @param pillBoxId 药盒ID
     * @param cellIndex 药格索引
     */
    public void markCellAsTaken(String pillBoxId, int cellIndex) {
        // 1. 保存到 SharedPreferences
        SharedPreferencesUtil.saveTakenRecord(getApplication(), pillBoxId, cellIndex, System.currentTimeMillis());
        
        // 2. 获取当前药盒的闹钟时间配置
        Map<String, String> currentAlarmTimes = getCurrentAlarmTimes(pillBoxId);
        
        // 3. 刷新UI
        refreshPillBoxCells(pillBoxId, currentAlarmTimes);
        
        Log.d(TAG, "标记药格 " + cellIndex + " 为已服药");
    }

    /**
     * 获取指定药盒的当前闹钟时间配置
     * @param pillBoxId 药盒ID
     * @return 闹钟时间配置 Map
     */
    private Map<String, String> getCurrentAlarmTimes(String pillBoxId) {
        Map<String, String> alarmTimes = new LinkedHashMap<>();
        
        try {
            // 从处方数据获取闹钟时间配置
            Prescription prescription = repository.getActivePrescriptionForPillBox(pillBoxId);
            if (prescription != null) {
                Map<String, String> reminderTimesMap = prescription.getReminderTimes();
                if (reminderTimesMap != null && !reminderTimesMap.isEmpty()) {
                    // 直接复制 Map 内容
                    alarmTimes.putAll(reminderTimesMap);
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "获取处方闹钟时间出错: " + e.getMessage());
        }
        
        // 如果没有获取到任何时间，使用默认值
        if (alarmTimes.isEmpty()) {
            alarmTimes.put("早餐后", "08:00");
            alarmTimes.put("晚餐后", "18:00");
        }
        
        return alarmTimes;
    }

    /**
     * 设置每日更新检查器
     */
    private void setupDailyUpdateChecker() {
        Handler handler = new Handler(Looper.getMainLooper());
        
        // 每小时检查一次是否需要执行每日更新
        Runnable dailyChecker = new Runnable() {
            @Override
            public void run() {
                if (shouldPerformDailyUpdate()) {
                    performDailyUpdate();
                }
                // 1小时后再次检查
                handler.postDelayed(this, 60 * 60 * 1000);
            }
        };
        
        handler.post(dailyChecker);
    }

    /**
     * 检查是否需要进行每日状态更新
     */
    private boolean shouldPerformDailyUpdate() {
        String lastUpdateDate = SharedPreferencesUtil.loadString("last_daily_update", "");
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
        
        // 如果今天还没更新过，且当前时间>=5:00
        if (!today.equals(lastUpdateDate)) {
            Calendar now = Calendar.getInstance();
            int hour = now.get(Calendar.HOUR_OF_DAY);
            if (hour >= 5) {
                return true;
            }
        }
        return false;
    }

    /**
     * 执行每日状态更新
     */
    private void performDailyUpdate() {
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
        SharedPreferencesUtil.saveString("last_daily_update", today);
        
        // 刷新所有药盒的状态
        loadHomePageData();
        
        Log.d(TAG, "执行每日状态更新: " + today);
    }

    // ========== 蓝牙通讯相关方法 ==========

    @Override
    protected void handleDeviceFound(android.bluetooth.BluetoothDevice device) {
        Log.d(TAG, "发现设备: " + device.getName() + " (" + device.getAddress() + ")");
    }

    @Override
    public void handleDataReceived(byte[] data) {
        Log.d(TAG, "收到数据: " + MyUtils.bytesToHexString(data));
        receivedData.postValue(data);

        // 解析蓝牙命令响应
        BluetoothCommandUtils.CommandResult result = BluetoothCommandUtils.parseResponse(data);
        if (result == null) return;
        
        Log.i(TAG, String.format("RECV CMD = %02X", result.commandType));

        if (result.commandType == BluetoothCommandUtils.CMD_DEVICE_ID && result.getDataAsString() != null) {
            ble_ack.postValue("read_device_id:ok");
            // 设备ID读取成功后，设置RTC时间
            new Handler(Looper.getMainLooper()).postDelayed(() -> {
                writeCmdRTC();
            }, 1000);
        } else if (result.commandType == BluetoothCommandUtils.CMD_RTC_SET) {
            if (result.responseType == BluetoothCommandUtils.TYPE_WRITE_RESPONSE) {
                ble_ack.postValue("write_rtc_ack:ok");
                // RTC设置完成后，发送下一个药格时间
                new Handler(Looper.getMainLooper()).postDelayed(() -> {
                    sendNextAlarmToDevice();
                }, 500);
            }
        } else if (result.commandType == BluetoothCommandUtils.CMD_ALARM_CLOCK) {
            if (result.responseType == BluetoothCommandUtils.TYPE_WRITE_RESPONSE) {
                ble_ack.postValue("write_alarm_clock:ok");
            }
        } else if (result.commandType == BluetoothCommandUtils.CMD_NOTIFY_UPLOAD_EVENT) {
            ble_ack.postValue("receive_event");
            // 处理药盒事件：将当前药格标记为已服药
            handleMedicineEvent();
        }
    }

    @Override
    protected void onPageActive() {
        Log.d(TAG, "主页激活");
        // 获取保存的设备信息并自动连接
        BleDeviceManager.BleDeviceInfo deviceInfo = BleDeviceManager.getInstance(getApplication()).getSavedDeviceInfo();
        if (deviceInfo != null) {
            Log.d(TAG, "自动连接保存的设备: " + deviceInfo.name + " (" + deviceInfo.address + ")");
            connectToDevice(deviceInfo.address);
        } else {
            Log.d(TAG, "没有保存的设备信息");
            connectionStatus.postValue("未找到保存的设备");
        }
    }

    @Override
    public void onConnectionStateChange(int newState) {
        super.onConnectionStateChange(newState);
        Log.d(TAG, "连接状态变化: " + newState);
        
        switch (newState) {
            case BluetoothLeService.STATE_CONNECTED:
                // 获取当前连接的设备地址
                String deviceAddress = mainActivity != null ? mainActivity.getConnectedDeviceAddress() : null;
                if (deviceAddress != null) {
                    connectionStatus.postValue("已连接: " + deviceAddress);
                } else {
                    connectionStatus.postValue("已连接");
                }
                // 连接成功后发送下一个药格时间
                sendNextCellTimeToDevice();
                break;
            case BluetoothLeService.STATE_DISCONNECTED:
                connectionStatus.postValue("未连接");
                break;
            case BluetoothLeService.STATE_CONNECTING:
                connectionStatus.postValue("正在连接...");
                break;
            case BluetoothLeService.STATE_DISCONNECTING:
                connectionStatus.postValue("正在断开...");
                break;
        }
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        Log.d(TAG, "HomeViewModel销毁，保持蓝牙连接");
    }

    // ========== 蓝牙命令方法 ==========

    public void writeCmdRTC() {
        byte[] a = BluetoothCommandUtils.generateWriteRTCCommand();
        sendData.postValue(a);
        writeData(a);
    }

    public void writeCmdAlarmClock(int enable, int year, int month, int day, int hour, int minute, int second) {
        byte[] a = BluetoothCommandUtils.generateWriteAlarmClockCommand(enable, year, month, day, hour, minute, second);
        sendData.postValue(a);
        writeData(a);
    }

    public void readCmdDeviceNo() {
        byte[] a = BluetoothCommandUtils.generateReadDeviceIdCommand();
        sendData.postValue(a);
        writeData(a);
    }

    // ========== 药格与蓝牙交互逻辑 ==========

    /**
     * 找到下一个未服药的药格
     */
    private PillCell findNextUnmedicatedCell() {
        List<PillBox> currentBoxes = pillBoxes.getValue();
        if (currentBoxes == null || currentBoxes.isEmpty()) return null;

        // 遍历所有药盒
        for (PillBox pillBox : currentBoxes) {
            List<PillCell> cells = pillBox.getCells();
            if (cells != null) {
                for (PillCell cell : cells) {
                    CellState state = cell.getState();
                    // 找到第一个未服药状态的药格
                    if (state == CellState.IDLE || state == CellState.UPCOMING || state == CellState.ACTIVE) {
                        return cell;
                    }
                }
            }
        }
        return null;
    }

    /**
     * 连接成功后发送下一个药格时间给设备
     */
    private void sendNextCellTimeToDevice() {
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            readCmdDeviceNo();
        }, 1000);
    }

    /**
     * 处理收到药盒事件，将当前药格标记为已服药并更新下一个
     */
    public void handleMedicineEvent() {
        PillCell nextCell = findNextUnmedicatedCell();
        if (nextCell == null) {
            Log.d(TAG, "没有找到未服药的药格");
            return;
        }

        // 将药格状态设置为EMPTY（已服药）
        markCellAsTaken(getCurrentPillBoxId(), nextCell.getIndex());
        
        // 刷新数据
        loadHomePageData();
        
        // 发送下一个药格时间到设备
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            sendNextAlarmToDevice();
        }, 500);
        
        Log.d(TAG, "药格 " + nextCell.getIndex() + " 已标记为已服药");
    }

    /**
     * 获取当前药盒ID（简化实现，取第一个药盒）
     */
    private String getCurrentPillBoxId() {
        List<PillBox> currentBoxes = pillBoxes.getValue();
        if (currentBoxes != null && !currentBoxes.isEmpty()) {
            return currentBoxes.get(0).getPillBoxId();
        }
        return "default_pillbox";
    }

    /**
     * 发送下一个药格时间到设备
     */
    private void sendNextAlarmToDevice() {
        PillCell nextCell = findNextUnmedicatedCell();
        if (nextCell != null && nextCell.getPlanTimestamp() > 0) {
            Calendar cal = Calendar.getInstance();
            cal.setTimeInMillis(nextCell.getPlanTimestamp());
            
            writeCmdAlarmClock(1,
                    cal.get(Calendar.YEAR),
                    cal.get(Calendar.MONTH) + 1,
                    cal.get(Calendar.DAY_OF_MONTH),
                    cal.get(Calendar.HOUR_OF_DAY),
                    cal.get(Calendar.MINUTE),
                    0);
            
            Log.d(TAG, "发送下一个药格时间到设备: " + nextCell.getDisplayTime());
        }
    }
}
