package com.heishi.bioliterature.controller;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.heishi.bioliterature.common.Result;
import com.heishi.bioliterature.dto.PubMedCollectRequest;
import com.heishi.bioliterature.entity.CrawlTask;
import com.heishi.bioliterature.mapper.CrawlTaskMapper;
import com.heishi.bioliterature.service.PubMedCollectService;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

@RestController
@RequestMapping("/api/crawl")
@RequiredArgsConstructor
public class CrawlTaskController {
    private final CrawlTaskMapper crawlTaskMapper;
    private final PubMedCollectService pubMedCollectService;
    private final JdbcTemplate jdbcTemplate;

    @PostMapping("/tasks")
    public Result<Map<String, Object>> create(@RequestBody CreateTaskRequest request) {
        if (request == null || request.getQuery() == null || request.getQuery().isBlank()) return Result.error(400, "检索关键词不能为空");
        int limit = request.getRetmax() == null ? 20 : request.getRetmax();
        if (limit < 1 || limit > 100) return Result.error(400, "最大采集数量必须在 1 到 100 之间");
        PubMedCollectRequest collectRequest = new PubMedCollectRequest();
        collectRequest.setQuery(request.getQuery().trim());
        collectRequest.setRetmax(limit);
        CompletableFuture.runAsync(() -> pubMedCollectService.collect(collectRequest));
        return Result.success("采集任务已提交", Map.of("status", "accepted", "query", collectRequest.getQuery()));
    }

    @GetMapping("/tasks")
    public Result<List<CrawlTask>> list() {
        return Result.success(crawlTaskMapper.selectList(Wrappers.<CrawlTask>lambdaQuery()
                .orderByDesc(CrawlTask::getCreatedAt).last("LIMIT 100")));
    }

    @GetMapping("/tasks/{id}")
    public Result<CrawlTask> get(@PathVariable Long id) {
        CrawlTask task = crawlTaskMapper.selectById(id);
        return task == null ? Result.error(404, "采集任务不存在") : Result.success(task);
    }

    @GetMapping("/statistics")
    public Result<Map<String, Object>> statistics() {
        Map<String, Object> result = new java.util.LinkedHashMap<>();
        result.put("summary", jdbcTemplate.queryForMap("""
                SELECT COUNT(*) taskCount,
                       COALESCE(SUM(success_count), 0) successCount,
                       COALESCE(SUM(failed_count), 0) failedCount
                FROM crawl_task"""));
        result.put("taskTrend", jdbcTemplate.queryForList("""
                SELECT DATE(created_at) day, COUNT(*) taskCount, COALESCE(SUM(success_count), 0) successCount
                FROM crawl_task GROUP BY DATE(created_at) ORDER BY day DESC LIMIT 14"""));
        result.put("sourceDistribution", jdbcTemplate.queryForList("""
                SELECT data_source source, COUNT(*) count FROM paper GROUP BY data_source ORDER BY count DESC"""));
        result.put("yearDistribution", jdbcTemplate.queryForList("""
                SELECT publication_year year, COUNT(*) count FROM paper WHERE publication_year IS NOT NULL
                GROUP BY publication_year ORDER BY publication_year DESC LIMIT 12"""));
        result.put("accessDistribution", jdbcTemplate.queryForList("""
                SELECT CASE WHEN pdf_url IS NOT NULL AND pdf_url != '' THEN 'OPEN_FULL_TEXT'
                            WHEN full_text_url IS NOT NULL AND full_text_url != '' THEN 'PUBLISHER_LINK'
                            ELSE 'ABSTRACT_ONLY' END status, COUNT(*) count
                FROM paper GROUP BY status"""));
        result.put("popularQueries", jdbcTemplate.queryForList("""
                SELECT query_text query, COUNT(*) count FROM crawl_task GROUP BY query_text ORDER BY count DESC LIMIT 8"""));
        return Result.success(result);
    }

    @Data
    public static class CreateTaskRequest {
        private String source;
        private String query;
        private Integer retmax;
    }
}
