package com.csu.cityuavdtcs.controller;

import com.csu.cityuavdtcs.common.Result;
import com.csu.cityuavdtcs.common.PageResult;
import com.csu.cityuavdtcs.entity.IndustryNews;
import com.csu.cityuavdtcs.entity.IndustryPolicy;
import com.csu.cityuavdtcs.service.IndustryNewsService;
import com.csu.cityuavdtcs.service.IndustryPolicyService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 公共新闻和政策法规控制器 - 无需认证
 */
@RestController
@RequestMapping("/api/public")
public class PublicNewsPolicyController {

    private final IndustryNewsService newsService;
    private final IndustryPolicyService policyService;

    public PublicNewsPolicyController(IndustryNewsService newsService,
                                    IndustryPolicyService policyService) {
        this.newsService = newsService;
        this.policyService = policyService;
    }

    /**
     * 获取已发布新闻列表（公开接口）
     */
    @GetMapping("/news")
    public Result<List<IndustryNews>> getPublishedNews(@RequestParam(required = false) String category) {
        try {
            if (category != null && !category.isEmpty()) {
                return Result.success(newsService.getPublishedByCategory(category));
            }
            return Result.success(newsService.getPublished());
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/news/page")
    public Result<PageResult<IndustryNews>> getPublishedNewsPage(@RequestParam(defaultValue = "1") int page,
                                                                 @RequestParam(defaultValue = "10") int size,
                                                                 @RequestParam(required = false) String category,
                                                                 @RequestParam(required = false) String keyword) {
        try {
            return Result.success(newsService.getPublishedPage(page, size, category, keyword));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取已发布政策列表（公开接口）
     */
    @GetMapping("/policy")
    public Result<List<IndustryPolicy>> getPublishedPolicies() {
        try {
            return Result.success(policyService.getPublished());
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/policy/page")
    public Result<PageResult<IndustryPolicy>> getPublishedPoliciesPage(@RequestParam(defaultValue = "1") int page,
                                                                       @RequestParam(defaultValue = "10") int size,
                                                                       @RequestParam(required = false) String policyType,
                                                                       @RequestParam(required = false) String keyword) {
        try {
            return Result.success(policyService.getPublishedPage(page, size, policyType, keyword));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取新闻详情（公开接口）
     */
    @GetMapping("/news/{id}")
    public Result<IndustryNews> getNewsById(@PathVariable Long id) {
        try {
            IndustryNews news = newsService.getById(id);
            if (news != null) {
                newsService.incrementViewCount(id);
            }
            return Result.success(news);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取政策详情（公开接口）
     */
    @GetMapping("/policy/{id}")
    public Result<IndustryPolicy> getPolicyById(@PathVariable Long id) {
        try {
            IndustryPolicy policy = policyService.getById(id);
            if (policy != null) {
                policyService.incrementViewCount(id);
            }
            return Result.success(policy);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }
}
