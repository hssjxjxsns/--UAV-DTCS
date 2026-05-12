package com.csu.cityuavdtcs.service;

import com.csu.cityuavdtcs.entity.IndustryPolicy;
import com.csu.cityuavdtcs.common.PageResult;

import java.util.List;

public interface IndustryPolicyService {
    IndustryPolicy create(IndustryPolicy policy);

    IndustryPolicy update(IndustryPolicy policy);

    void delete(Long id);

    IndustryPolicy getById(Long id);

    List<IndustryPolicy> list(IndustryPolicy policy);

    List<IndustryPolicy> getPublished();

    PageResult<IndustryPolicy> getPublishedPage(int page, int size, String policyType, String keyword);

    void incrementViewCount(Long id);
}
