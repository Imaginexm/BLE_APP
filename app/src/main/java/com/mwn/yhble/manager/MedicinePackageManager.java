package com.mwn.yhble.manager;

import android.content.Context;

import androidx.lifecycle.MutableLiveData;

import com.mwn.yhble.model.MedicinePackage;
import com.mwn.yhble.utils.FileUtils;
import com.mwn.yhble.utils.MedicinePackageJsonParser;
import com.mwn.yhble.utils.SharedPreferencesUtil;
import java.util.ArrayList;
import java.util.List;

public class MedicinePackageManager {

    private static final String FILE_NAME = "medicine_packages.json";

    private Context context; // 添加成员变量

    private final MutableLiveData<List<MedicinePackage>> packagesLiveData = new MutableLiveData<>();

    // 获取LiveData
    public MutableLiveData<List<MedicinePackage>> getPackagesLiveData() {
        return packagesLiveData;
    }

    private static final String KEY_MEDICINE_PACKAGES = "medicine_packages";
    private static MedicinePackageManager instance;
    private List<MedicinePackage> packages = new ArrayList<>();

    private MedicinePackageManager(Context context) {
        this.context = context.getApplicationContext();
        loadPackages();
        // 初始化时发布数据
        packagesLiveData.postValue(new ArrayList<>(packages));
    }

    public static synchronized MedicinePackageManager getInstance(Context context) {
        if (instance == null) {
            instance = new MedicinePackageManager(context.getApplicationContext());
        }
        return instance;
    }

    // 初始化药包列表
    private void initPackages() {
        packages.clear();
        for (int i = 1; i <= 30; i++) {
            packages.add(new MedicinePackage(i));
        }
    }

    // 从本地存储加载药包
    private void loadPackages() {
        try {
            // 从文件加载
            String json = FileUtils.readFromRootFile(context, FILE_NAME);
            if (json != null && !json.isEmpty()) {
                packages = MedicinePackageJsonParser.fromJson(json);
            } else {
                initPackages();
                savePackages();
            }
        } catch (Exception e) {
            initPackages();
            savePackages();
        }
    }

    public void savePackages() {
        String json = MedicinePackageJsonParser.toJson(packages);
        boolean success = FileUtils.writeToRootFile(context, FILE_NAME, json);
        if (success) {
        } else {
        }
    }

    // 获取所有药包
    public List<MedicinePackage> getAllPackages() {
        return new ArrayList<>(packages); // 返回副本防止直接修改
    }

    // 根据序号获取药包
    public MedicinePackage getPackageByIndex(int index) {
        if (index >= 1 && index <= packages.size()) {
            return packages.get(index - 1);
        }
        return null;
    }

    // 更新药包状态
    public void updatePackageStatus(Context context, int index, MedicinePackage.Status status) {
        MedicinePackage pkg = getPackageByIndex(index);
        if (pkg != null) {
            pkg.setStatus(status);
            savePackages();
            // 通知数据变更
            packagesLiveData.postValue(new ArrayList<>(packages));
        }
    }
}