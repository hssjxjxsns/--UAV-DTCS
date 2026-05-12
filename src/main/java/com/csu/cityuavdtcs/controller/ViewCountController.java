package com.csu.cityuavdtcs.controller;

import com.csu.cityuavdtcs.common.Result;
import com.csu.cityuavdtcs.entity.ViewCount;
import com.csu.cityuavdtcs.service.ViewCountService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/view-count")
public class ViewCountController {

    private final ViewCountService viewCountService;

    public ViewCountController(ViewCountService viewCountService) {
        this.viewCountService = viewCountService;
    }

    @GetMapping
    public Result<ViewCount> getViewCount() {
        ViewCount viewCount = viewCountService.getCurrentViewCount();
        return Result.success(viewCount);
    }

    @PostMapping("/increment")
    public Result<Void> incrementViewCount() {
        viewCountService.incrementViewCount();
        return Result.success();
    }
}
