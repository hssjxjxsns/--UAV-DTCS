package com.csu.cityuavdtcs.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class SysOperationLog {
    private Long id;
    
    private Long userId;
    private String username;
    private String action; // CREATE, UPDATE, DELETE, SUBMIT, APPROVE, REJECT
    private String module; // TASK, AIRCRAFT, AIRSPACE, USER
    private String description;
    private Long targetId;
    private String targetType; // TASK, AIRCRAFT, AIRSPACE_APP
    
    private LocalDateTime createTime;
}
