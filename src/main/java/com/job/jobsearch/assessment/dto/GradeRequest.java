package com.job.jobsearch.assessment.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

// the max (the question's points) is checked in the service
public record GradeRequest(@NotNull @DecimalMin("0") BigDecimal points) {
}
