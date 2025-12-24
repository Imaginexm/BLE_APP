package com.mwn.yhble.data.datasource;

import android.content.Context;
import android.content.res.AssetManager;
import android.util.Log;

import com.mwn.yhble.data.model.Binding;
import com.mwn.yhble.data.model.Medication;
import com.mwn.yhble.data.model.PillBox;
import com.mwn.yhble.data.model.PillCell;
import com.mwn.yhble.data.model.CellState;
import com.mwn.yhble.data.model.Prescription;
import com.mwn.yhble.data.model.User;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 本地CSV文件数据源
 * 负责从assets目录读取CSV文件并解析为数据模型
 */
public class LocalAssetDataSource {
    private static final String TAG = "LocalAssetDataSource";
    
    private static final String USERS_FILE = "users.csv";
    private static final String PILLBOXES_FILE = "pillboxes.csv";
    private static final String PRESCRIPTIONS_FILE = "prescriptions.csv";
    private static final String BINDINGS_FILE = "bindings.csv";
    
    private static LocalAssetDataSource instance;
    private final Context context;
    
    private LocalAssetDataSource(Context context) {
        this.context = context.getApplicationContext();
    }
    
    public static synchronized LocalAssetDataSource getInstance(Context context) {
        if (instance == null) {
            instance = new LocalAssetDataSource(context);
        }
        return instance;
    }
    
    /**
     * 读取所有用户数据
     */
    public List<User> getUsers() {
        List<User> users = new ArrayList<>();
        try {
            List<String[]> rows = readCsvFile(USERS_FILE);
            // 跳过header行
            for (int i = 1; i < rows.size(); i++) {
                String[] row = rows.get(i);
                if (row.length >= 4) {
                    User user = new User(
                        row[0].trim(), // userId
                        row[1].trim(), // phoneNumber
                        row[2].trim(), // password
                        row[3].trim()  // nickname
                    );
                    users.add(user);
                }
            }
            Log.d(TAG, "加载用户数据: " + users.size() + " 个用户");
        } catch (Exception e) {
            Log.e(TAG, "读取用户数据失败", e);
        }
        return users;
    }
    
    /**
     * 读取所有药盒数据
     */
    public List<PillBox> getPillBoxes() {
        List<PillBox> pillBoxes = new ArrayList<>();
        try {
            List<String[]> rows = readCsvFile(PILLBOXES_FILE);
            // 跳过header行
            for (int i = 1; i < rows.size(); i++) {
                String[] row = rows.get(i);
                if (row.length >= 6) {
                    PillBox pillBox = new PillBox(
                        row[0].trim(), // pillBoxId
                        row[1].trim(), // ownerUserId
                        row[2].trim()  // nickname
                    );
                    pillBox.setBatteryLevel(Integer.parseInt(row[3].trim()));
                    pillBox.setConnected(Boolean.parseBoolean(row[4].trim()));
                    pillBox.setDaysRemaining(Integer.parseInt(row[5].trim()));
                    
                    // 生成默认的药格数据 (28个格子)
                    List<PillCell> cells = generateDefaultCells();
                    pillBox.setCells(cells);
                    
                    pillBoxes.add(pillBox);
                }
            }
            Log.d(TAG, "加载药盒数据: " + pillBoxes.size() + " 个药盒");
        } catch (Exception e) {
            Log.e(TAG, "读取药盒数据失败", e);
        }
        return pillBoxes;
    }
    
    /**
     * 读取所有处方数据
     */
    public List<Prescription> getPrescriptions() {
        List<Prescription> prescriptions = new ArrayList<>();
        try {
            List<String[]> rows = readCsvFile(PRESCRIPTIONS_FILE);
            // 跳过header行
            for (int i = 1; i < rows.size(); i++) {
                String[] row = rows.get(i);
                if (row.length >= 6) {
                    Prescription prescription = new Prescription(
                        row[0].trim(), // prescriptionId
                        row[1].trim(), // boundPillBoxId
                        row[2].trim().replaceAll("\"", ""), // name (移除引号)
                        row[3].trim(), // effectiveDateStart
                        row[4].trim(), // effectiveDateEnd
                        Boolean.parseBoolean(row[5].trim()), // isActive
                        row[6].trim(), // dataFileName
                        new ArrayList<>(), // medications (稍后加载)
                        new HashMap<>()    // reminderTimes (稍后解析)
                    );
                    
                    // 解析提醒时间 (如果有的话)
                    if (row.length > 7 && !row[7].trim().isEmpty()) {
                        Map<String, String> reminderTimes = parseReminderTimes(row[7].trim());
                        prescription.setReminderTimes(reminderTimes);
                    }
                    
                    // 加载对应的药物数据
                    List<Medication> medications = getMedicationsForPrescription(prescription.getDataFileName());
                    prescription.setMedications(medications);
                    
                    prescriptions.add(prescription);
                }
            }
            Log.d(TAG, "加载处方数据: " + prescriptions.size() + " 个处方");
        } catch (Exception e) {
            Log.e(TAG, "读取处方数据失败", e);
        }
        return prescriptions;
    }
    
    /**
     * 读取绑定关系数据
     */
    public List<Binding> getBindings() {
        List<Binding> bindings = new ArrayList<>();
        try {
            List<String[]> rows = readCsvFile(BINDINGS_FILE);
            // 跳过header行
            for (int i = 1; i < rows.size(); i++) {
                String[] row = rows.get(i);
                if (row.length >= 3) {
                    Binding binding = new Binding(
                        row[0].trim(), // bindingId
                        row[1].trim(), // watcherUserId
                        row[2].trim()  // watchedPillBoxId
                    );
                    bindings.add(binding);
                }
            }
            Log.d(TAG, "加载绑定数据: " + bindings.size() + " 个绑定关系");
        } catch (Exception e) {
            Log.e(TAG, "读取绑定数据失败", e);
        }
        return bindings;
    }
    
