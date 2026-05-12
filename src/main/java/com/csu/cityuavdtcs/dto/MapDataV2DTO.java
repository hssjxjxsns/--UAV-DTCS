package com.csu.cityuavdtcs.dto;

import com.csu.cityuavdtcs.entity.LandingPoint;
import com.csu.cityuavdtcs.entity.UavAircraft;
import lombok.Data;

import java.util.List;

@Data
public class MapDataV2DTO {
    private List<AirspacePolygonDTO> airspaces;
    private List<LandingPoint> landingPoints;
    private List<UavAircraft> aircrafts;
    private MapSummaryDTO summary;
}

