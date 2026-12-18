package com.job.jobsearch.application.service;


import com.job.jobsearch.application.dto.NoteRequest;
import com.job.jobsearch.application.dto.NoteResponse;
import com.job.jobsearch.application.entity.ApplicationNoteEntity;
import com.job.jobsearch.application.repository.ApplicationNoteRepository;
import com.job.jobsearch.application.repository.ApplicationRepository;
import com.job.jobsearch.common.exception.NotFoundException;
import com.job.jobsearch.company.service.CompanyAccess;
import com.job.jobsearch.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class ApplicationNoteService {
    private final ApplicationNoteRepository noteRepository;
    private final ApplicationRepository applicationRepository;
    private final UserRepository userRepository;
    private final CompanyAccess companyAccess;

    // GET /api/me/applications/{id}/notes
    public List<NoteResponse> findAll(Long userId, Long applicationId) {
        checkMine(userId, applicationId);
        return noteRepository.findByApplicationIdOrderByIdAsc(applicationId).stream()
                .map(NoteResponse::from)
                .toList();
    }

    // POST /api/me/applications/{id}/notes
    @Transactional
    public NoteResponse add(Long userId, Long applicationId, NoteRequest request) {
        checkMine(userId, applicationId);

        ApplicationNoteEntity note = new ApplicationNoteEntity();
        note.setApplication(applicationRepository.getReferenceById(applicationId));  // no SELECT, just the id
        note.setAuthor(userRepository.getReferenceById(userId));
        note.setBody(request.body().trim());               // @NotBlank already refused "   "
        noteRepository.save(note);
        return NoteResponse.from(note);
    }

    // the application must be on one of MY company's jobs, else 404
    private void checkMine(Long userId, Long applicationId) {
        Long companyId = companyAccess.membershipOf(userId).getCompany().getId();
        if (!applicationRepository.existsByIdAndJobCompanyId(applicationId, companyId)) {
            throw new NotFoundException("Application not found");
        }
    }
}
