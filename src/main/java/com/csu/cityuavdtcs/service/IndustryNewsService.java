package com.csu.cityuavdtcs.service;

import com.csu.cityuavdtcs.entity.IndustryNews;
import com.csu.cityuavdtcs.common.PageResult;

import java.util.List;

public interface IndustryNewsService {
    IndustryNews create(IndustryNews news);

    IndustryNews update(IndustryNews news);

    void delete(Long id);

    IndustryNews getById(Long id);

    List<IndustryNews> list(IndustryNews news);

    List<IndustryNews> getPublished();

    List<IndustryNews> getPublishedByCategory(String category);

    PageResult<IndustryNews> getPublishedPage(int page, int size, String category, String keyword);

    void incrementViewCount(Long id);
}
