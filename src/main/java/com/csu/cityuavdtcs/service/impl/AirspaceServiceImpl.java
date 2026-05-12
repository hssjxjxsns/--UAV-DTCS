package com.csu.cityuavdtcs.service.impl;

import com.csu.cityuavdtcs.entity.Airspace;
import com.csu.cityuavdtcs.mapper.AirspaceMapper;
import com.csu.cityuavdtcs.service.AirspaceService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AirspaceServiceImpl implements AirspaceService {
    private final AirspaceMapper airspaceMapper;

    public AirspaceServiceImpl(AirspaceMapper airspaceMapper) {
        this.airspaceMapper = airspaceMapper;
    }

    @Override
    public Airspace create(Airspace airspace) {
        airspaceMapper.insert(airspace);
        return airspace;
    }

    @Override
    public Airspace update(Airspace airspace) {
        // 确保几何数据正确处理
        if (airspace.getShapeType() != null) {
            if ("POLYGON".equals(airspace.getShapeType())) {
                // 多边形情况下，清除圆形数据
                airspace.setCircleCenter(null);
                airspace.setCircleRadius(null);
            } else if ("CIRCLE".equals(airspace.getShapeType())) {
                // 圆形情况下，清除多边形数据
                airspace.setBoundaryPolygon(null);
            }
        }
        
        airspaceMapper.updateById(airspace);
        return airspaceMapper.selectById(airspace.getId());
    }

    @Override
    public void updateStatus(Long id, Integer status) {
        airspaceMapper.updateStatusById(id, status);
    }

    @Override
    public void delete(Long id) {
        airspaceMapper.deleteById(id);
    }

    @Override
    public Airspace getById(Long id) {
        return airspaceMapper.selectById(id);
    }

    @Override
    public List<Airspace> list(Airspace airspace) {
        return airspaceMapper.selectList(airspace);
    }

    @Override
    public List<Airspace> getEnabled() {
        return airspaceMapper.selectEnabled();
    }

    @Override
    public Long countByQuery(String name, String type, Integer status) {
        return airspaceMapper.countByQuery(name, type, status);
    }

    @Override
    public List<Airspace> pageByQuery(String name, String type, Integer status, int offset, int size) {
        return airspaceMapper.selectPageByQuery(name, type, status, offset, size);
    }
}
