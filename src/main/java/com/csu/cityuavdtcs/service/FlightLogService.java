package com.csu.cityuavdtcs.service;

import com.csu.cityuavdtcs.dto.FlightLogDetailDTO;
import com.csu.cityuavdtcs.entity.FlightLog;
import jakarta.servlet.http.HttpServletResponse;

import java.util.List;
import java.util.Map;

public interface FlightLogService {
    FlightLog create(FlightLog log);
    FlightLog getById(Long id);
    List<FlightLog> getByTaskId(Long taskId);
    List<FlightLog> getByAircraftId(Long aircraftId);
    List<FlightLog> getByPilotId(Long pilotId);
    List<FlightLog> list(FlightLog log);
    List<FlightLogDetailDTO> getDetailList(String startDate, String endDate, String keyword);
    Map<String, Object> getDetailPage(int page, int size, String startDate, String endDate, String keyword);
    void exportToExcel(HttpServletResponse response, String startDate, String endDate) throws Exception;
    void exportSelectedToExcel(HttpServletResponse response, String ids) throws Exception;
}
