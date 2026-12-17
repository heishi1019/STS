package com.heishi.bioliterature.controller;

import com.heishi.bioliterature.common.Result;
import com.heishi.bioliterature.entity.TopicReview;
import com.heishi.bioliterature.service.TopicReviewService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/topics/{topicId}/reviews")
@RequiredArgsConstructor
public class TopicReviewController {
    private final TopicReviewService topicReviewService;

    @PostMapping
    public Result<TopicReview> generate(@PathVariable Long topicId) {
        return Result.success("智能综述生成成功", topicReviewService.generate(topicId));
    }

    @GetMapping
    public Result<List<TopicReview>> list(@PathVariable Long topicId) {
        return Result.success(topicReviewService.list(topicId));
    }

    @GetMapping("/{reviewId}")
    public Result<TopicReview> get(@PathVariable Long topicId, @PathVariable Long reviewId) {
        TopicReview review = topicReviewService.get(topicId, reviewId);
        return review == null ? Result.error(404, "综述不存在") : Result.success(review);
    }
}
