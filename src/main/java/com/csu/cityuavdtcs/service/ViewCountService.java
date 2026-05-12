package com.csu.cityuavdtcs.service;

import com.csu.cityuavdtcs.entity.ViewCount;

public interface ViewCountService {
    ViewCount getCurrentViewCount();
    void incrementViewCount();
    void resetDailyViews();
}
