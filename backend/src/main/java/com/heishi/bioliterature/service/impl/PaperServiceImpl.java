package com.heishi.bioliterature.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.heishi.bioliterature.dto.PaperDetailResponse;
import com.heishi.bioliterature.entity.Paper;
import com.heishi.bioliterature.mapper.PaperMapper;
import com.heishi.bioliterature.service.PaperService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PaperServiceImpl extends ServiceImpl<PaperMapper, Paper> implements PaperService {

    @Override
    @Transactional(readOnly = true)
    public IPage<Paper> searchPage(
            long page,
            long size,
            String title,
            String author,
            String keyword,
            String journal,
            String doi,
            String pmid,
            Integer year,
            String dataSource,
            Long tagId,
            Long topicId) {
        return baseMapper.searchPapers(
                Page.of(page, size),
                trim(title),
                trim(author),
                trim(keyword),
                trim(journal),
                trim(doi),
                trim(pmid),
                year,
                trim(dataSource),
                tagId,
                topicId);
    }

    @Override
    @Transactional(readOnly = true)
    public PaperDetailResponse getDetailById(Long id) {
        Paper paper = getById(id);
        if (paper == null) {
            return null;
        }

        return PaperDetailResponse.builder()
                .id(paper.getId())
                .title(paper.getTitle())
                .titleZh(paper.getTitleZh())
                .abstractText(paper.getAbstractText())
                .abstractZh(paper.getAbstractZh())
                .journal(paper.getJournal())
                .publishYear(paper.getPublicationYear())
                .doi(paper.getDoi())
                .pmid(paper.getPmid())
                .pmcid(paper.getPmcid())
                .dataSource(paper.getDataSource())
                .sourceUrl(resolveSourceUrl(paper))
                .accessStatus(resolveAccessStatus(paper))
                .collectedAt(paper.getCollectedAt() == null ? paper.getUpdatedAt() : paper.getCollectedAt())
                .valueScore(calculateValueScore(paper))
                .pdfUrl(paper.getPdfUrl())
                .fullTextUrl(paper.getFullTextUrl())
                .authors(baseMapper.selectAuthorsByPaperId(id))
                .keywords(baseMapper.selectKeywordsByPaperId(id))
                .tags(baseMapper.selectTagsByPaperId(id))
                .topics(baseMapper.selectTopicsByPaperId(id))
                .entities(baseMapper.selectEntitiesByPaperId(id))
                .references(baseMapper.selectReferencesByPaperId(id))
                .citedBy(baseMapper.selectCitedBy(id))
                .relatedPapers(baseMapper.selectRelatedPapers(id))
                .build();
    }

    private String trim(String value) {
        return value == null ? null : value.trim();
    }

    private String resolveSourceUrl(Paper paper) {
        if (paper.getSourceUrl() != null && !paper.getSourceUrl().isBlank()) return paper.getSourceUrl();
        if (paper.getPmcid() != null && !paper.getPmcid().isBlank()) return "https://pmc.ncbi.nlm.nih.gov/articles/" + paper.getPmcid() + "/";
        if (paper.getPmid() != null && !paper.getPmid().isBlank()) return "https://pubmed.ncbi.nlm.nih.gov/" + paper.getPmid() + "/";
        if (paper.getDoi() != null && !paper.getDoi().isBlank()) return "https://doi.org/" + paper.getDoi();
        return null;
    }

    private String resolveAccessStatus(Paper paper) {
        if (paper.getAccessStatus() != null && !paper.getAccessStatus().isBlank()) return paper.getAccessStatus();
        if (paper.getPdfUrl() != null && !paper.getPdfUrl().isBlank()) return "OPEN_FULL_TEXT";
        if (paper.getFullTextUrl() != null && !paper.getFullTextUrl().isBlank()) return "PUBLISHER_LINK";
        return "ABSTRACT_ONLY";
    }

    private int calculateValueScore(Paper paper) {
        int score = 15;
        int currentYear = java.time.Year.now().getValue();
        if (paper.getPublicationYear() != null) score += paper.getPublicationYear() >= currentYear - 2 ? 20 : paper.getPublicationYear() >= currentYear - 5 ? 14 : 8;
        if (paper.getTitle() != null && !paper.getTitle().isBlank()) score += 5;
        if (paper.getAbstractText() != null && !paper.getAbstractText().isBlank()) score += 5;
        if (paper.getJournal() != null && !paper.getJournal().isBlank()) score += 3;
        if (paper.getPmid() != null && !paper.getPmid().isBlank()) score += 4;
        if (paper.getDoi() != null && !paper.getDoi().isBlank()) score += 3;
        if (paper.getPdfUrl() != null && !paper.getPdfUrl().isBlank()) score += 20;
        else if (paper.getFullTextUrl() != null && !paper.getFullTextUrl().isBlank()) score += 12;
        return Math.min(score, 100);
    }
}
