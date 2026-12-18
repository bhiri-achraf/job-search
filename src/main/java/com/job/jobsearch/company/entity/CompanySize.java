package com.job.jobsearch.company.entity;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

// the database stores "1-10", "11-50"... which are not valid Java names,
// so each constant carries its label and CompanySizeConverter does the mapping
@Getter
@RequiredArgsConstructor
public enum CompanySize {
    XS("1-10"),
    S("11-50"),
    M("51-200"),
    L("201-1000"),
    XL("1000+");

    private final String label;

    public static CompanySize fromLabel(String label) {
        for (CompanySize size : values()) {
            if (size.label.equals(label)) return size;
        }
        throw new IllegalArgumentException("Unknown company size: " + label);
    }
}
