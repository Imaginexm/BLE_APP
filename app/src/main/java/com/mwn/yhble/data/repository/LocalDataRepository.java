package com.mwn.yhble.data.repository;

import android.content.Context;
import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.mwn.yhble.data.model.User;
import com.mwn.yhble.data.model.PillBox;
import com.mwn.yhble.data.model.Prescription;
import com.mwn.yhble.data.model.Binding;
import com.mwn.yhble.data.datasource.LocalAssetDataSource;
import com.mwn.yhble.utils.FileUtils;
import com.mwn.yhble.utils.SharedPreferencesUtil;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

/**
 * 本地数据访问实现类
 * 使用文件存储和SharedPreferences作为数据源
 */
public class LocalDataRepository implements DataRepository {
    private static final String TAG = "LocalDataRepository";
    private static final String USER_FILE_NAME = "users.json";
    private static final String PILLBOX_FILE_NAME = "pill_boxes.json";
    private static final String PRESCRIPTION_FILE_NAME = "prescriptions.json";
    private static final String BINDING_FILE_NAME = "bindings.json";
    
    private static final String PREF_CURRENT_USER_ID = "current_user_id";
    
    private static LocalDataRepository instance;
    private final Context context;
    private final Gson gson;
    private final LocalAssetDataSource assetDataSource;
    
    // 缓存数据
    private final MutableLiveData<User> currentUser = new MutableLiveData<>();
    private final MutableLiveData<List<PillBox>> pillBoxes = new MutableLiveData<>();
    private final MutableLiveData<List<Prescription>> prescriptions = new MutableLiveData<>();
    private final MutableLiveData<List<Binding>> bindings = new MutableLiveData<>();
    
    // 新增：内存缓存（提升性能）
    private List<PillBox> allPillBoxesCache = null;
    private List<Prescription> allPrescriptionsCache = null;
    private List<Binding> allBindingsCache = null;
    
    private LocalDataRepository(Context context) {
        this.context = context.getApplicationContext();
        this.gson = new Gson();
        this.assetDataSource = LocalAssetDataSource.getInstance(context);
        loadData();
    }
    
    public static synchronized LocalDataRepository getInstance(Context context) {
        if (instance == null) {
            instance = new LocalDataRepository(context);
        }
        return instance;
    }
    
    @Override
    public LiveData<User> getCurrentUser() {
        return currentUser;
    }
    
    @Override
    public void setCurrentUser(User user) {
        currentUser.postValue(user);
        if (user != null) {
            SharedPreferencesUtil.saveString(PREF_CURRENT_USER_ID, user.getUserId());
        } else {
            SharedPreferencesUtil.removeKey(PREF_CURRENT_USER_ID);
        }
    }
    
    @Override
    public void saveUser(User user) {
        List<User> users = loadUsersFromFile();
        
        // 更新或添加用户
        boolean found = false;
        for (int i = 0; i < users.size(); i++) {
            if (users.get(i).getUserId().equals(user.getUserId())) {
                users.set(i, user);
                found = true;
                break;
            }
        }
        if (!found) {
            users.add(user);
        }
        
        saveUsersToFile(users);
        
        // 如果是当前用户，更新LiveData
        User current = currentUser.getValue();
        if (current != null && current.getUserId().equals(user.getUserId())) {
            currentUser.postValue(user);
        }
    }
    
    @Override
    public User getUserById(String userId) {
        return assetDataSource.getUserById(userId);
    }
    
    @Override
    public LiveData<List<PillBox>> getAllPillBoxes() {
        return pillBoxes;
    }
    
    @Override
    public LiveData<PillBox> getPillBoxById(String pillBoxId) {
        MutableLiveData<PillBox> result = new MutableLiveData<>();
        List<PillBox> boxes = pillBoxes.getValue();
        if (boxes != null) {
            for (PillBox box : boxes) {
                if (box.getPillBoxId().equals(pillBoxId)) {
                    result.setValue(box);
                    break;
                }
            }
        }
        return result;
    }
    
