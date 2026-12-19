package com.job.jobsearch.company.service;

import com.job.jobsearch.common.exception.BadRequestException;
import com.job.jobsearch.common.exception.NotFoundException;
import com.job.jobsearch.company.dto.CompanyMemberResponse;
import com.job.jobsearch.company.dto.CompanyRequest;
import com.job.jobsearch.company.dto.CompanyResponse;
import com.job.jobsearch.company.dto.PublicCompanyResponse;
import com.job.jobsearch.company.entity.CompanyEntity;
import com.job.jobsearch.company.entity.CompanyMemberEntity;
import com.job.jobsearch.company.repository.CompanyMemberRepository;
import com.job.jobsearch.company.repository.CompanyRepository;
import com.job.jobsearch.storage.entity.StoredFileEntity;
import com.job.jobsearch.storage.service.StoredFileService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;



@Service
@Transactional(readOnly=true)
@RequiredArgsConstructor
public class CompanyService {
    private static final long MAX_LOGO_SIZE = 2 * 1024 * 1024;
    private final CompanyAccess companyAccess;
    private final CompanyRepository companyRepository;
    private final CompanyMemberRepository companyMemberRepository;

    private final StoredFileService storedFileService;

    public java.util.List<CompanyMemberResponse> members(Long userId) {
        Long companyId = companyAccess.membershipOf(userId).getCompany().getId();
        return companyMemberRepository.findByCompanyId(companyId).stream().map(CompanyMemberResponse::from).toList();
    }

    public CompanyResponse getMine(Long userId){
        CompanyMemberEntity member = companyAccess.membershipOf(userId);
        return CompanyResponse.from(member.getCompany(),member.getMemberRole());
    }

    public PublicCompanyResponse getPublic(String slug) {
        CompanyEntity company = companyRepository.findBySlugAndVerifiedTrue(slug)
                .orElseThrow(() -> new NotFoundException("Company not found"));
        return PublicCompanyResponse.from(company);
    }
    public StoredFileService.FileDownload getPublicLogo(String slug) {
        CompanyEntity company = companyRepository.findBySlugAndVerifiedTrue(slug)
                .orElseThrow(() -> new NotFoundException("Company not found"));
        if (company.getLogoFile() == null) {
            throw new NotFoundException("This company has no logo");
        }
        return storedFileService.open(company.getLogoFile());   // reads key + type INSIDE the transaction
    }




    @Transactional
    public CompanyResponse update(Long userId, CompanyRequest request) {
        CompanyMemberEntity member = companyAccess.ownerOf(userId);
        CompanyEntity company = member.getCompany();
        apply(company, request);
        return CompanyResponse.from(company, member.getMemberRole());
    }
    // POST /api/me/company/logo
    @Transactional
    public CompanyResponse uploadLogo(Long userId, MultipartFile file) {
        CompanyMemberEntity member = companyAccess.ownerOf(userId);     // recruiter → 403
        CompanyEntity company = member.getCompany();

        // 1. logo rules: stays here
        if (file.isEmpty()) {
            throw new BadRequestException("The file is empty");
        }
        if (file.getSize() > MAX_LOGO_SIZE) {
            throw new BadRequestException("The logo must be 2 MB or less");
        }
        byte[] bytes = StoredFileService.readBytes(file);
        String contentType = detectImageType(bytes);
        if (contentType == null) {
            throw new BadRequestException("Only PNG, JPEG and WebP images are accepted");
        }

        // 2. disk + stored_file row (the file is removed automatically if anything below fails)
        StoredFileEntity logo = storedFileService.store(userId, bytes, file.getOriginalFilename(), contentType);

        // 3. swap: the company points to the new logo, the old one is removed (its disk file after commit)
        StoredFileEntity old = company.getLogoFile();
        company.setLogoFile(logo);
        if (old != null) {
            storedFileService.delete(old);
        }
        return CompanyResponse.from(company, member.getMemberRole());
    }


    // PNG, JPEG and WebP each start with fixed "magic bytes"
    private static String detectImageType(byte[] b) {
        if (b.length >= 8 && (b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G') {
            return "image/png";
        }
        if (b.length >= 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) {
            return "image/jpeg";
        }
        if (b.length >= 12 && b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F'
                && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P') {
            return "image/webp";
        }
        return null;
    }

    private void apply(CompanyEntity company, CompanyRequest request) {
        company.setName(request.name().trim());
        company.setIndustry(trimOrNull(request.industry()));
        company.setSizeRange(request.sizeRange());
        company.setWebsite(trimOrNull(request.website()));
        company.setAddress(trimOrNull(request.address()));
        company.setAbout(trimOrNull(request.about()));
    }

    private static String trimOrNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
