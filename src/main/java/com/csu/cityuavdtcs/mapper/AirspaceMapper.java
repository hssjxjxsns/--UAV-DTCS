package com.csu.cityuavdtcs.mapper;

import com.csu.cityuavdtcs.entity.Airspace;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface AirspaceMapper {
    int insert(Airspace airspace);
    int updateById(Airspace airspace);
    int updateStatusById(@Param("id") Long id, @Param("status") Integer status);
    int deleteById(Long id);
    Airspace selectById(Long id);
    Airspace selectByType(String type);
    List<Airspace> selectListByType(String type);  // 按类型查询列表
    List<Airspace> selectList(Airspace airspace);
    List<Airspace> selectAll();
    List<Airspace> selectEnabled();

    Long countByQuery(@Param("name") String name, @Param("type") String type, @Param("status") Integer status);

    List<Airspace> selectPageByQuery(@Param("name") String name,
                                     @Param("type") String type,
                                     @Param("status") Integer status,
                                     @Param("offset") int offset,
                                     @Param("size") int size);
}
