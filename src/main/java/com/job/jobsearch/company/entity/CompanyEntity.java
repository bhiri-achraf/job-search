package com.job.jobsearch.company.entity;

import com.job.jobsearch.common.entity.BaseUpdatedAtEntity;
import com.job.jobsearch.storage.entity.StoredFileEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "company")
@Getter
@Setter
@NoArgsConstructor
public class CompanyEntity extends BaseUpdatedAtEntity {

    @Column(nullable = false)
    private String name;

    // lower-case-with-dashes, used in public URLs
    @Column(nullable = false, unique = true)
    private String slug;

    private String industry;

    // mapped by CompanySizeConverter (autoApply), not @Enumerated
    private CompanySize sizeRange;

    private String website;

    private String address;

    private String about;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "logo_file_id")
    private StoredFileEntity logoFile;

    // set by an admin
    @Column(nullable = false)
    private boolean verified = false;
}
