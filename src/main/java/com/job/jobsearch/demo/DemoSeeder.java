package com.job.jobsearch.demo;

import com.job.jobsearch.application.dto.ApplyRequest;
import com.job.jobsearch.application.dto.ChangeStatusRequest;
import com.job.jobsearch.application.entity.ApplicationStatus;
import com.job.jobsearch.application.service.ApplicationNoteService;
import com.job.jobsearch.application.service.ApplicationService;
import com.job.jobsearch.application.dto.NoteRequest;
import com.job.jobsearch.assessment.dto.AnswerRequest;
import com.job.jobsearch.assessment.dto.AssessmentRequest;
import com.job.jobsearch.assessment.dto.AssessmentRequest.OptionRequest;
import com.job.jobsearch.assessment.dto.AssessmentRequest.QuestionRequest;
import com.job.jobsearch.assessment.dto.AssessmentResponse;
import com.job.jobsearch.assessment.dto.CandidateAttemptResponse;
import com.job.jobsearch.assessment.dto.GradeRequest;
import com.job.jobsearch.assessment.entity.QuestionType;
import com.job.jobsearch.assessment.service.AssessmentService;
import com.job.jobsearch.assessment.service.AttemptService;
import com.job.jobsearch.auth.dto.RegisterCandidateRequest;
import com.job.jobsearch.auth.dto.RegisterEmployerRequest;
import com.job.jobsearch.auth.service.AuthService;
import com.job.jobsearch.candidate.dto.*;
import com.job.jobsearch.candidate.entity.CvDocumentEntity;
import com.job.jobsearch.candidate.repository.CandidateProfileRepository;
import com.job.jobsearch.candidate.repository.CvDocumentRepository;
import com.job.jobsearch.candidate.service.*;
import com.job.jobsearch.company.dto.CompanyRequest;
import com.job.jobsearch.company.entity.CompanySize;
import com.job.jobsearch.company.service.CompanyAccess;
import com.job.jobsearch.company.service.CompanyService;
import com.job.jobsearch.interview.dto.InterviewRequest;
import com.job.jobsearch.interview.entity.InterviewMode;
import com.job.jobsearch.interview.entity.MeetingProvider;
import com.job.jobsearch.interview.service.InterviewService;
import com.job.jobsearch.job.dto.JobRequest;
import com.job.jobsearch.job.dto.JobSkillItem;
import com.job.jobsearch.job.entity.ContractType;
import com.job.jobsearch.job.entity.ExperienceLevel;
import com.job.jobsearch.job.entity.JobCategoryEntity;
import com.job.jobsearch.job.entity.WorkMode;
import com.job.jobsearch.job.repository.JobCategoryRepository;
import com.job.jobsearch.job.service.JobService;
import com.job.jobsearch.storage.entity.StoredFileEntity;
import com.job.jobsearch.storage.service.StoredFileService;
import com.job.jobsearch.user.entity.UserEntity;
import com.job.jobsearch.user.entity.UserRole;
import com.job.jobsearch.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

// Demo mode, like drive and ecommerce: DEMO_ENABLED=true creates, once, a small believable world
// (a verified company with jobs and a test, candidates who applied, a graded test, an interview)
// and, at EVERY start, resets the three public demo accounts (password, active, demo flag).
//
// The world is built through the real services, not raw INSERTs: history rows, notifications and
// AI scores come out exactly as they would for real users. One transaction: all of it, or nothing.
@Component
@ConditionalOnBooleanProperty("app.demo.enabled")
@RequiredArgsConstructor
@Slf4j
public class DemoSeeder implements ApplicationRunner {

