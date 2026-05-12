package com.csu.cityuavdtcs.controller;

import com.csu.cityuavdtcs.annotation.OperationLog;
import com.csu.cityuavdtcs.common.Result;
import com.csu.cityuavdtcs.entity.IndustryNews;
import com.csu.cityuavdtcs.entity.IndustryPolicy;
import com.csu.cityuavdtcs.service.IndustryNewsService;
import com.csu.cityuavdtcs.service.IndustryPolicyService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class NewsPolicyController {

    private final IndustryNewsService newsService;
    private final IndustryPolicyService policyService;

    public NewsPolicyController(IndustryNewsService newsService,
                              IndustryPolicyService policyService) {
        this.newsService = newsService;
        this.policyService = policyService;
    }

    // ==================== 行业新闻管理 ====================

    /**
     * 获取新闻列表（管理员，分页）
     */
    @GetMapping("/news/list")
    public Result<Map<String, Object>> listNews(
            IndustryNews news,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size) {
        try {
            List<IndustryNews> list = newsService.list(news);
            // 简单分页逻辑（前端分页）
            int total = list.size();
            int start = (page - 1) * size;
            int end = Math.min(start + size, total);
            List<IndustryNews> pageList = start < total ? list.subList(start, end) : new java.util.ArrayList<>();

            Map<String, Object> result = new java.util.HashMap<>();
            result.put("list", pageList);
            result.put("total", total);

            return Result.success(result);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取新闻详情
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
     * 创建新闻
     */
    @PostMapping("/news")
    @OperationLog(action = "CREATE", module = "NEWS", description = "创建了新闻")
    public Result<IndustryNews> createNews(@RequestBody IndustryNews news) {
        try {
            return Result.success(newsService.create(news));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 更新新闻
     */
    @PutMapping("/news/{id}")
    @OperationLog(action = "UPDATE", module = "NEWS", description = "更新了新闻")
    public Result<IndustryNews> updateNews(@PathVariable Long id, @RequestBody IndustryNews news) {
        try {
            news.setId(id);
            return Result.success(newsService.update(news));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 删除新闻
     */
    @DeleteMapping("/news/{id}")
    @OperationLog(action = "DELETE", module = "NEWS", description = "删除了新闻")
    public Result<Void> deleteNews(@PathVariable Long id) {
        try {
            newsService.delete(id);
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 增加新闻浏览量
     */
    @PutMapping("/news/{id}/view")
    public Result<Void> increaseNewsViewCount(@PathVariable Long id) {
        try {
            newsService.incrementViewCount(id);
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    // ==================== 政策法规管理 ====================

    /**
     * 获取政策列表（管理员，分页）
     */
    @GetMapping("/policy/list")
    public Result<Map<String, Object>> listPolicies(
            IndustryPolicy policy,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size) {
        try {
            List<IndustryPolicy> list = policyService.list(policy);
            // 简单分页逻辑（前端分页）
            int total = list.size();
            int start = (page - 1) * size;
            int end = Math.min(start + size, total);
            List<IndustryPolicy> pageList = start < total ? list.subList(start, end) : new java.util.ArrayList<>();

            Map<String, Object> result = new java.util.HashMap<>();
            result.put("list", pageList);
            result.put("total", total);

            return Result.success(result);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取政策详情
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

    /**
     * 创建政策
     */
    @PostMapping("/policy")
    @OperationLog(action = "CREATE", module = "POLICY", description = "创建了政策")
    public Result<IndustryPolicy> createPolicy(@RequestBody IndustryPolicy policy) {
        try {
            return Result.success(policyService.create(policy));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 更新政策
     */
    @PutMapping("/policy/{id}")
    @OperationLog(action = "UPDATE", module = "POLICY", description = "更新了政策")
    public Result<IndustryPolicy> updatePolicy(@PathVariable Long id, @RequestBody IndustryPolicy policy) {
        try {
            policy.setId(id);
            return Result.success(policyService.update(policy));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 删除政策
     */
    @DeleteMapping("/policy/{id}")
    @OperationLog(action = "DELETE", module = "POLICY", description = "删除了政策")
    public Result<Void> deletePolicy(@PathVariable Long id) {
        try {
            policyService.delete(id);
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 增加政策浏览量
     */
    @PutMapping("/policy/{id}/view")
    public Result<Void> increasePolicyViewCount(@PathVariable Long id) {
        try {
            policyService.incrementViewCount(id);
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

}
