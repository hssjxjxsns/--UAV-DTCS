package com.csu.cityuavdtcs.entity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class SysUser {
    private Long id;
    private String username;
    private String password;
    private String realName;
    private String email;
    private String phone;
    private String idCard;
    private Integer idCardVerified;
    private String idCardFrontImg;
    private String idCardBackImg;
    private Integer userType; // 1-个人用户 2-企业用户 3-管理员
    private String province;
    private String companyName;
    // 企业认证相关字段
    private String creditCode; // 统一社会信用代码
    private String address; // 企业地址
    private String legalPerson; // 法定代表人
    private String businessLicense; // 营业执照
    private String employeeId; // 员工工号
    private Integer enterpriseVerified; // 企业认证状态: 0-未认证 1-已认证
    private String enterpriseVerifyRemark; // 企业认证备注
    private Integer status; // 0-禁用 1-启用
    private Integer firstLogin; // 首次登录: 1-首次登录 0-已登录过
    private String avatar;
    //private LocalDateTime noFlyUntil;
    private LocalDateTime noFlyUntil;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
