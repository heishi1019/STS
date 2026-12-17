package com.heishi.bioliterature.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SearchPaperResponse {
    private Long id;
    private String title;
    private String titleZh;
    private String abstractText;
    private String abstractZh;
    private String journal;
    private Integer publishYear;
    private String doi;
    private String pmid;
    private String pdfUrl;
    private String fullTextUrl;
    private String pmcid;
    private String dataSource;
    private String sourceUrl;
    private String accessStatus;
    private java.time.LocalDateTime collectedAt;
    private Integer valueScore;
    private Integer relevanceScore;
    private Integer recencyScore;
    private Integer completenessScore;
    private Integer accessScore;
    private Integer relationshipScore;
    private List<BiomedicalEntitySummary> entities;
    private List<PaperDetailResponse.TagSummary> tags;
    private List<TopicSummary> topics;
}
