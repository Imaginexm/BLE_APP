package com.mwn.yhble.data.repository;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.mwn.yhble.data.model.User;
import com.mwn.yhble.data.model.PillBox;
import com.mwn.yhble.data.model.Prescription;
import com.mwn.yhble.data.model.Binding;

import java.util.List;

/**
 * 数据访问接口
 * 定义了统一的数据访问方法，支持本地存储和网络数据源
 */
public interface DataRepository {

    // ===== 用户相关 =====
    LiveData<User> getCurrentUser();
    void setCurrentUser(User user);
    void saveUser(User user);
    User getUserById(String userId);
    
    // ===== 药盒相关 =====
    LiveData<List<PillBox>> getAllPillBoxes();
    LiveData<PillBox> getPillBoxById(String pillBoxId);
    void savePillBox(PillBox pillBox);
    void deletePillBox(String pillBoxId);
    void updatePillBoxConnectionStatus(String pillBoxId, boolean isConnected);
    void updatePillBoxBatteryLevel(String pillBoxId, int batteryLevel);
    
    // ===== 处方相关 =====
    LiveData<List<Prescription>> getPrescriptionsByPillBoxId(String pillBoxId);
    LiveData<Prescription> getActivePrescriptionByPillBoxId(String pillBoxId);
    void savePrescription(Prescription prescription);
    void deletePrescription(String prescriptionId);
    void activatePrescription(String prescriptionId);
    void deactivatePrescription(String prescriptionId);
    
    // ===== 绑定关系相关 =====
    LiveData<List<Binding>> getBindingsByWatcherId(String watcherUserId);
    LiveData<List<Binding>> getBindingsByPillBoxId(String pillBoxId);
    void saveBinding(Binding binding);
    void deleteBinding(String bindingId);
    
    // ===== 认证相关 =====
    User validateLogin(String phoneNumber, String password);
    
    // ===== 数据同步 =====
    void syncData();
    void loadData();
    void saveData();
    void clearCache();
}
