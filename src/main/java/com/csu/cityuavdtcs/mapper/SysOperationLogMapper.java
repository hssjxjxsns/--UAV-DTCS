package com.csu.cityuavdtcs.mapper;

import com.csu.cityuavdtcs.entity.SysOperationLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface SysOperationLogMapper {
    int insert(SysOperationLog log);
    
    List<SysOperationLog> selectList(SysOperationLog log);
    
    List<SysOperationLog> selectRecentLogs(@Param("userId") Long userId, @Param("limit") int limit);
    
    /**
     * 分页查询操作日志
     */
    List<SysOperationLog> selectPage(
        @Param("userId") Long userId,
        @Param("action") String action,
        @Param("module") String module,
        @Param("keyword") String keyword,
        @Param("offset") int offset,
        @Param("limit") int limit
    );
    
    /**
     * 统计日志数量
     */
    int countLogs(
        @Param("userId") Long userId,
        @Param("action") String action,
        @Param("module") String module,
        @Param("keyword") String keyword
    );
}
