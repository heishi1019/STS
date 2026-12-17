package com.heishi.bioliterature.dto;

import lombok.Data;

@Data
public class EvidenceUpdateRequest {
    private String status;
    private String exclusionReason;
    private String reviewNote;
}