    public static final String PASSWORD = "demo1234";
    public static final String CANDIDATE = "candidate@demo.com";
    public static final String EMPLOYER = "employer@demo.com";
    public static final String ADMIN = "admin@demo.com";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthService authService;
    private final CompanyService companyService;
    private final CompanyAccess companyAccess;
    private final JobService jobService;
    private final JobCategoryRepository categoryRepository;
    private final AssessmentService assessmentService;
    private final AttemptService attemptService;
    private final CandidateProfileService profileService;
    private final CandidateSkillService skillService;
    private final ExperienceService experienceService;
    private final EducationService educationService;
    private final CandidateProfileRepository profileRepository;
    private final CvDocumentRepository cvDocumentRepository;
    private final StoredFileService storedFileService;
    private final CvTextExtractor cvTextExtractor;
    private final ApplicationService applicationService;
    private final ApplicationNoteService noteService;
    private final InterviewService interviewService;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!userRepository.existsByEmail(EMPLOYER)) {
            seed();
            log.info("Demo data created");
        }
        resetAccount(CANDIDATE);
        resetAccount(EMPLOYER);
        resetAdmin();
        log.info("Demo accounts ready: {}, {}, {} (password {})", CANDIDATE, EMPLOYER, ADMIN, PASSWORD);
    }

    // someone may have changed the password or blocked the account: every start puts it back
    private void resetAccount(String email) {
        userRepository.findByEmail(email).ifPresent(u -> {
            u.setPasswordHash(passwordEncoder.encode(PASSWORD));
            u.setActive(true);
            u.setDemo(true);
        });
    }

    private void resetAdmin() {
        UserEntity admin = userRepository.findByEmail(ADMIN).orElseGet(() -> {
            UserEntity u = new UserEntity();
            u.setEmail(ADMIN);
            u.setRole(UserRole.ADMIN);
            return u;
        });
        admin.setPasswordHash(passwordEncoder.encode(PASSWORD));
        admin.setRole(UserRole.ADMIN);
        admin.setActive(true);
        admin.setDemo(true);
        userRepository.save(admin);
    }

    // ------------------------------------------------------------------ the world

    private void seed() {
        Map<String, Long> categories = new HashMap<>();
        for (JobCategoryEntity c : categoryRepository.findAllByOrderByNameAsc()) {
            categories.put(c.getName(), c.getId());
        }

        // --- the employer and its company (verified: its jobs are public)
        authService.registerEmployer(new RegisterEmployerRequest(EMPLOYER, PASSWORD, "Nova Tech"));
        Long employer = idOf(EMPLOYER);
        companyService.update(employer, new CompanyRequest("Nova Tech", "Software", CompanySize.M,
                "https://novatech.example.com", "Les Berges du Lac 2, Tunis",
                "Nova Tech builds booking and payment software for 300+ clinics and hotels across North Africa. "
                        + "Small teams, real ownership, a 4-day office week and a yearly conference budget."));
        companyAccess.membershipOf(employer).getCompany().setVerified(true);

        // --- the test, attached to the backend job
        AssessmentResponse test = assessmentService.create(employer, new AssessmentRequest(
                "Java & Spring basics",
                "Four short questions. The timer starts when you open the test; your answers are saved as you go.",
                20, new BigDecimal("60"),
                List.of(
                        new QuestionRequest(QuestionType.SINGLE_CHOICE,
                                "Which annotation makes a Spring Data repository method run an UPDATE query?",
                                BigDecimal.ONE, null, null, List.of(
                                new OptionRequest("@Transactional", false),
                                new OptionRequest("@Modifying", true),
                                new OptionRequest("@Query(update = true)", false))),
                        new QuestionRequest(QuestionType.MULTIPLE_CHOICE,
                                "Which of these are HTTP methods that should not change data?",
                                new BigDecimal("2"), null, null, List.of(
                                new OptionRequest("GET", true),
                                new OptionRequest("POST", false),
                                new OptionRequest("HEAD", true),
                                new OptionRequest("DELETE", false))),
                        new QuestionRequest(QuestionType.SINGLE_CHOICE,
                                "What does @Version on an entity field give you?",
                                BigDecimal.ONE, null, null, List.of(
                                new OptionRequest("Optimistic locking", true),
                                new OptionRequest("A database sequence", false),
                                new OptionRequest("Soft delete", false))),
                        new QuestionRequest(QuestionType.TEXT,
                                "In two or three sentences: how do you avoid the N+1 query problem with JPA?",
                                new BigDecimal("3"), null, null, List.of()))));

        // --- jobs
        Long backend = publish(employer, new JobRequest("Backend Java Developer (Spring Boot)",
                """
                You will build the REST APIs behind our booking platform: Spring Boot 3, PostgreSQL, Docker.

                What you'll do
                - design and ship new endpoints with the product team
                - keep queries fast (we care about N+1 and indexes)
                - review code and pair with two other backend developers

                What we offer: hybrid work (2 days remote), private health insurance, training budget.
                """, categories.get("Software development"), "Tunis", WorkMode.HYBRID, ContractType.FULL_TIME,
                ExperienceLevel.MID, 3000, 4500, "TND", null, test.id(),
                List.of(new JobSkillItem("java", true), new JobSkillItem("spring boot", true),
                        new JobSkillItem("postgresql", true), new JobSkillItem("docker", false))));
        Long frontend = publish(employer, new JobRequest("Angular Front-end Developer",
                """
                Join the team that builds our clinic dashboard (Angular, TypeScript, Tailwind).
                You care about details, accessibility and fast pages. Fully remote within Tunisia.
                """, categories.get("Software development"), "Remote", WorkMode.REMOTE, ContractType.FULL_TIME,
                ExperienceLevel.MID, 2800, 4000, "TND", null, null,
                List.of(new JobSkillItem("angular", true), new JobSkillItem("typescript", true),
                        new JobSkillItem("tailwind", false))));
        Long data = publish(employer, new JobRequest("Junior Data Analyst",
                """
                Turn booking data into weekly reports for our clients. SQL every day, some Python,
                dashboards in Power BI. A first internship or project in data is enough.
                """, categories.get("Data & AI"), "Tunis", WorkMode.ONSITE, ContractType.FULL_TIME,
                ExperienceLevel.JUNIOR, 2000, 2800, "TND", null, null,
                List.of(new JobSkillItem("sql", true), new JobSkillItem("python", true),
                        new JobSkillItem("power bi", false))));
        publish(employer, new JobRequest("Product Designer (UI/UX)",
                """
                Own the design of our mobile booking app, from user interviews to Figma prototypes.
                6-month contract, renewable.
                """, categories.get("Design"), "Tunis", WorkMode.HYBRID, ContractType.CONTRACT,
                ExperienceLevel.SENIOR, 3500, 5000, "TND", null, null,
                List.of(new JobSkillItem("figma", true), new JobSkillItem("user research", false))));
        jobService.create(employer, new JobRequest("DevOps Engineer",
                "Draft: Kubernetes, CI/CD, monitoring. Not published yet.",
                categories.get("Software development"), "Tunis", WorkMode.HYBRID, ContractType.FULL_TIME,
                ExperienceLevel.SENIOR, null, null, "TND", null, null,
                List.of(new JobSkillItem("docker", true), new JobSkillItem("kubernetes", true))));

        // --- the demo candidate, with a full profile and a real PDF CV (its text feeds the AI score)
        Long sara = candidate(CANDIDATE, PASSWORD, "Sara Ben Ali", "Java developer, 3 years, Spring Boot & Angular",
                "Tunis", "I like clean APIs, readable SQL and shipping small things often.",
                List.of(skill("java", 5), skill("spring boot", 4), skill("postgresql", 4), skill("docker", 3),
                        skill("angular", 3), skill("typescript", 3), skill("git", 4)),
                List.of(new ExperienceRequest("Java Developer", "Medisoft", LocalDate.now().minusYears(2).withDayOfMonth(1), null,
                                "Spring Boot APIs for a clinic management product; PostgreSQL, Docker, GitLab CI."),
                        new ExperienceRequest("Junior Developer (internship)", "Vermeg", LocalDate.now().minusYears(3).withDayOfMonth(1),
                                LocalDate.now().minusYears(2).withDayOfMonth(1).minusDays(1), "Angular screens and REST integration.")),
                List.of(new EducationRequest("Software engineering degree", "Computer science", "ENSI",
                        LocalDate.of(2018, 9, 1), LocalDate.of(2021, 6, 30))));

        // --- three more candidates, so the employer has a pipeline to look at (they can't log in)
        Long yassine = candidate("yassine.trabelsi@example.com", UUID.randomUUID() + "Aa1!", "Yassine Trabelsi",
                "Backend developer, Java & Kotlin", "Sfax", null,
                List.of(skill("java", 4), skill("spring boot", 4), skill("kotlin", 3), skill("postgresql", 3)),
                List.of(new ExperienceRequest("Backend Developer", "Telnet", LocalDate.now().minusYears(4), null, "Payment microservices.")),
                List.of(new EducationRequest("Master", "Software engineering", "FSS", LocalDate.of(2016, 9, 1), LocalDate.of(2018, 6, 30))));
        Long amira = candidate("amira.haddad@example.com", UUID.randomUUID() + "Aa1!", "Amira Haddad",
                "Front-end developer", "Tunis", null,
                List.of(skill("angular", 4), skill("typescript", 4), skill("tailwind", 4), skill("java", 2)),
                List.of(new ExperienceRequest("Front-end Developer", "InstaDeep", LocalDate.now().minusYears(2), null, "Angular dashboards.")),
                List.of(new EducationRequest("Bachelor", "Computer science", "ISI", LocalDate.of(2017, 9, 1), LocalDate.of(2020, 6, 30))));
        Long karim = candidate("karim.jlassi@example.com", UUID.randomUUID() + "Aa1!", "Karim Jlassi",
                "PHP developer moving to Java", "Sousse", null,
                List.of(skill("php", 4), skill("laravel", 4), skill("mysql", 3)),
                List.of(new ExperienceRequest("PHP Developer", "Web agency", LocalDate.now().minusYears(1), null, "Laravel websites.")),
                List.of());

        // --- applications, moved along the pipeline like a recruiter would
        Long saraBackend = apply(sara, backend, "I have built Spring Boot APIs for a clinic product for two years: your booking platform is very close to what I do today.");
        Long saraFront = apply(sara, frontend, "Angular is my second love after Spring: I'd enjoy working on the dashboard.");
        apply(sara, data, null);
        Long yassineBackend = apply(yassine, backend, "Four years of Java backend work, mostly payments.");
        apply(amira, backend, null);
        Long amiraFront = apply(amira, frontend, "I build Angular dashboards every day at InstaDeep.");
        Long karimBackend = apply(karim, backend, "I want to move from PHP to Java and learn fast.");

        move(employer, saraBackend, ApplicationStatus.SHORTLISTED, "Strong Spring Boot background");
        move(employer, saraBackend, ApplicationStatus.ASSESSMENT, null);
        move(employer, saraFront, ApplicationStatus.SHORTLISTED, null);
        move(employer, yassineBackend, ApplicationStatus.SHORTLISTED, null);
        move(employer, amiraFront, ApplicationStatus.SHORTLISTED, "Great portfolio");
        move(employer, karimBackend, ApplicationStatus.REJECTED, "We need production Java experience for this role, sorry.");
        noteService.add(employer, saraBackend, new NoteRequest("Talked on the phone: available in one month, salary expectations in range."));

        // --- Sara takes the test (answers correctly, the text answer is graded by the recruiter)
        Map<Long, AssessmentResponse.OptionResponse> options = test.questions().stream()
                .flatMap(q -> q.options().stream())
                .collect(Collectors.toMap(AssessmentResponse.OptionResponse::id, Function.identity()));
        CandidateAttemptResponse attempt = attemptService.start(sara, saraBackend);
        for (CandidateAttemptResponse.Question q : attempt.questions()) {
            if (q.type() == QuestionType.TEXT) {
                attemptService.saveAnswer(sara, attempt.id(), q.id(), new AnswerRequest(null,
                        "Fetch what the page needs in the same query: @EntityGraph or a JOIN FETCH, "
                                + "or a DTO projection. And check the SQL log while developing."));
            } else {
                List<Long> correct = q.options().stream().map(CandidateAttemptResponse.Option::id)
                        .filter(id -> options.get(id).correct()).toList();
                attemptService.saveAnswer(sara, attempt.id(), q.id(), new AnswerRequest(correct, null));
            }
        }
        attemptService.submit(sara, attempt.id());
        Long textQuestion = attempt.questions().stream().filter(q -> q.type() == QuestionType.TEXT)
                .findFirst().orElseThrow().id();
        attemptService.grade(employer, attempt.id(), textQuestion, new GradeRequest(new BigDecimal("2.5")));

        // --- an interview in two days (moves the application to INTERVIEW)
        Instant inTwoDays = Instant.now().plus(2, ChronoUnit.DAYS).truncatedTo(ChronoUnit.HOURS);
        interviewService.schedule(employer, saraBackend, new InterviewRequest(inTwoDays, 45, InterviewMode.VIDEO,
                MeetingProvider.GOOGLE_MEET, "https://meet.google.com/nov-atec-hdemo", null, null));
    }

    // ------------------------------------------------------------------ helpers

    private Long publish(Long employer, JobRequest request) {
        Long id = jobService.create(employer, request).id();
        jobService.publish(employer, id);
        return id;
    }

    private Long apply(Long candidate, Long job, String coverLetter) {
        return applicationService.apply(candidate, job, new ApplyRequest(null, coverLetter)).id();
    }

    private void move(Long employer, Long application, ApplicationStatus to, String note) {
        applicationService.changeStatus(employer, application, new ChangeStatusRequest(to, note));
    }

    private static CandidateSkillItem skill(String name, int level) {
        return new CandidateSkillItem(name, (short) level);
    }

    private Long candidate(String email, String password, String name, String headline, String location, String bio,
                           List<CandidateSkillItem> skills, List<ExperienceRequest> experiences,
                           List<EducationRequest> educations) {
        authService.registerCandidate(new RegisterCandidateRequest(email, password, name));
        Long id = idOf(email);
        profileService.update(id, new CandidateProfileRequest(name, headline, null, location, null, bio, true));
        skillService.replace(id, new CandidateSkillsRequest(skills));
        experiences.forEach(e -> experienceService.create(id, e));
        educations.forEach(e -> educationService.create(id, e));
        addCv(id, name, headline, skills, experiences, educations);
        return id;
    }

    // a real PDF made with PDFBox, stored like an upload, its text extracted like an upload
    private void addCv(Long candidateId, String name, String headline, List<CandidateSkillItem> skills,
                       List<ExperienceRequest> experiences, List<EducationRequest> educations) {
        List<String> lines = new ArrayList<>();
        lines.add(name);
        lines.add(headline);
        lines.add("");
        lines.add("SKILLS");
        lines.add(skills.stream().map(CandidateSkillItem::name).collect(Collectors.joining(", ")));
        lines.add("");
        lines.add("EXPERIENCE");
        for (ExperienceRequest e : experiences) {
            lines.add(e.jobTitle() + " - " + e.companyName() + " (" + e.startDate().getYear() + " - "
                    + (e.endDate() == null ? "today" : e.endDate().getYear()) + ")");
            if (e.description() != null) lines.add("  " + e.description());
        }
        lines.add("");
        lines.add("EDUCATION");
        for (EducationRequest e : educations) {
            lines.add(e.degree() + ", " + e.fieldOfStudy() + " - " + e.institution());
        }
        byte[] pdf = pdf(lines);
        String fileName = name.replace(' ', '_') + "_CV.pdf";
        StoredFileEntity file = storedFileService.store(candidateId, pdf, fileName, "application/pdf");
        CvDocumentEntity cv = new CvDocumentEntity();
        cv.setCandidate(profileRepository.getReferenceById(candidateId));
        cv.setFile(file);
        cv.setLabel("CV English");
        cv.setDefaultCv(true);
        cv.setExtractedText(cvTextExtractor.extract(pdf, "application/pdf"));
        cvDocumentRepository.save(cv);
    }

    private static byte[] pdf(List<String> lines) {
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDPage page = new PDPage();
            doc.addPage(page);
            PDType1Font font = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
            try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                cs.beginText();
                cs.setFont(font, 11);
                cs.setLeading(16);
                cs.newLineAtOffset(60, 720);
                for (String line : lines) {
                    cs.showText(line);
                    cs.newLine();
                }
                cs.endText();
            }
            doc.save(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("Could not build the demo CV", e);
        }
    }

    private Long idOf(String email) {
        return userRepository.findByEmail(email).orElseThrow().getId();
    }
}
