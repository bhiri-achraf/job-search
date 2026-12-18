package com.job.jobsearch.company.entity;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

// used instead of @Enumerated: Java XS <-> database "1-10"
@Converter(autoApply = true)
public class CompanySizeConverter implements AttributeConverter<CompanySize, String> {

    @Override
    public String convertToDatabaseColumn(CompanySize size) {
        return size == null ? null : size.getLabel();
    }

    @Override
    public CompanySize convertToEntityAttribute(String label) {
        return label == null ? null : CompanySize.fromLabel(label);
    }
}
