package com.csu.cityuavdtcs.dto;

import lombok.Data;
import java.util.List;
import java.util.Map;

@Data
public class AircraftApprovalStrategyConfig {
    private double passThreshold;
    private boolean requireImageUpload;
    private int maxFlightAltitude;
    private double minMaxPayload;
    private Map<String, Double> typeMaxLoadLimits; // aircraftType -> maxLoad
    private boolean checkBatteryLife;
    private int minBatteryLife; // 最小续航时间（分钟）
    private boolean requireInsurance; // 是否要求保险
    private int maxDeviceAge; // 最大设备年限（月）
    private boolean requireMaintenanceRecord; // 是否要求维护记录
}
