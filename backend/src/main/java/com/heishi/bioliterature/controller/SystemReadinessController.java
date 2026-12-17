package com.heishi.bioliterature.controller;

import com.heishi.bioliterature.common.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/system")
@RequiredArgsConstructor
public class SystemReadinessController {
    private final JdbcTemplate jdbcTemplate;
    @Value("${collector.pubmed.email:${NCBI_EMAIL:}}") private String ncbiEmail;
    @Value("${review.api-base-url:}") private String reviewApiUrl;
    @Value("${review.api-key:}") private String reviewApiKey;
    @Value("${review.model:}") private String reviewModel;

    @GetMapping("/readiness")
    public Result<Map<String, Object>> readiness() {
        Map<String, Object> checks = new LinkedHashMap<>();
        checks.put("backend", check("UP", "后端服务可用"));
        try {
            Long count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM paper", Long.class);
            checks.put("database", check("UP", "数据库可用，共 " + count + " 篇文献"));
        } catch (Exception exception) {
            checks.put("database", check("DOWN", "数据库连接失败"));
        }
        checks.put("pubmed", check(StringUtils.hasText(ncbiEmail) ? "UP" : "WARN",
                StringUtils.hasText(ncbiEmail) ? "PubMed 联系邮箱已配置" : "未配置 NCBI_EMAIL，无法启动采集"));
        boolean modelReady = StringUtils.hasText(reviewApiUrl) && StringUtils.hasText(reviewApiKey) && StringUtils.hasText(reviewModel);
        checks.put("reviewModel", check(modelReady ? "UP" : "WARN",
                modelReady ? "智能综述模型已配置" : "模型未配置，其他功能仍可正常使用"));
        return Result.success(checks);
    }

    private Map<String, String> check(String status, String message) {
        return Map.of("status", status, "message", message);
    }
}
