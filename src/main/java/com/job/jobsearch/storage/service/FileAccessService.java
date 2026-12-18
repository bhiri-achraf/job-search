package com.job.jobsearch.storage.service;

import com.job.jobsearch.application.repository.ApplicationRepository;
import com.job.jobsearch.common.exception.NotFoundException;
import com.job.jobsearch.company.repository.CompanyMemberRepository;
import com.job.jobsearch.storage.entity.StoredFileEntity;
import com.job.jobsearch.storage.repository.StoredFileRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class FileAccessService {
    private final StoredFileRepository storedFileRepository;
    private final CompanyMemberRepository companyMemberRepository;
    private final ApplicationRepository applicationRepository;
    private final StoredFileService storedFileService;

    public StoredFileService.FileDownload download(Long userId, Long fileId) {
        StoredFileEntity file = storedFileRepository.findById(fileId)
                .orElseThrow(() -> new NotFoundException("File not found"));

        if (!canRead(userId, file)) {
            throw new NotFoundException("File not found");     // same message: don't reveal it exists
        }
        return storedFileService.open(file);
    }

    private boolean canRead(Long userId, StoredFileEntity file) {
        // 1. my own file (my CV, my photo, the logo I uploaded)
        if (file.getOwner().getId().equals(userId)) {
            return true;
        }
        // 2. I'm a company member, and this file was sent in an application to one of OUR jobs
        return companyMemberRepository.findById(userId)
                .map(member -> applicationRepository.existsByCvFileIdAndJobCompanyId(
                        file.getId(), member.getCompany().getId()))
                .orElse(false);                                // a candidate is no company's member
    }
}