    @Override
    public void savePillBox(PillBox pillBox) {
        List<PillBox> boxes = pillBoxes.getValue();
        if (boxes == null) {
            boxes = new ArrayList<>();
        } else {
            boxes = new ArrayList<>(boxes);
        }
        
        // 更新或添加药盒
        boolean found = false;
        for (int i = 0; i < boxes.size(); i++) {
            if (boxes.get(i).getPillBoxId().equals(pillBox.getPillBoxId())) {
                boxes.set(i, pillBox);
                found = true;
                break;
            }
        }
        if (!found) {
            boxes.add(pillBox);
        }
        
        pillBoxes.postValue(boxes);
        savePillBoxesToFile(boxes);
    }
    
    @Override
    public void deletePillBox(String pillBoxId) {
        List<PillBox> boxes = pillBoxes.getValue();
        if (boxes != null) {
            boxes = new ArrayList<>(boxes);
            boxes.removeIf(box -> box.getPillBoxId().equals(pillBoxId));
            pillBoxes.postValue(boxes);
            savePillBoxesToFile(boxes);
        }
    }
    
    @Override
    public void updatePillBoxConnectionStatus(String pillBoxId, boolean isConnected) {
        List<PillBox> boxes = pillBoxes.getValue();
        if (boxes != null) {
            for (PillBox box : boxes) {
                if (box.getPillBoxId().equals(pillBoxId)) {
                    box.setConnected(isConnected);
                    savePillBox(box);
                    break;
                }
            }
        }
    }
    
    @Override
    public void updatePillBoxBatteryLevel(String pillBoxId, int batteryLevel) {
        List<PillBox> boxes = pillBoxes.getValue();
        if (boxes != null) {
            for (PillBox box : boxes) {
                if (box.getPillBoxId().equals(pillBoxId)) {
                    box.setBatteryLevel(batteryLevel);
                    savePillBox(box);
                    break;
                }
            }
        }
    }
    
    @Override
    public LiveData<List<Prescription>> getPrescriptionsByPillBoxId(String pillBoxId) {
        MutableLiveData<List<Prescription>> result = new MutableLiveData<>();
        List<Prescription> allPrescriptions = prescriptions.getValue();
        if (allPrescriptions != null) {
            List<Prescription> filtered = new ArrayList<>();
            for (Prescription prescription : allPrescriptions) {
                if (prescription.getBoundPillBoxId().equals(pillBoxId)) {
                    filtered.add(prescription);
                }
            }
            result.setValue(filtered);
        } else {
            result.setValue(new ArrayList<>());
        }
        return result;
    }
    
    @Override
    public LiveData<Prescription> getActivePrescriptionByPillBoxId(String pillBoxId) {
        MutableLiveData<Prescription> result = new MutableLiveData<>();
        List<Prescription> allPrescriptions = prescriptions.getValue();
        if (allPrescriptions != null) {
            for (Prescription prescription : allPrescriptions) {
                if (prescription.getBoundPillBoxId().equals(pillBoxId) && prescription.isActive()) {
                    result.setValue(prescription);
                    break;
                }
            }
        }
        return result;
    }
    
    @Override
    public void savePrescription(Prescription prescription) {
        List<Prescription> prescriptionList = prescriptions.getValue();
        if (prescriptionList == null) {
            prescriptionList = new ArrayList<>();
        } else {
            prescriptionList = new ArrayList<>(prescriptionList);
        }
        
        // 更新或添加处方
        boolean found = false;
        for (int i = 0; i < prescriptionList.size(); i++) {
            if (prescriptionList.get(i).getPrescriptionId().equals(prescription.getPrescriptionId())) {
                prescriptionList.set(i, prescription);
                found = true;
                break;
            }
        }
        if (!found) {
            prescriptionList.add(prescription);
        }
        
        prescriptions.postValue(prescriptionList);
        savePrescriptionsToFile(prescriptionList);
    }
    
