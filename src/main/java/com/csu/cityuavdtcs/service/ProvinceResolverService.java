package com.csu.cityuavdtcs.service;

import java.math.BigDecimal;

public interface ProvinceResolverService {
    String resolveProvince(Double lng, Double lat);
    String resolveProvince(BigDecimal lng, BigDecimal lat);
    String normalizeProvince(String province);
}
