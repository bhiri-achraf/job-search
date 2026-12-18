package com.job.jobsearch.job.service;

import com.job.jobsearch.candidate.repository.CandidateProfileRepository;
import com.job.jobsearch.common.exception.NotFoundException;
import com.job.jobsearch.common.web.PageResponse;
import com.job.jobsearch.job.dto.PublicJobSummaryResponse;
import com.job.jobsearch.job.entity.JobEntity;
import com.job.jobsearch.job.entity.SavedJobEntity;
import com.job.jobsearch.job.entity.SavedJobId;
import com.job.jobsearch.job.repository.JobRepository;
import com.job.jobsearch.job.repository.JobSpecs;
import com.job.jobsearch.job.repository.SavedJobRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class SavedJobService {
    private final SavedJobRepository savedJobRepository;
    private final JobRepository jobRepository;
    private final CandidateProfileRepository candidateProfileRepository;

    // PUT /api/me/saved-jobs/{jobId}: "make sure this job is saved" (calling it twice is fine)
    @Transactional
    public void save(Long userId, Long jobId) {
        if (savedJobRepository.existsById(new SavedJobId(userId, jobId))) {
            return;                                              // already saved: nothing to do
        }
        // only a job the public can see can be saved (no drafts, closed, unverified...)
        JobEntity job = jobRepository.findOne(JobSpecs.isPublic().and(JobSpecs.idIs(jobId)))
                .orElseThrow(() -> new NotFoundException("Job not found"));

        SavedJobEntity saved = new SavedJobEntity();
        saved.setCandidate(candidateProfileRepository.getReferenceById(userId));   // @MapsId("candidateId")
        saved.setJob(job);                                                         // @MapsId("jobId")
        savedJobRepository.save(saved);
    }

    // DELETE /api/me/saved-jobs/{jobId}: "make sure it's not saved" (not saved → still fine)
    @Transactional
    public void unsave(Long userId, Long jobId) {
        savedJobRepository.deleteById(new SavedJobId(userId, jobId));
    }

    // GET /api/me/saved-jobs: newest saved first
    public PageResponse<PublicJobSummaryResponse> findMine(Long userId, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, 100),
                Sort.by(Sort.Direction.DESC, "createdAt"));
        return PageResponse.from(
                savedJobRepository.findByCandidateUserId(userId, pageable)
                        .map(saved -> PublicJobSummaryResponse.from(saved.getJob())));
    }
}