    @Override
    public void deletePrescription(String prescriptionId) {
        List<Prescription> prescriptionList = prescriptions.getValue();
        if (prescriptionList != null) {
            prescriptionList = new ArrayList<>(prescriptionList);
            prescriptionList.removeIf(p -> p.getPrescriptionId().equals(prescriptionId));
            prescriptions.postValue(prescriptionList);
            savePrescriptionsToFile(prescriptionList);
        }
    }
    
    @Override
    public void activatePrescription(String prescriptionId) {
        List<Prescription> prescriptionList = prescriptions.getValue();
        if (prescriptionList != null) {
            for (Prescription prescription : prescriptionList) {
                if (prescription.getPrescriptionId().equals(prescriptionId)) {
                    prescription.setActive(true);
                    savePrescription(prescription);
                    break;
                }
            }
        }
    }
    
    @Override
    public void deactivatePrescription(String prescriptionId) {
        List<Prescription> prescriptionList = prescriptions.getValue();
        if (prescriptionList != null) {
            for (Prescription prescription : prescriptionList) {
                if (prescription.getPrescriptionId().equals(prescriptionId)) {
                    prescription.setActive(false);
                    savePrescription(prescription);
                    break;
                }
            }
        }
    }
    
    @Override
    public LiveData<List<Binding>> getBindingsByWatcherId(String watcherUserId) {
        MutableLiveData<List<Binding>> result = new MutableLiveData<>();
        List<Binding> allBindings = bindings.getValue();
        if (allBindings != null) {
            List<Binding> filtered = new ArrayList<>();
            for (Binding binding : allBindings) {
                if (binding.getWatcherUserId().equals(watcherUserId)) {
                    filtered.add(binding);
                }
            }
            result.setValue(filtered);
        } else {
            result.setValue(new ArrayList<>());
        }
        return result;
    }
    
    @Override
    public LiveData<List<Binding>> getBindingsByPillBoxId(String pillBoxId) {
        MutableLiveData<List<Binding>> result = new MutableLiveData<>();
        List<Binding> allBindings = bindings.getValue();
        if (allBindings != null) {
            List<Binding> filtered = new ArrayList<>();
            for (Binding binding : allBindings) {
                if (binding.getWatchedPillBoxId().equals(pillBoxId)) {
                    filtered.add(binding);
                }
            }
            result.setValue(filtered);
        } else {
            result.setValue(new ArrayList<>());
        }
        return result;
    }
    
    @Override
    public void saveBinding(Binding binding) {
        List<Binding> bindingList = bindings.getValue();
        if (bindingList == null) {
            bindingList = new ArrayList<>();
        } else {
            bindingList = new ArrayList<>(bindingList);
        }
        
        // 更新或添加绑定关系
        boolean found = false;
        for (int i = 0; i < bindingList.size(); i++) {
            if (bindingList.get(i).getBindingId().equals(binding.getBindingId())) {
                bindingList.set(i, binding);
                found = true;
                break;
            }
        }
        if (!found) {
            bindingList.add(binding);
        }
        
        bindings.postValue(bindingList);
        saveBindingsToFile(bindingList);
    }
    
    @Override
    public void deleteBinding(String bindingId) {
        List<Binding> bindingList = bindings.getValue();
        if (bindingList != null) {
            bindingList = new ArrayList<>(bindingList);
            bindingList.removeIf(b -> b.getBindingId().equals(bindingId));
            bindings.postValue(bindingList);
            saveBindingsToFile(bindingList);
        }
    }
    
    @Override
    public void syncData() {
        // TODO: 实现网络同步逻辑
        Log.d(TAG, "数据同步功能待实现");
    }
    
