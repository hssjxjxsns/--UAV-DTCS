package com.csu.cityuavdtcs.service.impl;

import com.csu.cityuavdtcs.entity.IndustryNews;
import com.csu.cityuavdtcs.mapper.IndustryNewsMapper;
import com.csu.cityuavdtcs.service.IndustryNewsService;
import com.csu.cityuavdtcs.common.PageResult;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class IndustryNewsServiceImpl implements IndustryNewsService {
    private final IndustryNewsMapper newsMapper;

    public IndustryNewsServiceImpl(IndustryNewsMapper newsMapper) {
        this.newsMapper = newsMapper;
    }

    @Override
    public IndustryNews create(IndustryNews news) {
        newsMapper.insert(news);
        return news;
    }

    @Override
    public IndustryNews update(IndustryNews news) {
        newsMapper.updateById(news);
        return newsMapper.selectById(news.getId());
    }

    @Override
    public void delete(Long id) {
        newsMapper.deleteById(id);
    }

    @Override
    public IndustryNews getById(Long id) {
        return newsMapper.selectById(id);
    }

    @Override
    public List<IndustryNews> list(IndustryNews news) {
        return newsMapper.selectList(news);
    }

    @Override
    public List<IndustryNews> getPublished() {
        return newsMapper.selectPublished();
    }

    @Override
    public List<IndustryNews> getPublishedByCategory(String category) {
        return newsMapper.selectPublishedByCategory(category);
    }

    @Override
    public PageResult<IndustryNews> getPublishedPage(int page, int size, String category, String keyword) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 100);
        int offset = (safePage - 1) * safeSize;
        Long total = newsMapper.countPublished(category, keyword);
        List<IndustryNews> list = newsMapper.selectPublishedPage(category, keyword, offset, safeSize);
        return new PageResult<>(total == null ? 0L : total, list);
    }

    @Override
    public void incrementViewCount(Long id) {
        newsMapper.incrementViewCount(id);
    }
}
