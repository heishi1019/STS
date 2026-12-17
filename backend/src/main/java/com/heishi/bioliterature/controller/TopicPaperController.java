package com.heishi.bioliterature.controller;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.heishi.bioliterature.common.Result;
import com.heishi.bioliterature.entity.Paper;
import com.heishi.bioliterature.entity.TopicPaper;
import com.heishi.bioliterature.service.PaperService;
import com.heishi.bioliterature.service.TopicPaperService;
import com.heishi.bioliterature.service.TopicService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import com.heishi.bioliterature.dto.EvidenceUpdateRequest;
import com.heishi.bioliterature.dto.EvidenceSummaryResponse;
import java.util.Set;

import java.util.List;

@RestController
@RequestMapping("/api/topics/{topicId}/papers")
@RequiredArgsConstructor
public class TopicPaperController {

    private final TopicService topicService;
    private final PaperService paperService;
    private final TopicPaperService topicPaperService;

    @PostMapping("/{paperId}")
    public Result<Paper> add(@PathVariable Long topicId, @PathVariable Long paperId) {
        if (topicService.getById(topicId) == null) {
            return Result.error(404, "专题不存在");
        }
        Paper paper = paperService.getById(paperId);
        if (paper == null) {
            return Result.error(404, "文献不存在");
        }
        long existing = topicPaperService.count(Wrappers.<TopicPaper>lambdaQuery()
                .eq(TopicPaper::getTopicId, topicId)
                .eq(TopicPaper::getPaperId, paperId));
        if (existing > 0) {
            return Result.success("文献已加入该专题", paper);
        }
        try {
            topicPaperService.save(TopicPaper.builder()
                    .topicId(topicId)
                    .paperId(paperId)
                    .addedBy("manual")
                    .evidenceStatus("PENDING")
                    .build());
            return Result.success("文献加入专题成功", paper);
        } catch (DuplicateKeyException exception) {
            return Result.success("文献已加入该专题", paper);
        }
    }

    @DeleteMapping("/{paperId}")
    public Result<Void> remove(@PathVariable Long topicId, @PathVariable Long paperId) {
        boolean removed = topicPaperService.remove(Wrappers.<TopicPaper>lambdaQuery()
                .eq(TopicPaper::getTopicId, topicId)
                .eq(TopicPaper::getPaperId, paperId));
        return removed
                ? Result.success("文献移出专题成功", null)
                : Result.error(404, "专题文献关联不存在");
    }

    @GetMapping
    public Result<List<Paper>> list(@PathVariable Long topicId) {
        if (topicService.getById(topicId) == null) {
            return Result.error(404, "专题不存在");
        }
        List<Long> paperIds = topicPaperService.list(Wrappers.<TopicPaper>lambdaQuery()
                        .eq(TopicPaper::getTopicId, topicId))
                .stream()
                .map(TopicPaper::getPaperId)
                .toList();
        if (paperIds.isEmpty()) {
            return Result.success(List.of());
        }
        return Result.success(paperService.list(Wrappers.<Paper>lambdaQuery()
                .in(Paper::getId, paperIds)
                .orderByDesc(Paper::getPublicationYear)
                .orderByDesc(Paper::getId)));
    }

    @PatchMapping("/{paperId}/evidence")
    public Result<TopicPaper> updateEvidence(
            @PathVariable Long topicId,
            @PathVariable Long paperId,
            @RequestBody EvidenceUpdateRequest request) {
        TopicPaper relation = topicPaperService.getOne(Wrappers.<TopicPaper>lambdaQuery()
                .eq(TopicPaper::getTopicId, topicId).eq(TopicPaper::getPaperId, paperId));
        if (relation == null) return Result.error(404, "专题文献关联不存在");
        String status = request == null || request.getStatus() == null ? "" : request.getStatus().trim().toUpperCase();
        if (!Set.of("PENDING", "INCLUDED", "EXCLUDED", "CITED").contains(status)) {
            return Result.error(400, "证据状态不合法");
        }
        if ("EXCLUDED".equals(status) && (request.getExclusionReason() == null || request.getExclusionReason().isBlank())) {
            return Result.error(400, "排除文献时必须填写原因");
        }
        relation.setEvidenceStatus(status);
        relation.setExclusionReason("EXCLUDED".equals(status) ? request.getExclusionReason().trim() : null);
        relation.setReviewNote(request.getReviewNote());
        topicPaperService.updateById(relation);
        return Result.success("证据状态已更新", relation);
    }

    @GetMapping("/evidence-summary")
    public Result<EvidenceSummaryResponse> evidenceSummary(@PathVariable Long topicId) {
        java.util.List<TopicPaper> rows = topicPaperService.list(Wrappers.<TopicPaper>lambdaQuery().eq(TopicPaper::getTopicId, topicId));
        java.util.function.LongPredicate unused = value -> value > 0;
        return Result.success(EvidenceSummaryResponse.builder()
                .total(rows.size())
                .pending(countStatus(rows, "PENDING"))
                .included(countStatus(rows, "INCLUDED"))
                .excluded(countStatus(rows, "EXCLUDED"))
                .cited(countStatus(rows, "CITED"))
                .build());
    }

    @GetMapping("/evidence-relations")
    public Result<List<TopicPaper>> evidenceRelations(@PathVariable Long topicId) {
        return Result.success(topicPaperService.list(Wrappers.<TopicPaper>lambdaQuery()
                .eq(TopicPaper::getTopicId, topicId).orderByDesc(TopicPaper::getUpdatedAt)));
    }

    private long countStatus(List<TopicPaper> rows, String status) {
        return rows.stream().filter(row -> status.equals(row.getEvidenceStatus()) ||
                ("PENDING".equals(status) && row.getEvidenceStatus() == null)).count();
    }
}
