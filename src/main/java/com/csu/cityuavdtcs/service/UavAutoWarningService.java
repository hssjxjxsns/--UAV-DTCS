package com.csu.cityuavdtcs.service;

import com.csu.cityuavdtcs.entity.UavAutoWarning;
import java.util.List;
import java.util.Map;

public interface UavAutoWarningService {
    
    /**
     * 创建预警
     */
    UavAutoWarning create(UavAutoWarning warning);
    
    /**
     * 更新预警
     */
    UavAutoWarning update(UavAutoWarning warning);
    
    /**
     * 删除预警
     */
    void delete(Long id);
    
    /**
     * 根据ID查询
     */
    UavAutoWarning getById(Long id);
    
    /**
     * 获取活跃预警列表
     */
    List<UavAutoWarning> getActiveList();
    
    /**
     * 按状态查询
     */
    List<UavAutoWarning> getByStatus(String status);
    
    /**
     * 按预警类型查询
     */
    List<UavAutoWarning> getByWarningType(String warningType);
    
    /**
     * 处理预警
     */
    void handle(Long id, Long handlerId, String status, String remark);
    
    /**
     * 获取预警统计信息
     */
    Map<String, Object> getStatistics();

    /**
     * 分页查询预警列表
     */
    Map<String, Object> listPage(Integer page, Integer size, String warningType, String warningLevel, String status);

    /**
     * 自动检测并生成预警
     * 在每次获取实时位置时调用，检测：
     * 1. 飞行器是否在禁飞区
     * 2. 飞行器之间距离是否过近
     * 3. 其他自动检测逻辑
     * 
     * @param aircraftList 当前在线飞行器列表（包含位置信息）
     */
    void autoDetectWarnings(List<Map<String, Object>> aircraftList);
}
