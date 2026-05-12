package com.csu.cityuavdtcs.mapper;

import com.csu.cityuavdtcs.entity.LandingPoint;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface LandingPointMapper {
    int insert(LandingPoint point);
    int updateById(LandingPoint point);
    int deleteById(Long id);
    LandingPoint selectById(Long id);
    List<LandingPoint> selectByOperatorId(Long operatorId);
    List<LandingPoint> selectList(LandingPoint point);
    List<LandingPoint> selectByKeyword(LandingPoint point);
    List<LandingPoint> selectEnabled();
    List<LandingPoint> selectPending();
}
