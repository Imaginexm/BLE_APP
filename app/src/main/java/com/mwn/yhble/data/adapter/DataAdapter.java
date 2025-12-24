package com.mwn.yhble.data.adapter;

import com.mwn.yhble.data.model.CellState;
import com.mwn.yhble.data.model.PillBox;
import com.mwn.yhble.data.model.PillCell;
import com.mwn.yhble.model.MedicinePackage;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * 数据转换适配器
 * 用于在旧的MedicinePackage数据结构和新的PillBox/PillCell结构之间进行转换
 */
public class DataAdapter {
    private static final String TAG = "DataAdapter";
    private static final SimpleDateFormat TIME_FORMAT = new SimpleDateFormat("HH:mm", Locale.getDefault());
    
    /**
     * 将旧的MedicinePackage列表转换为新的PillBox
     * @param packages 药包列表
     * @param ownerUserId 拥有者用户ID
     * @param pillBoxNickname 药盒昵称
     * @return 转换后的PillBox
     */
    public static PillBox convertMedicinePackagesToPillBox(List<MedicinePackage> packages, 
                                                          String ownerUserId, 
                                                          String pillBoxNickname) {
        String pillBoxId = UUID.randomUUID().toString();
        PillBox pillBox = new PillBox(pillBoxId, ownerUserId, pillBoxNickname);
        
        // 默认设置
        pillBox.setBatteryLevel(85); // 假设电量85%
        pillBox.setConnected(false); // 默认未连接
        pillBox.setDaysRemaining(7); // 默认剩余7天
        
        List<PillCell> cells = new ArrayList<>();
        
        for (MedicinePackage pkg : packages) {
            PillCell cell = convertMedicinePackageToCell(pkg);
            cells.add(cell);
        }
        
        // 填充到28个格子（7天 * 4次/天）
        while (cells.size() < 28) {
            int index = cells.size();
            PillCell emptyCell = new PillCell(index, "", 0, CellState.EMPTY);
            cells.add(emptyCell);
        }
        
        pillBox.setCells(cells);
        return pillBox;
    }
    
    /**
     * 将单个MedicinePackage转换为PillCell
     * @param pkg 药包
     * @return 转换后的PillCell
     */
    public static PillCell convertMedicinePackageToCell(MedicinePackage pkg) {
        int index = pkg.getIndex() - 1; // 转换为0基索引
        String displayTime = TIME_FORMAT.format(pkg.getTakeTime());
        long planTimestamp = pkg.getTakeTime().getTime();
        
        // 转换状态
        CellState state = convertStatusToCellState(pkg.getStatus(), pkg.getTakeTime());
        
        return new PillCell(index, displayTime, planTimestamp, state);
    }
    
    /**
     * 将MedicinePackage.Status转换为CellState
     * @param status 旧状态
     * @param takeTime 服药时间
     * @return 新状态
     */
    public static CellState convertStatusToCellState(MedicinePackage.Status status, Date takeTime) {
        long currentTime = System.currentTimeMillis();
        long takeTimestamp = takeTime.getTime();
        long timeDiff = currentTime - takeTimestamp;
        
        switch (status) {
            case TAKEN:
                return CellState.TAKEN;
            case MISSED:
                return CellState.MISSED;
            case NOT_TAKEN:
                if (timeDiff > 30 * 60 * 1000) { // 超过30分钟
                    return CellState.MISSED;
                } else if (timeDiff >= 0) { // 当前时间或已过时间
                    return CellState.ACTIVE;
                } else if (timeDiff > -60 * 60 * 1000) { // 1小时内即将到时间
                    return CellState.UPCOMING;
                } else {
                    return CellState.IDLE;
                }
            default:
                return CellState.IDLE;
        }
    }
    
    /**
     * 将PillBox转换回MedicinePackage列表（用于向后兼容）
     * @param pillBox 药盒
     * @return 转换后的药包列表
     */
    public static List<MedicinePackage> convertPillBoxToMedicinePackages(PillBox pillBox) {
        List<MedicinePackage> packages = new ArrayList<>();
        
        if (pillBox.getCells() != null) {
            for (PillCell cell : pillBox.getCells()) {
                if (cell.getState() != CellState.EMPTY) {
                    MedicinePackage pkg = convertCellToMedicinePackage(cell);
                    if (pkg != null) {
                        packages.add(pkg);
                    }
                }
            }
        }
        
        return packages;
    }
    