    @Override
    public void loadData() {
        Log.d(TAG, "开始加载CSV数据");
        
        // 从CSV数据源加载数据
        pillBoxes.postValue(assetDataSource.getPillBoxes());
        prescriptions.postValue(assetDataSource.getPrescriptions());
        bindings.postValue(assetDataSource.getBindings());
        
        // 加载当前用户
        String currentUserId = SharedPreferencesUtil.loadString(PREF_CURRENT_USER_ID, null);
        if (currentUserId != null && !currentUserId.isEmpty()) {
            User user = assetDataSource.getUserById(currentUserId);
            currentUser.postValue(user);
        }
        
        Log.d(TAG, "CSV数据加载完成");
    }
    
    @Override
    public void saveData() {
        Log.d(TAG, "开始保存数据到本地");
        
        List<PillBox> boxes = pillBoxes.getValue();
        if (boxes != null) {
            savePillBoxesToFile(boxes);
        }
        
        List<Prescription> prescriptionList = prescriptions.getValue();
        if (prescriptionList != null) {
            savePrescriptionsToFile(prescriptionList);
        }
        
        List<Binding> bindingList = bindings.getValue();
        if (bindingList != null) {
            saveBindingsToFile(bindingList);
        }
        
        Log.d(TAG, "数据保存完成");
    }
    
    @Override
    public User validateLogin(String phoneNumber, String password) {
        return assetDataSource.validateLogin(phoneNumber, password);
    }
    
    @Override
    public void clearCache() {
        currentUser.postValue(null);
        pillBoxes.postValue(new ArrayList<>());
        prescriptions.postValue(new ArrayList<>());
        bindings.postValue(new ArrayList<>());
    }
    
    // 私有方法：文件操作
    private List<User> loadUsersFromFile() {
        try {
            String json = FileUtils.readFromRootFile(context, USER_FILE_NAME);
            if (json != null && !json.isEmpty()) {
                Type type = new TypeToken<List<User>>(){}.getType();
                return gson.fromJson(json, type);
            }
        } catch (Exception e) {
            Log.e(TAG, "加载用户数据失败", e);
        }
        return new ArrayList<>();
    }
    
    private void saveUsersToFile(List<User> users) {
        try {
            String json = gson.toJson(users);
            FileUtils.writeToRootFile(context, USER_FILE_NAME, json);
        } catch (Exception e) {
            Log.e(TAG, "保存用户数据失败", e);
        }
    }
    
    private List<PillBox> loadPillBoxesFromFile() {
        try {
            String json = FileUtils.readFromRootFile(context, PILLBOX_FILE_NAME);
            if (json != null && !json.isEmpty()) {
                Type type = new TypeToken<List<PillBox>>(){}.getType();
                return gson.fromJson(json, type);
            }
        } catch (Exception e) {
            Log.e(TAG, "加载药盒数据失败", e);
        }
        return new ArrayList<>();
    }
    
    private void savePillBoxesToFile(List<PillBox> pillBoxList) {
        try {
            String json = gson.toJson(pillBoxList);
            FileUtils.writeToRootFile(context, PILLBOX_FILE_NAME, json);
        } catch (Exception e) {
            Log.e(TAG, "保存药盒数据失败", e);
        }
    }
    
    private List<Prescription> loadPrescriptionsFromFile() {
        try {
            String json = FileUtils.readFromRootFile(context, PRESCRIPTION_FILE_NAME);
            if (json != null && !json.isEmpty()) {
                Type type = new TypeToken<List<Prescription>>(){}.getType();
                return gson.fromJson(json, type);
            }
        } catch (Exception e) {
            Log.e(TAG, "加载处方数据失败", e);
        }
        return new ArrayList<>();
    }
    
    private void savePrescriptionsToFile(List<Prescription> prescriptionList) {
        try {
            String json = gson.toJson(prescriptionList);
            FileUtils.writeToRootFile(context, PRESCRIPTION_FILE_NAME, json);
        } catch (Exception e) {
            Log.e(TAG, "保存处方数据失败", e);
        }
    }
    
