package com.csu.cityuavdtcs.mapper;

import com.csu.cityuavdtcs.entity.AdminAutoJudgeConfig;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface AdminAutoJudgeConfigMapper {
    AdminAutoJudgeConfig selectByConfigType(@Param("configType") String configType);
    List<AdminAutoJudgeConfig> selectAll();
    int insert(AdminAutoJudgeConfig config);
    int updateByConfigType(AdminAutoJudgeConfig config);
}
