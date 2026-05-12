package com.csu.cityuavdtcs.entity;

import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class ViewCount {
    private Long id;
    private Long totalViews;
    private Integer dailyViews;
    private LocalDate viewDate;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