    private List<Binding> loadBindingsFromFile() {
        try {
            String json = FileUtils.readFromRootFile(context, BINDING_FILE_NAME);
            if (json != null && !json.isEmpty()) {
                Type type = new TypeToken<List<Binding>>(){}.getType();
                return gson.fromJson(json, type);
            }
        } catch (Exception e) {
            Log.e(TAG, "加载绑定数据失败", e);
        }
        return new ArrayList<>();
    }
    
    private void saveBindingsToFile(List<Binding> bindingList) {
        try {
            String json = gson.toJson(bindingList);
            FileUtils.writeToRootFile(context, BINDING_FILE_NAME, json);
        } catch (Exception e) {
            Log.e(TAG, "保存绑定数据失败", e);
        }
    }
    
    // ==================== 新增：业务逻辑增强方法 ====================
    
    /**
     * 获取SharedPreferences实例
     */
    private SharedPreferencesUtil getCustomPrefs() {
        return SharedPreferencesUtil.getInstance(context);
    }
    
    /**
     * 根据用户ID，获取该用户绑定的所有药盒列表
     */
    public List<PillBox> getWatchedPillBoxesForUser(String watcherId) {
        try {
            // 1. 确保药盒缓存已加载
            if (allPillBoxesCache == null) {
                allPillBoxesCache = assetDataSource.getPillBoxes();
            }
            
            // 2. 获取绑定关系
            if (allBindingsCache == null) {
                allBindingsCache = assetDataSource.getBindings();
            }
            
            // 3. 筛选用户绑定的药盒
            List<String> watchedPillBoxIds = new ArrayList<>();
            for (Binding binding : allBindingsCache) {
                if (binding.getWatcherUserId().equals(watcherId)) {
                    watchedPillBoxIds.add(binding.getWatchedPillBoxId());
                }
            }
            
            // 4. 返回对应的药盒列表
            List<PillBox> result = new ArrayList<>();
            for (PillBox pillBox : allPillBoxesCache) {
                if (watchedPillBoxIds.contains(pillBox.getPillBoxId())) {
                    result.add(pillBox);
                }
            }
            
            return result;
        } catch (Exception e) {
            Log.e(TAG, "获取用户药盒失败", e);
            return new ArrayList<>();
        }
    }
    
    /**
     * 根据药盒ID，获取该药盒当前激活的处方（已包含药品列表）
     */
    public Prescription getActivePrescriptionForPillBox(String pillBoxId) {
        try {
            // 1. 确保处方缓存已加载
            if (allPrescriptionsCache == null) {
                allPrescriptionsCache = assetDataSource.getPrescriptions();
            }
            
            // 2. 找到属于这个药盒的、并且是"激活"状态的处方
            Prescription activePrescription = null;
            for (Prescription prescription : allPrescriptionsCache) {
                if (prescription.getBoundPillBoxId().equals(pillBoxId) && prescription.isActive()) {
                    activePrescription = prescription;
                    break;
                }
            }
            
            if (activePrescription != null) {
                // 3. 加载药品清单（如果没加载过）
                if (activePrescription.getMedications().isEmpty()) {
                    activePrescription.setMedications(
                        assetDataSource.getMedicationsForPrescription(activePrescription.getDataFileName())
                    );
                }
                
                // 4. 检查SharedPreferences里有没有用户存档
                SharedPreferencesUtil prefs = getCustomPrefs();
                String savedString = prefs.getString("alarm_" + activePrescription.getPrescriptionId(), null);
                
                if (savedString != null) {
                    Log.d(TAG, "成功从本地读取到存档: " + savedString);
                    // 5. 解析存档并覆盖内存数据
                    // 格式: "key1:value1|key2:value2"
                    String[] pairs = savedString.split("\\|");
                    for (String pair : pairs) {
                        String[] parts = pair.split(":", 2);
                        if (parts.length == 2 && !parts[0].isEmpty()) {
                            activePrescription.getReminderTimes().put(parts[0], parts[1]);
                        }
                    }
                } else {
                    Log.d(TAG, "本地没有存档，使用CSV默认值");
                }
                
                return activePrescription;
            }
        } catch (Exception e) {
            Log.e(TAG, "获取激活处方失败", e);
        }
        return null;
    }
    
