package com.csu.cityuavdtcs.service;

import com.csu.cityuavdtcs.entity.StatisticsData;
import jakarta.servlet.http.HttpServletResponse;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public interface StatisticsService {
    StatisticsData save(StatisticsData data);
    StatisticsData getByDateAndUser(LocalDate date, Long userId);
    StatisticsData getByDateAndEnterprise(LocalDate date, Long enterpriseId);
    List<StatisticsData> getByUserId(Long userId);
    List<StatisticsData> getByEnterpriseId(Long enterpriseId);
    List<StatisticsData> getByDateRange(LocalDate startDate, LocalDate endDate);
    Map<String, Object> getDashboardData(Long userId, Integer userType);

    // 按任务类型统计
    List<Map<String, Object>> getTaskTypeStatistics(String period);

    // 监控页面统计数据
    Map<String, Object> getMonitorStatistics();

    // 今日统计（飞行时长、飞行次数）
    Map<String, Object> getTodayStatistics();

    // 空域使用情况统计
    List<Map<String, Object>> getAirspaceStatistics();

    // 飞行任务状态统计
    Map<String, Object> getTaskStatusStatistics(String period);

    // 综合统计概览（管理端数据统计页面）
    Map<String, Object> getOverviewStatistics();

    // 导出统计数据到Excel或CSV
    void exportStatistics(HttpServletResponse response, String format, String dataTypes, String startDate, String endDate) throws Exception;

    /**
     * 导出选中的数据（支持按ID筛选）
     */
    void exportSelectedStatistics(HttpServletResponse response, String format, String dataTypes, String selectedIds) throws Exception;

    /**
     * 获取导出数据预览
     */
    Map<String, Object> getExportPreview(String dataTypes, String startDate, String endDate) throws Exception;
}
