package com.csu.cityuavdtcs.mapper;

import com.csu.cityuavdtcs.entity.IndustryPolicy;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface IndustryPolicyMapper {
    int insert(IndustryPolicy policy);

    int updateById(IndustryPolicy policy);

    int deleteById(Long id);

    IndustryPolicy selectById(Long id);

    List<IndustryPolicy> selectList(IndustryPolicy policy);

    List<IndustryPolicy> selectPublished();

    List<IndustryPolicy> selectAll();  // 用于向量库初始化

    Long countPublished(@Param("policyType") String policyType, @Param("keyword") String keyword);

    List<IndustryPolicy> selectPublishedPage(@Param("policyType") String policyType,
                                             @Param("keyword") String keyword,
                                             @Param("offset") int offset,
                                             @Param("size") int size);

    int incrementViewCount(@Param("id") Long id);
}
