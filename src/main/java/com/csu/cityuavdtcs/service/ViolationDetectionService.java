package com.csu.cityuavdtcs.service;

import com.csu.cityuavdtcs.entity.UavViolationRecord;
import java.util.List;

public interface ViolationDetectionService {
    
    // 检测并记录违规行为
    void detectViolations();
    
    // 检测高度超限
    void checkAltitudeExceed();
    
    // 检测未审批飞行
    void checkUnapprovedFlight();
    
    // 获取违规记录列表
    List<UavViolationRecord> getViolationList(String province, String status);
    
    // 处理违规记录
    void handleViolation(Long id, Long handlerId, String status, String remark);
}
