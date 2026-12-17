package com.heishi.bioliterature.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaperLinkSummary {
    private Long id;
    private String title;
    private String journal;
    private Integer publishYear;
    private String relationship;
}
