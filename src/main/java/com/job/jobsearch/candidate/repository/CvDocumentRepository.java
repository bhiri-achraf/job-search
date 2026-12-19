package com.job.jobsearch.candidate.repository;

import com.job.jobsearch.candidate.entity.CvDocumentEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface CvDocumentRepository extends JpaRepository<CvDocumentEntity,Long> {
    List<CvDocumentEntity> findByCandidateUserIdOrderByCreatedAtDesc(Long userId);
    Optional<CvDocumentEntity> findByIdAndCandidateUserId(Long id, Long userId);
    boolean existsByCandidateUserId(Long userId);
    Optional<CvDocumentEntity> findFirstByCandidateUserIdOrderByCreatedAtDesc(Long userId);
    @Modifying
    @Query("update CvDocumentEntity cv set cv.defaultCv = false where cv.candidate.userId = :userId")
    void clearDefault(Long userId);
    Optional<CvDocumentEntity> findByCandidateUserIdAndDefaultCvTrue(Long userId);

    // the AI worker: an application points to the FILE; its text is on the cv_document
    Optional<CvDocumentEntity> findByFileId(Long fileId);
}
