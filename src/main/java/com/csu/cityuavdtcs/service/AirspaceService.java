package com.csu.cityuavdtcs.service;

import com.csu.cityuavdtcs.entity.Airspace;

import java.util.List;

public interface AirspaceService {
    Airspace create(Airspace airspace);
    Airspace update(Airspace airspace);
    void updateStatus(Long id, Integer status);
    void delete(Long id);
    Airspace getById(Long id);
    List<Airspace> list(Airspace airspace);
    List<Airspace> getEnabled();

    Long countByQuery(String name, String type, Integer status);
    List<Airspace> pageByQuery(String name, String type, Integer status, int offset, int size);
}