    /**
     * 根据处方文件名读取对应的药物数据
     */
    public List<Medication> getMedicationsForPrescription(String fileName) {
        List<Medication> medications = new ArrayList<>();
        try {
            List<String[]> rows = readCsvFile(fileName);
            // 跳过header行
            for (int i = 1; i < rows.size(); i++) {
                String[] row = rows.get(i);
                if (row.length >= 7) {
                    // 解析图标资源名称为资源ID (这里需要动态获取资源ID)
                    int iconResId = getIconResourceId(row[6].trim());
                    
                    Medication medication = new Medication(
                        row[0].trim(), // medicationId
                        row[1].trim(), // name
                        Integer.parseInt(row[2].trim()), // dosePerTime
                        Integer.parseInt(row[3].trim()), // timesPerDay
                        row[4].trim(), // mealRelation
                        row[5].trim().replaceAll("\"", ""), // displayInstruction
                        iconResId, // iconResId
                        Integer.parseInt(row[2].trim()) * Integer.parseInt(row[3].trim()) // dailyDose
                    );
                    medications.add(medication);
                }
            }
            Log.d(TAG, "加载药物数据 " + fileName + ": " + medications.size() + " 种药物");
        } catch (Exception e) {
            Log.e(TAG, "读取药物数据失败: " + fileName, e);
        }
        return medications;
    }
    
    /**
     * 根据用户ID查找用户
     */
    public User getUserById(String userId) {
        List<User> users = getUsers();
        for (User user : users) {
            if (user.getUserId().equals(userId)) {
                return user;
            }
        }
        return null;
    }
    
    /**
     * 根据药盒ID查找药盒
     */
    public PillBox getPillBoxById(String pillBoxId) {
        List<PillBox> pillBoxes = getPillBoxes();
        for (PillBox pillBox : pillBoxes) {
            if (pillBox.getPillBoxId().equals(pillBoxId)) {
                return pillBox;
            }
        }
        return null;
    }
    
    /**
     * 根据药盒ID查找相关处方
     */
    public List<Prescription> getPrescriptionsByPillBoxId(String pillBoxId) {
        List<Prescription> allPrescriptions = getPrescriptions();
        List<Prescription> filtered = new ArrayList<>();
        for (Prescription prescription : allPrescriptions) {
            if (prescription.getBoundPillBoxId().equals(pillBoxId)) {
                filtered.add(prescription);
            }
        }
        return filtered;
    }
    
    /**
     * 登录验证
     */
    public User validateLogin(String phoneNumber, String password) {
        List<User> users = getUsers();
        for (User user : users) {
            if (user.getPhoneNumber().equals(phoneNumber) && user.getPassword().equals(password)) {
                return user;
            }
        }
        return null;
    }
    
    // ===== 私有辅助方法 =====
    
    /**
     * 读取CSV文件的核心方法
     */
    private List<String[]> readCsvFile(String fileName) throws IOException {
        List<String[]> rows = new ArrayList<>();
        AssetManager assetManager = context.getAssets();
        
        try (InputStream inputStream = assetManager.open(fileName);
             BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, "UTF-8"))) {
            
            String line;
            while ((line = reader.readLine()) != null) {
                // 简单的CSV解析 (支持逗号分隔，但不处理复杂的引号嵌套)
                String[] row = line.split(",");
                rows.add(row);
            }
        }
        
        return rows;
    }
    
    /**
     * 解析提醒时间字符串
     * 格式: "早餐前:07:30|晚餐后:18:00"
     */
    private Map<String, String> parseReminderTimes(String reminderTimesStr) {
        Map<String, String> reminderTimes = new HashMap<>();
        if (reminderTimesStr != null && !reminderTimesStr.isEmpty()) {
            String[] pairs = reminderTimesStr.split("\\|");
            for (String pair : pairs) {
                String[] keyValue = pair.split(":");
                if (keyValue.length >= 3) {
                    String key = keyValue[0].trim();
                    String time = keyValue[1] + ":" + keyValue[2];
                    reminderTimes.put(key, time.trim());
                }
            }
        }
        return reminderTimes;
    }
    
    /**
     * 根据资源名称获取资源ID
     */
    private int getIconResourceId(String resourceName) {
        try {
            return context.getResources().getIdentifier(
                resourceName, 
                "drawable", 
                context.getPackageName()
            );
        } catch (Exception e) {
            Log.w(TAG, "无法找到图标资源: " + resourceName);
            return android.R.drawable.ic_dialog_info; // 使用默认图标
        }
    }
    
    /**
     * 生成默认的药格数据 (28个格子，7天 * 4次/天)
     */
    private List<PillCell> generateDefaultCells() {
        List<PillCell> cells = new ArrayList<>();
        String[] timeSlots = {"07:30", "12:00", "18:00", "22:00"};
        
        long currentTime = System.currentTimeMillis();
        long oneDayMs = 24 * 60 * 60 * 1000L;
        
        for (int day = 0; day < 7; day++) {
            for (int slot = 0; slot < 4; slot++) {
                int index = day * 4 + slot;
                String displayTime = timeSlots[slot];
                
                // 计算计划时间戳 (简化计算)
                long planTimestamp = currentTime + (day * oneDayMs) + (slot * 6 * 60 * 60 * 1000L);
                
                // 默认状态为IDLE
                CellState state = CellState.IDLE;
                
                PillCell cell = new PillCell(index, displayTime, planTimestamp, state, false);
                cells.add(cell);
            }
        }
        
        return cells;
    }
}
