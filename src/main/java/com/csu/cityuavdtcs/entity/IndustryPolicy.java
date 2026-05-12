package com.csu.cityuavdtcs.entity;

import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class IndustryPolicy {
    private Long id;
    private String title;
    private String policyType; // NATIONAL-国家级 PROVINCIAL-省级 CITY-市级 OTHER-其他
    private String policyNumber;
    private LocalDate publishDate;
    private LocalDate effectiveDate;
    private LocalDate expiryDate;
    private String issuingAuthority;
    private String summary;
    private String coverImage;
    private String content;
    private String attachments; // JSON格式
    private String keywords;
    private Integer viewCount;
    private Integer isPublished; // 0-草稿 1-已发布
    private Integer isTop; // 0-否 1-是
    private Long publishedBy;
    private LocalDateTime publishedTime;
    private Integer status;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
