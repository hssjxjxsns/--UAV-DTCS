package com.csu.cityuavdtcs.entity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class IndustryNews {
    private Long id;
    private String title;
    private String category; // INDUSTRY-行业动态 TECHNOLOGY-技术动态 MARKET-市场趋势 EVENT-行业活动
    private String summary;
    private String content;
    private String coverImage;
    private String attachments; // JSON格式
    private String source;
    private String author;
    private Integer viewCount;
    private Integer isPublished; // 0-草稿 1-已发布
    private Integer isTop; // 0-否 1-是
    private Long publishedBy;
    private LocalDateTime publishedTime;
    private Integer status;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