    /**
     * 更新提醒时间并保存到本地
     */
    public void updateReminderTimes(String pillBoxId, java.util.Map<String, String> newTimes) {
        try {
            // 1. 确保数据已加载
            if (allPrescriptionsCache == null) {
                allPrescriptionsCache = assetDataSource.getPrescriptions();
            }
            
            // 2. 根据pillBoxId找到对应的激活处方
            Prescription targetPrescription = null;
            for (Prescription prescription : allPrescriptionsCache) {
                if (prescription.getBoundPillBoxId().equals(pillBoxId) && prescription.isActive()) {
                    targetPrescription = prescription;
                    break;
                }
            }
            
            if (targetPrescription != null) {
                // A. 更新内存缓存（为了让当前界面立马生效）
                targetPrescription.setReminderTimes(newTimes);
                
                // B. 序列化Map -> String
                StringBuilder timeString = new StringBuilder();
                for (java.util.Map.Entry<String, String> entry : newTimes.entrySet()) {
                    if (timeString.length() > 0) {
                        timeString.append("|");
                    }
                    timeString.append(entry.getKey()).append(":").append(entry.getValue());
                }
                
                // C. 写入SharedPreferences（使用处方ID作为Key，保证唯一性）
                SharedPreferencesUtil prefs = getCustomPrefs();
                prefs.putString("alarm_" + targetPrescription.getPrescriptionId(), timeString.toString());
                
                Log.d(TAG, "数据已写入本地Prefs: Key=alarm_" + targetPrescription.getPrescriptionId() + 
                           ", Value=" + timeString.toString());
            } else {
                Log.e(TAG, "❌ 找不到对应的处方对象，无法保存！pillBoxId=" + pillBoxId);
            }
        } catch (Exception e) {
            Log.e(TAG, "更新提醒时间失败", e);
        }
    }
    
    /**
     * 添加新药盒
     */
    public boolean addNewPillBox(PillBox newPillBox) {
        try {
            if (allPillBoxesCache != null) {
                allPillBoxesCache.add(0, newPillBox);
                return true;
            }
        } catch (Exception e) {
            Log.e(TAG, "添加新药盒失败", e);
        }
        return false;
    }
    
    /**
     * 获取某个药盒的所有服药记录
     * 返回Map: Key=格子索引(Integer), Value=实际服药时间戳(Long)
     */
    public java.util.Map<Integer, Long> getTakenRecords(String pillBoxId) {
        java.util.Map<Integer, Long> records = new java.util.HashMap<>();
        try {
            SharedPreferencesUtil prefs = getCustomPrefs();
            String prefix = "record_" + pillBoxId + "_";
            
            // 遍历所有保存的数据，筛选出属于这个药盒的记录
            java.util.Map<String, ?> allEntries = prefs.getAll();
            for (java.util.Map.Entry<String, ?> entry : allEntries.entrySet()) {
                String key = entry.getKey();
                if (key.startsWith(prefix) && entry.getValue() instanceof Long) {
                    try {
                        int cellIndex = Integer.parseInt(key.substring(prefix.length()));
                        records.put(cellIndex, (Long) entry.getValue());
                    } catch (NumberFormatException e) {
                        Log.w(TAG, "解析格子索引失败: " + key, e);
                    }
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "获取服药记录失败", e);
        }
        return records;
    }
    
    /**
     * 标记某个格子为"已服用"
     */
    public void markCellAsTaken(String pillBoxId, int cellIndex) {
        try {
            SharedPreferencesUtil prefs = getCustomPrefs();
            String key = "record_" + pillBoxId + "_" + cellIndex;
            long takenTime = System.currentTimeMillis();
            
            prefs.putLong(key, takenTime);
            Log.d(TAG, "标记格子已服用: " + key + " = " + takenTime);
        } catch (Exception e) {
            Log.e(TAG, "标记服药记录失败", e);
        }
    }
}
