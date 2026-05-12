package com.csu.cityuavdtcs.dto;

import com.csu.cityuavdtcs.entity.Airspace;
import com.csu.cityuavdtcs.entity.LandingPoint;
import com.csu.cityuavdtcs.entity.UavAircraft;
import lombok.Data;

import java.util.List;

@Data
public class MapDataDTO {
    private List<Airspace> airspaces;
    private List<LandingPoint> landingPoints;
    private List<UavAircraft> aircrafts;
}


