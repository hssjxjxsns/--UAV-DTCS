package com.csu.cityuavdtcs.dto;

import lombok.Data;

@Data
public class UserInfo {
    private Long id;
    private String username;
    private String realName;
    private String email;
    private String phone;
    private Integer userType;
    private String companyName;
    private String avatar;
}
