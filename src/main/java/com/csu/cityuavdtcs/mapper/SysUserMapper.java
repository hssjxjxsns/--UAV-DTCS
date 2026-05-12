package com.csu.cityuavdtcs.mapper;

import com.csu.cityuavdtcs.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface SysUserMapper {
    int insert(SysUser user);
    int updateById(SysUser user);
    int deleteById(Long id);
    SysUser selectById(Long id);
    SysUser selectByUsername(String username);
    List<SysUser> selectList(SysUser user);
    List<SysUser> selectByUserType(Integer userType);

    Long countByQuery(@Param("userType") Integer userType, @Param("keyword") String keyword);

    List<SysUser> selectPageByQuery(@Param("userType") Integer userType,
                                    @Param("keyword") String keyword,
                                    @Param("offset") int offset,
                                    @Param("size") int size);

    List<Long> selectAllUserIds();

    List<SysUser> searchByKeywordWithAircraft(@Param("keyword") String keyword);
}
