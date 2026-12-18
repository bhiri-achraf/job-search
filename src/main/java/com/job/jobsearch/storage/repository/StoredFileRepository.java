package com.job.jobsearch.storage.repository;

import com.job.jobsearch.storage.entity.StoredFileEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StoredFileRepository extends JpaRepository<StoredFileEntity,Long> {
}
