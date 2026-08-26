package com.opshub.taskservice.domain;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import lombok.*;
import lombok.experimental.SuperBuilder;

@Entity
@DiscriminatorValue("FEATURE")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class FeatureTask extends Task {

    @Column(name = "story_points")
    private Integer storyPoints;

    @Column(name = "target_release")
    private String targetRelease;

    @Override
    public TaskType getTaskType() {
        return TaskType.FEATURE;
    }
}
