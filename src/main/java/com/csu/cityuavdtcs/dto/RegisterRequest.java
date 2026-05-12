package com.csu.cityuavdtcs.dto;

import lombok.Data;

@Data
public class RegisterRequest {
    private String username;
    private String password;
    private String realName;
    private String email;
    private String phone;
    private Integer userType; // 1-个人用户 2-企业用户 3-管理员
    private String companyName;
    private String creditCode; // 统一社会信用代码
    private String address; // 企业地址
    private String legalPerson; // 法定代表人
    private String employeeId; // 员工工号
    private String adminCode; // 管理员注册码
}
