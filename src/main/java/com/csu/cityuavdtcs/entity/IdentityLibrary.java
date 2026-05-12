package com.csu.cityuavdtcs.entity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class IdentityLibrary {
    private Long id;
    private Long userId;
    private String realName;
    private String idCard;
    private String phone;
    private String idCardFront;
    private String idCardBack;
    private String verifyStatus; // PENDING-待认证 VERIFIED-已认证 REJECTED-已拒绝
    private LocalDateTime verifyTime;
    private String verifyRemark;
    private Integer isDefault; // 0-否 1-是
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
