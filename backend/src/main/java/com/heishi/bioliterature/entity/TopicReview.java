package com.heishi.bioliterature.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("topic_review")
public class TopicReview {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long topicId;
    private String title;
    private String contentMarkdown;
    private String citationMap;
    private String modelName;
    private Integer paperCount;
    private String status;
    private LocalDateTime createdAt;
}
