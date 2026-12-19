package com.job.jobsearch.auth.service;

import com.job.jobsearch.auth.dto.LoginRequest;
import com.job.jobsearch.auth.dto.RefreshRequest;
import com.job.jobsearch.auth.dto.RegisterCandidateRequest;
import com.job.jobsearch.auth.dto.RegisterEmployerRequest;
import com.job.jobsearch.auth.dto.TokenResponse;
import com.job.jobsearch.auth.security.JwtService;

import com.job.jobsearch.candidate.entity.CandidateProfileEntity;
import com.job.jobsearch.candidate.repository.CandidateProfileRepository;
import com.job.jobsearch.common.exception.ConflictException;
import com.job.jobsearch.common.exception.UnauthorizedException;
import com.job.jobsearch.company.entity.CompanyEntity;
import com.job.jobsearch.company.entity.CompanyMemberEntity;
import com.job.jobsearch.company.repository.CompanyMemberRepository;
import com.job.jobsearch.company.repository.CompanyRepository;
import com.job.jobsearch.company.entity.MemberRole;
import com.job.jobsearch.user.entity.UserEntity;
import com.job.jobsearch.user.repository.UserRepository;
import com.job.jobsearch.user.dto.UserResponse;
import com.job.jobsearch.user.entity.UserRole;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.time.Instant;
import java.util.Locale;

@Service
@Transactional(readOnly = true)
public class AuthService {

    private final UserRepository userRepository;
    private final CandidateProfileRepository candidateProfileRepository;
    private final CompanyRepository companyRepository;
    private final CompanyMemberRepository companyMemberRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final SessionService sessionService;
    private final String fakeHash;

    public AuthService(UserRepository userRepository,
                       CandidateProfileRepository candidateProfileRepository,
                       CompanyRepository companyRepository,
                       CompanyMemberRepository companyMemberRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       SessionService sessionService) {
        this.userRepository = userRepository;
        this.candidateProfileRepository = candidateProfileRepository;
        this.companyRepository = companyRepository;
        this.companyMemberRepository = companyMemberRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.sessionService = sessionService;
        this.fakeHash = passwordEncoder.encode("nobody has this password");
    }

    // user + candidate_profile, in one transaction: both rows or none
    @Transactional
    public UserResponse registerCandidate(RegisterCandidateRequest request) {
        UserEntity user = createUser(request.email(), request.password(), UserRole.CANDIDATE);

        CandidateProfileEntity profile = new CandidateProfileEntity();
        profile.setUser(user);                 // @MapsId: the profile id becomes the user id
        profile.setFullName(request.fullName().trim());
        candidateProfileRepository.save(profile);

        return UserResponse.from(user);
    }

    // user + company + company_member (OWNER), in one transaction
    @Transactional
    public UserResponse registerEmployer(RegisterEmployerRequest request) {
        UserEntity user = createUser(request.email(), request.password(), UserRole.EMPLOYER);

        CompanyEntity company = new CompanyEntity();
        company.setName(request.companyName().trim());
        company.setSlug(uniqueSlug(request.companyName()));
        companyRepository.save(company);

        CompanyMemberEntity member = new CompanyMemberEntity();
        member.setUser(user);                  // @MapsId: the member id is the user id
        member.setCompany(company);
        member.setMemberRole(MemberRole.OWNER);
        companyMemberRepository.save(member);

        return UserResponse.from(user);
    }

    @Transactional
    public TokenResponse login(LoginRequest request, String userAgent, String ip) {
        UserEntity user = userRepository.findByEmail(request.email().toLowerCase(Locale.ROOT)).orElse(null);

        // unknown email: check a fake hash, so the answer takes the same time
        String hash = user == null || user.getPasswordHash() == null ? fakeHash : user.getPasswordHash();
        boolean passwordOk = passwordEncoder.matches(request.password(), hash);

        if (user == null || user.getPasswordHash() == null || !passwordOk || !user.isActive()) {
            throw new UnauthorizedException("Wrong email or password");
        }
        user.setLastLoginAt(Instant.now()); // dirty checking saves it (admin users page shows it)
        String refreshToken = sessionService.open(user, userAgent, ip);
        return new TokenResponse(jwtService.createAccessToken(user), refreshToken);
    }

    @Transactional
    public TokenResponse refresh(RefreshRequest request) {
        SessionService.Renewed renewed = sessionService.renew(request.refreshToken());
        return new TokenResponse(jwtService.createAccessToken(renewed.user()), renewed.refreshToken());
    }

    @Transactional
    public void logout(RefreshRequest request) {
        sessionService.close(request.refreshToken());
    }

    private UserEntity createUser(String rawEmail, String password, UserRole role) {
        String email = rawEmail.trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmail(email)) {
            throw new ConflictException("Email already exists");
        }
        UserEntity user = new UserEntity();
        user.setEmail(email);
        user.setRole(role);
        user.setPasswordHash(passwordEncoder.encode(password));
        return userRepository.save(user);
    }

    // "Café & Co" -> "cafe-co", then "cafe-co-2", "cafe-co-3"... if taken
    private String uniqueSlug(String name) {
        String base = Normalizer.normalize(name, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")            // drop accents
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")        // anything else becomes a dash
                .replaceAll("(^-|-$)", "");           // no dash at the start or end
        if (base.isEmpty()) {
            base = "company";
        }
        if (base.length() > 150) {
            base = base.substring(0, 150).replaceAll("-$", "");
        }
        String slug = base;
        for (int i = 2; companyRepository.existsBySlug(slug); i++) {
            slug = base + "-" + i;
        }
        return slug;
    }
}
