package com.csu.cityuavdtcs.service.impl;

import com.csu.cityuavdtcs.entity.ViewCount;
import com.csu.cityuavdtcs.mapper.ViewCountMapper;
import com.csu.cityuavdtcs.service.ViewCountService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public class ViewCountServiceImpl implements ViewCountService {

    private final ViewCountMapper viewCountMapper;

    public ViewCountServiceImpl(ViewCountMapper viewCountMapper) {
        this.viewCountMapper = viewCountMapper;
    }

    @Override
    public ViewCount getCurrentViewCount() {
        return viewCountMapper.getCurrentViewCount();
    }

    @Override
    public void incrementViewCount() {
        viewCountMapper.incrementViewCount();
    }

    @Override
    @Scheduled(cron = "0 0 0 * * ?") // 每天凌晨执行
    public void resetDailyViews() {
        viewCountMapper.resetDailyViews();
    }
}
