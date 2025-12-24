package com.mwn.yhble;

import android.os.Bundle;
import android.util.Log;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.mwn.yhble.data.datasource.LocalAssetDataSource;
import com.mwn.yhble.data.model.Binding;
import com.mwn.yhble.data.model.Medication;
import com.mwn.yhble.data.model.PillBox;
import com.mwn.yhble.data.model.Prescription;
import com.mwn.yhble.data.model.User;
import com.mwn.yhble.data.repository.DataRepository;
import com.mwn.yhble.data.repository.LocalDataRepository;

import java.util.List;

/**
 * 数据层测试Activity
 * 用于验证CSV数据读取和Repository功能
 */
public class DataTestActivity extends AppCompatActivity {
    private static final String TAG = "DataTestActivity";
    
    private TextView tvTestResults;
    private StringBuilder testResults = new StringBuilder();
    
    private LocalAssetDataSource dataSource;
    private DataRepository repository;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_data_test);
        
        tvTestResults = findViewById(R.id.tv_test_results);
        
        // 初始化数据源和仓库
        dataSource = LocalAssetDataSource.getInstance(this);
        repository = LocalDataRepository.getInstance(this);
        
        // 开始测试
        runAllTests();
    }
    
    private void runAllTests() {
        appendResult("=== 数据层测试开始 ===\n");
        
        // 测试1: 直接数据源测试
        testDataSource();
        
        // 测试2: Repository层测试
        testRepository();
        
        // 测试3: 登录验证测试
        testLogin();
        
        // 测试4: 关联数据测试
        testRelatedData();
        
        appendResult("\n=== 测试完成 ===");
        
        // 显示结果
        tvTestResults.setText(testResults.toString());
        Toast.makeText(this, "测试完成，请查看日志", Toast.LENGTH_SHORT).show();
    }
    
    private void testDataSource() {
        appendResult("\n--- 1. 数据源测试 ---");
        
        try {
            // 测试用户数据
            List<User> users = dataSource.getUsers();
            appendResult("✅ 用户数据: " + users.size() + " 个用户");
            for (User user : users) {
                appendResult("   - " + user.getNickname() + " (" + user.getPhoneNumber() + ")");
            }
            
            // 测试药盒数据
            List<PillBox> pillBoxes = dataSource.getPillBoxes();
            appendResult("✅ 药盒数据: " + pillBoxes.size() + " 个药盒");
            for (PillBox pillBox : pillBoxes) {
                appendResult("   - " + pillBox.getNickname() + " (电量: " + pillBox.getBatteryLevel() + "%, 格子: " + pillBox.getCells().size() + ")");
            }
            
            // 测试处方数据
            List<Prescription> prescriptions = dataSource.getPrescriptions();
            appendResult("✅ 处方数据: " + prescriptions.size() + " 个处方");
            for (Prescription prescription : prescriptions) {
                appendResult("   - " + prescription.getName() + " (药物: " + prescription.getMedications().size() + " 种)");
            }
            
            // 测试绑定数据
            List<Binding> bindings = dataSource.getBindings();
            appendResult("✅ 绑定数据: " + bindings.size() + " 个绑定关系");
            
        } catch (Exception e) {
            appendResult("❌ 数据源测试失败: " + e.getMessage());
            Log.e(TAG, "数据源测试失败", e);
        }
    }
    
    private void testRepository() {
        appendResult("\n--- 2. Repository层测试 ---");
        
        try {
            // 测试Repository数据加载
            repository.getAllPillBoxes().observe(this, pillBoxes -> {
                if (pillBoxes != null) {
                    appendResult("✅ Repository药盒数据: " + pillBoxes.size() + " 个");
                    updateTestResults();
                }
            });
            
            // 测试单个用户查询
            User testUser = repository.getUserById("user_001");
            if (testUser != null) {
                appendResult("✅ 单用户查询: " + testUser.getNickname());
            } else {
                appendResult("❌ 未找到测试用户 user_001");
            }
            
        } catch (Exception e) {
            appendResult("❌ Repository测试失败: " + e.getMessage());
            Log.e(TAG, "Repository测试失败", e);
        }
    }
    
    private void testLogin() {
        appendResult("\n--- 3. 登录验证测试 ---");
        
        try {
            // 测试正确登录
            User loginUser1 = repository.validateLogin("18800001234", "123457");
            if (loginUser1 != null) {
                appendResult("✅ 正确登录测试通过: " + loginUser1.getNickname());
            } else {
                appendResult("❌ 正确登录测试失败");
            }
            
            // 测试错误登录
            User loginUser2 = repository.validateLogin("18800001234", "wrong_password");
            if (loginUser2 == null) {
                appendResult("✅ 错误登录测试通过: 正确拒绝");
            } else {
                appendResult("❌ 错误登录测试失败: 应该拒绝但通过了");
            }
            
        } catch (Exception e) {
            appendResult("❌ 登录测试失败: " + e.getMessage());
            Log.e(TAG, "登录测试失败", e);
        }
    }
    
    private void testRelatedData() {
        appendResult("\n--- 4. 关联数据测试 ---");
        
        try {
            // 测试药盒关联的处方
            List<Prescription> prescriptions = dataSource.getPrescriptionsByPillBoxId("pb_001");
            appendResult("✅ pb_001的处方数量: " + prescriptions.size());
            
            // 测试处方的药物数据
            if (!prescriptions.isEmpty()) {
                Prescription firstPrescription = prescriptions.get(0);
                List<Medication> medications = firstPrescription.getMedications();
                appendResult("✅ 第一个处方的药物数量: " + medications.size());
                
                if (!medications.isEmpty()) {
                    Medication firstMed = medications.get(0);
                    appendResult("   - 示例药物: " + firstMed.getMedName() + 
                        " (每次" + firstMed.getDosePerTime() + "粒, 每日" + firstMed.getTimesPerDay() + "次)");
                }
            }
            
            // 测试药盒的药格数据
            PillBox testPillBox = dataSource.getPillBoxById("pb_001");
            if (testPillBox != null && !testPillBox.getCells().isEmpty()) {
                appendResult("✅ pb_001的药格数量: " + testPillBox.getCells().size());
                appendResult("   - 第一个格子: " + testPillBox.getCells().get(0).getDisplayTime() + 
                    " (" + testPillBox.getCells().get(0).getState() + ")");
            }
            
        } catch (Exception e) {
            appendResult("❌ 关联数据测试失败: " + e.getMessage());
            Log.e(TAG, "关联数据测试失败", e);
        }
    }
    
    private void appendResult(String result) {
        testResults.append(result).append("\n");
        Log.d(TAG, result);
    }
    
    private void updateTestResults() {
        runOnUiThread(() -> tvTestResults.setText(testResults.toString()));
    }
}
