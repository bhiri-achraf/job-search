package com.job.jobsearch.candidate.service;

import com.job.jobsearch.application.repository.ApplicationRepository;
import com.job.jobsearch.candidate.dto.CvDocumentResponse;
import com.job.jobsearch.candidate.entity.CvDocumentEntity;
import com.job.jobsearch.candidate.repository.CandidateProfileRepository;
import com.job.jobsearch.candidate.repository.CvDocumentRepository;
import com.job.jobsearch.common.exception.BadRequestException;
import com.job.jobsearch.common.exception.NotFoundException;
import com.job.jobsearch.storage.entity.StoredFileEntity;
import com.job.jobsearch.storage.repository.StoredFileRepository;
import com.job.jobsearch.storage.service.StorageService;
import com.job.jobsearch.storage.service.StoredFileService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class CvDocumentService {
    private static final long MAX_SIZE = 10 * 1024 * 1024;   // 10 MB
    private static final Set<String> ALLOWED_TYPES = Set.of(
            "application/pdf",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document"   // .docx
    );

    private final CvDocumentRepository cvDocumentRepository;
    private final StoredFileRepository storedFileRepository;
    private final CandidateProfileRepository candidateProfileRepository;
    private final ApplicationRepository applicationRepository;
    private final StorageService storageService;
    private final CvTextExtractor cvTextExtractor;
    private  final StoredFileService storedFileService;

    public List<CvDocumentResponse> findMine(Long userId) {
        return cvDocumentRepository.findByCandidateUserIdOrderByCreatedAtDesc(userId)
                .stream().map(CvDocumentResponse::from).toList();
    }

    @Transactional
    public CvDocumentResponse upload(Long userId, MultipartFile file, String label) {
        // 1. CV rules: stays here (types and size are specific to CVs)
        if (file.isEmpty()) {
            throw new BadRequestException("The file is empty");
        }
        if (file.getSize() > MAX_SIZE) {
            throw new BadRequestException("The file is larger than 10 MB");
        }
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_TYPES.contains(contentType)) {
            throw new BadRequestException("Only PDF and DOCX files are accepted");
        }
        byte[] bytes = StoredFileService.readBytes(file);          // ← now from the shared class
        if (contentType.equals("application/pdf") && !startsWith(bytes, "%PDF")) {
            throw new BadRequestException("This file is not a real PDF");
        }

        // 2 + 3. disk + stored_file row: ONE line now (cleanup on rollback is inside)
        StoredFileEntity stored = storedFileService.store(userId, bytes, file.getOriginalFilename(), contentType);

        // 4 + 5. the CV row: stays here (this is what makes it a CV)
        CvDocumentEntity cv = new CvDocumentEntity();
        cv.setCandidate(candidateProfileRepository.getReferenceById(userId));
        cv.setFile(stored);
        cv.setLabel(label.trim());
        cv.setDefaultCv(!cvDocumentRepository.existsByCandidateUserId(userId));
        cv.setExtractedText(cvTextExtractor.extract(bytes, contentType));
        return CvDocumentResponse.from(cvDocumentRepository.save(cv));
    }

    // PUT /api/me/cvs/{id}/default
    @Transactional
    public CvDocumentResponse makeDefault(Long userId, Long id) {
        CvDocumentEntity cv = findMineOrThrow(userId, id);
        cvDocumentRepository.clearDefault(userId);      // all mine → false (one UPDATE, right now)
        cv.setDefaultCv(true);                          // this one → true (dirty checking, at commit)
        return CvDocumentResponse.from(cv);
    }

    // DELETE /api/me/cvs/{id}
    @Transactional
    public void delete(Long userId, Long id) {
        CvDocumentEntity cv = findMineOrThrow(userId, id);          // someone else's id → 404
        StoredFileEntity file = cv.getFile();
        boolean wasDefault = cv.isDefaultCv();

        // 1. remove it from "my CVs"
        cvDocumentRepository.delete(cv);
        cvDocumentRepository.flush();                               // send the DELETE now (see below)

        // 2. if it was the default, the newest remaining CV becomes the default
        if (wasDefault) {
            cvDocumentRepository.findFirstByCandidateUserIdOrderByCreatedAtDesc(userId)
                    .ifPresent(next -> next.setDefaultCv(true));
        }

        // 3. the file itself: keep it if an application was sent with it
        if (!applicationRepository.existsByCvFileId(file.getId())) {
            storedFileService.delete(file);
        }
    }

    private CvDocumentEntity findMineOrThrow(Long userId, Long id) {
        return cvDocumentRepository.findByIdAndCandidateUserId(id, userId)
                .orElseThrow(() -> new NotFoundException("CV not found"));
    }

    private static byte[] readBytes(MultipartFile file) {
        try {
            return file.getBytes();
        } catch (IOException e) {
            throw new BadRequestException("Could not read the file");
        }
    }

    private static boolean startsWith(byte[] bytes, String prefix) {
        byte[] p = prefix.getBytes(StandardCharsets.US_ASCII);
        return bytes.length >= p.length && Arrays.equals(Arrays.copyOf(bytes, p.length), p);
    }

    // keep only the file name ("C:\fakepath\CV.pdf" → "CV.pdf"), max 255 characters
    private static String cleanName(String name) {
        if (name == null || name.isBlank()) return "cv";
        String base = Paths.get(name.replace('\\', '/')).getFileName().toString();
        return base.length() > 255 ? base.substring(base.length() - 255) : base;
    }

}
