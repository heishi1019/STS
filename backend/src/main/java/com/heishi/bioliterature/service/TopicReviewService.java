package com.heishi.bioliterature.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.heishi.bioliterature.entity.Paper;
import com.heishi.bioliterature.entity.Topic;
import com.heishi.bioliterature.entity.TopicPaper;
import com.heishi.bioliterature.entity.TopicReview;
import com.heishi.bioliterature.mapper.TopicReviewMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class TopicReviewService {
    private static final Pattern CITATION = Pattern.compile("\\[\\d+(?:[，,、-]\\d+)*]");

    private final TopicService topicService;
    private final TopicPaperService topicPaperService;
    private final PaperService paperService;
    private final TopicReviewMapper topicReviewMapper;
    private final ObjectMapper objectMapper;

    @Value("${review.api-base-url:}") private String apiBaseUrl;
    @Value("${review.api-key:}") private String apiKey;
    @Value("${review.model:}") private String model;

    public TopicReview generate(Long topicId) {
        Topic topic = topicService.getById(topicId);
        if (topic == null) throw new IllegalArgumentException("专题不存在");
        if (!StringUtils.hasText(apiBaseUrl) || !StringUtils.hasText(apiKey) || !StringUtils.hasText(model)) {
            throw new IllegalStateException("智能综述模型尚未配置，请设置 REVIEW_API_BASE_URL、REVIEW_API_KEY 和 REVIEW_MODEL");
        }
        List<TopicPaper> relations = topicPaperService.list(Wrappers.<TopicPaper>lambdaQuery()
                .eq(TopicPaper::getTopicId, topicId)
                .in(TopicPaper::getEvidenceStatus, List.of("INCLUDED", "CITED")));
        if (relations.isEmpty()) throw new IllegalStateException("请先在专题中纳入至少一篇证据文献");
        List<Paper> papers = paperService.listByIds(relations.stream().map(TopicPaper::getPaperId).toList());
        if (papers.isEmpty()) throw new IllegalStateException("未找到可用于综述的文献");

        Map<Integer, Map<String, Object>> citationMap = new LinkedHashMap<>();
        StringBuilder evidence = new StringBuilder();
        int index = 1;
        for (Paper paper : papers) {
            Map<String, Object> citation = new LinkedHashMap<>();
            citation.put("paperId", paper.getId());
            citation.put("title", paper.getTitle());
            citation.put("pmid", paper.getPmid());
            citation.put("doi", paper.getDoi());
            citationMap.put(index, citation);
            evidence.append("[").append(index).append("] 标题：").append(safe(paper.getTitle()))
                    .append("\n摘要：").append(safe(paper.getAbstractText())).append("\nPMID：")
                    .append(safe(paper.getPmid())).append("；DOI：").append(safe(paper.getDoi())).append("\n\n");
            index++;
        }

        String prompt = "你是严谨的生物医学证据综述助手。仅可使用下方证据，不得补充外部事实。" +
                "请用中文按‘研究背景、研究现状、主要发现、争议与局限、结论’五节输出 Markdown。" +
                "每个包含事实判断的段落末尾必须用[1]或[1,2]标注文献编号；证据不足必须明确写‘现有文献不足以支持结论’。\n\n专题：" +
                topic.getName() + "\n\n证据：\n" + evidence;
        Map<String, Object> body = Map.of(
                "model", model,
                "temperature", 0.1,
                "messages", List.of(
                        Map.of("role", "system", "content", "所有结论必须可追溯，不得编造引文。"),
                        Map.of("role", "user", "content", prompt)));
        JsonNode response = RestClient.builder().baseUrl(apiBaseUrl)
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                .build().post().uri("/chat/completions")
                .contentType(MediaType.APPLICATION_JSON).body(body).retrieve().body(JsonNode.class);
        String content = response == null ? null : response.path("choices").path(0).path("message").path("content").asText(null);
        validateReview(content, papers.size());
        try {
            TopicReview review = TopicReview.builder()
                    .topicId(topicId).title(topic.getName() + "证据综述")
                    .contentMarkdown(content).citationMap(objectMapper.writeValueAsString(citationMap))
                    .modelName(model).paperCount(papers.size()).status("SUCCESS").build();
            topicReviewMapper.insert(review);
            return review;
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("综述引文映射保存失败", exception);
        }
    }

    public List<TopicReview> list(Long topicId) {
        return topicReviewMapper.selectList(Wrappers.<TopicReview>lambdaQuery()
                .eq(TopicReview::getTopicId, topicId).orderByDesc(TopicReview::getCreatedAt));
    }

    public TopicReview get(Long topicId, Long reviewId) {
        return topicReviewMapper.selectOne(Wrappers.<TopicReview>lambdaQuery()
                .eq(TopicReview::getId, reviewId).eq(TopicReview::getTopicId, topicId));
    }

    private void validateReview(String content, int paperCount) {
        if (!StringUtils.hasText(content)) throw new IllegalStateException("模型未返回综述内容");
        List<String> unsupported = new ArrayList<>();
        for (String paragraph : content.split("\\n\\s*\\n|\\r?\\n(?=[-*] )")) {
            String value = paragraph.trim();
            if (value.isEmpty() || value.startsWith("#") || value.length() < 30 || value.contains("现有文献不足以支持结论")) continue;
            if (!CITATION.matcher(value).find()) unsupported.add(value.substring(0, Math.min(40, value.length())));
        }
        if (!unsupported.isEmpty()) throw new IllegalStateException("模型返回了没有引文支持的段落，已拒绝保存，请重试");
        java.util.regex.Matcher matcher = Pattern.compile("\\[(\\d+)").matcher(content);
        while (matcher.find()) if (Integer.parseInt(matcher.group(1)) > paperCount) {
            throw new IllegalStateException("模型引用了不存在的文献编号，已拒绝保存");
        }
    }

    private String safe(String value) { return value == null || value.isBlank() ? "未提供" : value; }
}
