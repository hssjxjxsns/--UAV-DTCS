package com.csu.cityuavdtcs.mapper;

import com.csu.cityuavdtcs.entity.StatisticsData;
import org.apache.ibatis.annotations.Mapper;

import java.time.LocalDate;
import java.util.List;

@Mapper
public interface StatisticsDataMapper {
    int insert(StatisticsData data);
    int updateById(StatisticsData data);
    StatisticsData selectById(Long id);
    StatisticsData selectByDateAndUser(LocalDate date, Long userId);
    StatisticsData selectByDateAndEnterprise(LocalDate date, Long enterpriseId);
    List<StatisticsData> selectByUserId(Long userId);
    List<StatisticsData> selectByEnterpriseId(Long enterpriseId);
    List<StatisticsData> selectByDateRange(LocalDate startDate, LocalDate endDate);
}