    /**
     * 将PillCell转换回MedicinePackage
     * @param cell 药格
     * @return 转换后的药包
     */
    public static MedicinePackage convertCellToMedicinePackage(PillCell cell) {
        if (cell.getState() == CellState.EMPTY) {
            return null;
        }
        
        int index = cell.getIndex() + 1; // 转换为1基索引
        MedicinePackage pkg = new MedicinePackage(index);
        
        // 设置时间
        Date takeTime = new Date(cell.getPlanTimestamp());
        
        // 使用反射或重新设置取药时间（需要修改MedicinePackage类添加setter）
        // 这里我们创建一个新的实例
        MedicinePackage newPkg = createMedicinePackageWithTime(index, takeTime);
        
        // 转换状态
        MedicinePackage.Status status = convertCellStateToStatus(cell.getState());
        newPkg.setStatus(status);
        
        return newPkg;
    }
    
    /**
     * 创建指定时间的MedicinePackage实例
     * @param index 索引
     * @param takeTime 服药时间
     * @return 药包实例
     */
    private static MedicinePackage createMedicinePackageWithTime(int index, Date takeTime) {
        // 由于MedicinePackage的构造函数会自动计算时间，我们需要一个工厂方法
        // 或者修改MedicinePackage类添加setter方法
        MedicinePackage pkg = new MedicinePackage(index);
        // 注意：这里需要MedicinePackage类提供setTakeTime方法
        return pkg;
    }
    
    /**
     * 将CellState转换为MedicinePackage.Status
     * @param state 格子状态
     * @return 药包状态
     */
    public static MedicinePackage.Status convertCellStateToStatus(CellState state) {
        switch (state) {
            case TAKEN:
                return MedicinePackage.Status.TAKEN;
            case MISSED:
                return MedicinePackage.Status.MISSED;
            case ACTIVE:
            case UPCOMING:
            case IDLE:
            default:
                return MedicinePackage.Status.NOT_TAKEN;
        }
    }
    
    /**
     * 生成默认的药盒数据（用于演示）
     * @param ownerUserId 拥有者ID
     * @return 默认药盒
     */
    public static PillBox createDefaultPillBox(String ownerUserId) {
        String pillBoxId = "PB_" + System.currentTimeMillis();
        PillBox pillBox = new PillBox(pillBoxId, ownerUserId, "我的药盒");
        
        pillBox.setBatteryLevel(100);
        pillBox.setConnected(true);
        pillBox.setDaysRemaining(7);
        
        List<PillCell> cells = new ArrayList<>();
        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.HOUR_OF_DAY, 8); // 从早8点开始
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        
        // 生成28个格子（7天 * 4次/天）
        for (int day = 0; day < 7; day++) {
            for (int timeSlot = 0; timeSlot < 4; timeSlot++) {
                int index = day * 4 + timeSlot;
                
                // 设置时间
                Calendar cellTime = (Calendar) calendar.clone();
                cellTime.add(Calendar.DAY_OF_YEAR, day);
                
                switch (timeSlot) {
                    case 0: cellTime.set(Calendar.HOUR_OF_DAY, 8); break;  // 8:00
                    case 1: cellTime.set(Calendar.HOUR_OF_DAY, 12); break; // 12:00
                    case 2: cellTime.set(Calendar.HOUR_OF_DAY, 18); break; // 18:00
                    case 3: cellTime.set(Calendar.HOUR_OF_DAY, 22); break; // 22:00
                }
                
                String displayTime = TIME_FORMAT.format(cellTime.getTime());
                long planTimestamp = cellTime.getTimeInMillis();
                
                // 根据时间判断状态
                long currentTime = System.currentTimeMillis();
                CellState state;
                
                if (planTimestamp < currentTime - 30 * 60 * 1000) { // 超过30分钟
                    // 随机设置为已服用或漏服
                    state = Math.random() > 0.8 ? CellState.MISSED : CellState.TAKEN;
                } else if (planTimestamp <= currentTime) {
                    state = CellState.ACTIVE;
                } else if (planTimestamp < currentTime + 60 * 60 * 1000) {
                    state = CellState.UPCOMING;
                } else {
                    state = CellState.IDLE;
                }
                
                PillCell cell = new PillCell(index, displayTime, planTimestamp, state);
                cells.add(cell);
            }
        }
        
        pillBox.setCells(cells);
        return pillBox;
    }
    
    /**
     * 检查是否需要数据迁移
     * @return true如果需要迁移旧数据
     */
    public static boolean needsDataMigration() {
        // 可以通过检查文件存在情况来判断
        return true; // 简化实现
    }
}
