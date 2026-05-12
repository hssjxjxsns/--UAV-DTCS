package com.csu.cityuavdtcs.mapper;

import com.csu.cityuavdtcs.entity.IndustryNews;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface IndustryNewsMapper {
    int insert(IndustryNews news);

    int updateById(IndustryNews news);

    int deleteById(Long id);

    IndustryNews selectById(Long id);

    List<IndustryNews> selectList(IndustryNews news);

    List<IndustryNews> selectPublished();

    List<IndustryNews> selectPublishedByCategory(@Param("category") String category);

    Long countPublished(@Param("category") String category, @Param("keyword") String keyword);

    List<IndustryNews> selectPublishedPage(@Param("category") String category,
                                          @Param("keyword") String keyword,
                                          @Param("offset") int offset,
                                          @Param("size") int size);

    int incrementViewCount(@Param("id") Long id);
}
