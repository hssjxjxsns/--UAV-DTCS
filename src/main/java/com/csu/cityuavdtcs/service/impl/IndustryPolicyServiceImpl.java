package com.csu.cityuavdtcs.service.impl;

import com.csu.cityuavdtcs.entity.IndustryPolicy;
import com.csu.cityuavdtcs.mapper.IndustryPolicyMapper;
import com.csu.cityuavdtcs.service.IndustryPolicyService;
import com.csu.cityuavdtcs.common.PageResult;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class IndustryPolicyServiceImpl implements IndustryPolicyService {
    private final IndustryPolicyMapper policyMapper;

    public IndustryPolicyServiceImpl(IndustryPolicyMapper policyMapper) {
        this.policyMapper = policyMapper;
    }

    @Override
    public IndustryPolicy create(IndustryPolicy policy) {
        policyMapper.insert(policy);
        return policy;
    }

    @Override
    public IndustryPolicy update(IndustryPolicy policy) {
        policyMapper.updateById(policy);
        return policyMapper.selectById(policy.getId());
    }

    @Override
    public void delete(Long id) {
        policyMapper.deleteById(id);
    }

    @Override
    public IndustryPolicy getById(Long id) {
        return policyMapper.selectById(id);
    }

    @Override
    public List<IndustryPolicy> list(IndustryPolicy policy) {
        return policyMapper.selectList(policy);
    }

    @Override
    public List<IndustryPolicy> getPublished() {
        return policyMapper.selectPublished();
    }

    @Override
    public PageResult<IndustryPolicy> getPublishedPage(int page, int size, String policyType, String keyword) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 100);
        int offset = (safePage - 1) * safeSize;
        Long total = policyMapper.countPublished(policyType, keyword);
        List<IndustryPolicy> list = policyMapper.selectPublishedPage(policyType, keyword, offset, safeSize);
        return new PageResult<>(total == null ? 0L : total, list);
    }

    @Override
    public void incrementViewCount(Long id) {
        policyMapper.incrementViewCount(id);
    }
}
