# Recruit: from the database to Spring Boot

Same way as ecommerce, drive and erp: **you** build it, one stage at a time.
I give the SQL of every migration ready to paste, you write the Java (entities, repositories, services, controllers).

- Schema to look at: [recruit.dbml](recruit.dbml) → paste it into https://dbdiagram.io/d to see the diagram.
- This guide: part A = the logic (read it before you write any code), part B = create the project and the tables, part C = the build stages.

---

# Part A: understand the logic first

## A1. What the app does

Three kinds of users:

| Role | What they do |
|---|---|
| CANDIDATE | fills a profile (education, experience, skills), uploads CVs, searches jobs, applies, takes tests, sees the status of each application |
| EMPLOYER | belongs to a company, posts jobs, builds tests, reads applications ranked by AI score, moves them through the pipeline, schedules interviews |
| ADMIN | verifies companies, blocks accounts, manages categories and skills |

The whole app turns around one flow, the **pipeline** of an application:

```
SUBMITTED → SHORTLISTED → ASSESSMENT → INTERVIEW → OFFER → HIRED
     ↓            ↓            ↓            ↓          ↓
  REJECTED     REJECTED     REJECTED     REJECTED   REJECTED
(the candidate can WITHDRAW at any step before HIRED)
```

- SUBMITTED: just applied. The AI scoring runs in the background.
- SHORTLISTED: a recruiter liked it.
- ASSESSMENT: the job has a test, the candidate must take it. Skipped if the job has no test.
- INTERVIEW: at least one interview is planned.
- OFFER → HIRED or REJECTED. HIRED, REJECTED and WITHDRAWN are final: nothing moves after them.

## A2. What I changed in your first schema, and why

| Your version | Now | Why |
|---|---|---|
| uuid ids | `bigint` identity | same as drive/erp, simpler in JPA, smaller indexes. You can still expose a uuid later if you want unguessable URLs |
| one `users` table with candidate **and** employer columns (25 columns, half always null) | `users` (login only) + `candidate_profile` + `company` + `company_member` | a user is one thing; mixing two profiles in one row means nothing stops an employer from having a `cv_url`. Also several recruiters can now work for the same company |
| `tfa_secret`, `phone` in users | phone moved to the profile, 2FA moved to "Later" | build login first, 2FA is a stage on its own |
| `jobs.category` = text pointing to `categories.name` | `job.category_id` → `job_category` | a FK on an id is the normal way; renaming a category then doesn't break jobs |
| `is_deleted` + `status` on jobs | `status` DRAFT / PUBLISHED / CLOSED / ARCHIVED | two fields that say almost the same thing drift apart. ARCHIVED = your soft delete. A job with applications can't be hard-deleted at all (FK RESTRICT) |
| no skills | `skill`, `candidate_skill`, `job_skill` | needed to match candidates and jobs (filters + AI scoring) |
| `applications.cv_url` text | `cv_document` (a candidate keeps several CVs) + `application.cv_file_id` | uploads are files with metadata (like drive `stored_object`). The application points to the exact file sent, so changing CV later doesn't change old applications |
| `notes` column on applications | `application_note` table + `application_status_history` | several recruiters, several notes, and you get the timeline of every status change for free |
| `tests.config json`, `test_questions.options/correct json` | real columns + `question_option` table with `is_correct` | JSON hides the rules from the database: nothing checks the duration, nothing stops a QCM without options. With a table, JPA maps it like everything else and you can never send `is_correct` by mistake if your DTO doesn't have it |
| `tests.job_id` (a test belongs to one job) | `job.assessment_id` (a job uses one test) | the same "Java basics" test can be reused on 5 jobs |
| `test_submissions` with `answers json` | `assessment_attempt` + `attempt_answer` + `attempt_answer_option` | the attempt has a server-side timer (`deadline_at`), a status, and a score per answer so a recruiter can grade the text questions one by one |
| `test` as a name | `assessment` | a Java class `Test` clashes with JUnit's `@Test` everywhere in your tests |
| `meetings` | `interview` with mode VIDEO / PHONE / ONSITE, status, feedback, rating | an interview isn't always a video link, and after it you want the feedback |
| nothing | `notification` | the candidate must know when their status changes |
| `timestamp` | `timestamptz` | always store the moment in UTC with the zone, like drive |
| enums in lower case as Postgres ENUM types | `varchar` + `CHECK`, UPPER_CASE | same as ecommerce/drive, maps directly with `@Enumerated(EnumType.STRING)`, and adding a value is a simple migration |

## A3. The rules of the design

**1. Who owns what (authorization = the hard part of this project).**
Every request must answer "is this user allowed to touch this row?". Spring Security only knows the role.
The ownership checks are yours, in the services:
- a candidate sees only **their** applications, CVs and attempts;
- an employer sees only jobs, tests and applications of **their company** (`job.company_id = member.company_id`);
- a candidate **never** sees `question_option.is_correct`, `application_note`, or other candidates.

Return **404** (not 403) when a row belongs to someone else: you don't tell them it exists.

**2. Status = state machine.** Like erp: one method per transition (`shortlist()`, `reject(reason)`, `withdraw()`...), each checks the current status first and throws a 409 if it's wrong. Allowed moves for an application:

| from | allowed to |
|---|---|
| SUBMITTED | SHORTLISTED, REJECTED, WITHDRAWN |
| SHORTLISTED | ASSESSMENT (only if the job has a test), INTERVIEW, REJECTED, WITHDRAWN |
| ASSESSMENT | INTERVIEW, REJECTED, WITHDRAWN |
| INTERVIEW | OFFER, REJECTED, WITHDRAWN |
| OFFER | HIRED, REJECTED, WITHDRAWN |
| HIRED, REJECTED, WITHDRAWN | nothing |

Put this table in a Java `enum` (`ApplicationStatus.canMoveTo(next)`), not in `if`s spread everywhere.
Every move inserts one row in `application_status_history` **and** one `notification` for the candidate, in the same `@Transactional`.

Jobs too: DRAFT → PUBLISHED → CLOSED → ARCHIVED. You can only apply to a PUBLISHED job whose `closes_at` is null or in the future.

**3. Apply once.** `UNIQUE (job_id, candidate_id)`. The service checks it first for a nice message, and if two clicks arrive at the same time the database refuses the second → catch `DataIntegrityViolationException` → 409.

**4. Snapshots.** The application keeps `cv_file_id` (the file sent), the attempt keeps `max_score` (copied when it starts). If the employer edits the test next week, old attempts don't change. Same idea as `order_item` prices in ecommerce.

**5. The assessment timer lives on the server.** On start: `deadline_at = now + duration`. On every answer and on submit: if `now > deadline_at` → refuse (and set EXPIRED). Never trust a timer sent by the browser.
A scheduled job (`@Scheduled`) marks old IN_PROGRESS attempts as EXPIRED (partial index `idx_attempt_open` makes that query cheap).

**6. Grading.**
- SINGLE/MULTIPLE_CHOICE: full points only if the ticked options are **exactly** the correct ones (set equality), else 0. Computed on submit → `auto_score`.
- TEXT/CODING: `points_awarded` given by a recruiter, 0..question points. When every manual question is graded: `manual_score`, `total_score = auto + manual`, `passed = total ≥ max × pass_percent / 100`, status GRADED.
- A test with only choice questions goes straight to GRADED on submit.
- Scores are `numeric` → `BigDecimal`, like money in erp.

**7. AI scoring is asynchronous.** Applying must answer in milliseconds, the AI call takes seconds and can fail.
So: apply saves the row with `ai_status = PENDING`, and a background worker (same as drive's extraction job) picks PENDING rows, reads `cv_document.extracted_text` + the job description and skills, calls the model, and writes `ai_score`, `ai_breakdown` (jsonb), `ai_status = DONE` (or FAILED after a few tries).
The recruiter's list sorts by `ai_score DESC NULLS LAST`. The AI only **ranks**, it never rejects: a human makes every status change.

**8. Files.** Same as drive: bytes on disk under a random `storage_key`, metadata in `stored_file`. Check the content type (PDF / DOCX only for CVs, images for photo/logo) and the size. Download goes through a controller that checks rule 1 (the candidate, or a recruiter of a company they applied to).

**9. Optimistic locks.** `lock_version` (`@Version`) on job, application, assessment, attempt, interview. Two recruiters moving the same application at the same time: the second gets 409 "someone changed it, reload".

## A4. The database guards the rules too

The Java service checks and returns nice messages; the database checks again so a bug can never save bad data. Each of these was tested (they fail as they should):

- `email = lower(email)` and `skill.name = lower(trim(name))`
- `salary_max >= salary_min`
- a job not in DRAFT must have `published_at`
- one application per (job, candidate)
- one default CV per candidate (partial unique index `WHERE is_default`)
- VIDEO interview needs `provider` + `meeting_url`, ONSITE needs `location`, `rating` only when COMPLETED
- `ai_status = DONE` needs `ai_score` + `ai_scored_at`, score between 0 and 100
- attempt: `deadline_at > started_at`, `total_score` between 0 and `max_score`, GRADED needs `total_score` + `passed`
- a job with applications can't be deleted (FK RESTRICT) → archive it

## A5. Table by table, in one sentence

| Table | Why it exists |
|---|---|
| users | email + password + role, nothing else |
| refresh_token | same as drive: long-lived login, stored hashed |
| stored_file | metadata of every upload |
| company | the employer's public page |
| company_member | which user recruits for which company (PK = user, so one company each) |
| candidate_profile | the candidate's public info, 1-1 with users |
| education / experience / certification | the CV in structured form, lists under the profile |
| skill | shared list of skills, lower-case |
| candidate_skill / job_skill | who knows what / what a job needs (composite PK) |
| cv_document | the candidate's CV files, one marked default, with the extracted text |
| job_category | fixed list for filters |
| job | the offer |
| saved_job | candidate bookmarks |
| application | one candidate on one job: status + AI score |
| application_status_history | timeline of the application, insert-only |
| application_note | private recruiter comments |
| assessment / assessment_question / question_option | the test built by the employer |
| assessment_attempt / attempt_answer / attempt_answer_option | one candidate taking it |
| interview | a meeting planned for an application |
| notification | "your application moved", "you have an interview" |

---

# Part B: create the project and the tables

## B1. Generate the project

On https://start.spring.io:

| Field | Value |
|---|---|
| Project | Maven |
| Language | Java |
| Spring Boot | same version as drive (4.2.x) |
| Group | `com.recruit` |
| Artifact | `recruit` |
| Packaging | Jar |
| Java | 21 |

Your 6 dependencies:
**Spring Web, Spring Data JPA, Validation, Spring Security, Flyway Migration, PostgreSQL Driver.**

Then add by hand in `pom.xml` what drive also has (copy the blocks from `drive/drive/pom.xml`):
- `lombok` (optional) if you want it, like drive;
- `spring-boot-starter-security-oauth2-resource-server`: the JWT decoding you use in drive's security config;
- `flyway-database-postgresql` (Flyway needs it for Postgres 17):

```xml
<dependency>
    <groupId>org.flywaydb</groupId>
    <artifactId>flyway-database-postgresql</artifactId>
</dependency>
```

Later stages add `pdfbox` (stage 3, copy from drive) and nothing else.

Unzip it into `C:\Users\achraf\Desktop\springboot\recruit\` so you get `recruit\recruit\pom.xml` (like `drive\drive`). Then move this `docs` folder into `recruit\recruit\docs`.

## B2. The database container

`compose.yaml` at the root of the project. Port **5435** (ecommerce 5432, drive 5433, erp 5434):

```yaml
services:
  db:
    image: postgres:17
    environment:
      POSTGRES_DB: recruit
      POSTGRES_USER: recruit
      POSTGRES_PASSWORD: recruit
    ports:
      - "5435:5432"
    volumes:
      - db-data:/var/lib/postgresql/data
volumes:
  db-data:
```

```powershell
docker compose up -d
```

## B3. application.properties

```properties
spring.application.name=recruit
spring.datasource.url=jdbc:postgresql://localhost:5435/recruit
spring.datasource.username=recruit
spring.datasource.password=recruit
# Flyway creates the tables, Hibernate only checks that your entities match them
spring.jpa.hibernate.ddl-auto=validate
spring.jpa.open-in-view=false
spring.jpa.properties.hibernate.default_batch_fetch_size=50
spring.config.import=optional:file:.env[.properties]
app.jwt.secret=${JWT_SECRET}
app.jwt.access-token-minutes=15
app.refresh-token-days=30
# uploads
app.storage.root=./data/storage
spring.servlet.multipart.max-file-size=10MB
spring.servlet.multipart.max-request-size=11MB
```

Create `.env` with `JWT_SECRET=` + a long random string (same as drive), and add `.env` and `data/` to `.gitignore`.

> Until you copy the security part from drive, Spring Security locks every endpoint. That's fine: in part B we only want the tables.

## B4. The migrations

Folder: `src/main/resources/db/migration/`. One file per block below, **exact file name**, paste the SQL.
The order matters: a table must exist before another one points to it (that's why `assessment` comes before `job`).
All 14 were run on Postgres 17 and tested with a full scenario (company → job → apply → test → interview).

### V1__create_users.sql

```sql
CREATE TABLE users (
    id            bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    email         varchar(255) NOT NULL UNIQUE CHECK (email = lower(email)),
    password_hash varchar(255) NOT NULL,
    role          varchar(20)  NOT NULL DEFAULT 'CANDIDATE'
        CHECK (role IN ('CANDIDATE', 'EMPLOYER', 'ADMIN')),
    active        boolean      NOT NULL DEFAULT true,   -- admin can block an account
    last_login_at timestamptz,
    created_at    timestamptz  NOT NULL DEFAULT now(),
    updated_at    timestamptz
);
```

### V2__create_refresh_token.sql

```sql
CREATE TABLE refresh_token (
    id         bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id    bigint       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    token_hash varchar(64)  NOT NULL UNIQUE,   -- SHA-256 of the token, never the token itself
    expires_at timestamptz  NOT NULL,
    revoked_at timestamptz,
    created_at timestamptz  NOT NULL DEFAULT now()
);

CREATE INDEX idx_refresh_token_user ON refresh_token (user_id);
```

### V3__create_stored_file.sql

```sql
-- every uploaded file (CV, photo, logo): the bytes are on disk, this row says where
CREATE TABLE stored_file (
    id            bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    owner_id      bigint       NOT NULL REFERENCES users (id) ON DELETE RESTRICT,
    storage_key   varchar(255) NOT NULL UNIQUE,   -- random name on disk, never the user's file name
    original_name varchar(255) NOT NULL,
    content_type  varchar(100) NOT NULL,
    size_bytes    bigint       NOT NULL CHECK (size_bytes > 0),
    created_at    timestamptz  NOT NULL DEFAULT now()
);

CREATE INDEX idx_stored_file_owner ON stored_file (owner_id);
```

### V4__create_company.sql

```sql
CREATE TABLE company (
    id           bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name         varchar(150) NOT NULL,
    slug         varchar(160) NOT NULL UNIQUE CHECK (slug ~ '^[a-z0-9]+(-[a-z0-9]+)*$'),
    industry     varchar(100),
    size_range   varchar(20) CHECK (size_range IN ('1-10', '11-50', '51-200', '201-1000', '1000+')),
    website      varchar(255),
    address      varchar(255),
    about        text,
    logo_file_id bigint       REFERENCES stored_file (id) ON DELETE SET NULL,
    verified     boolean      NOT NULL DEFAULT false,   -- set by an admin
    created_at   timestamptz  NOT NULL DEFAULT now(),
    updated_at   timestamptz
);

-- which employer works for which company. user_id is the PK: one company per employer
CREATE TABLE company_member (
    user_id     bigint      PRIMARY KEY REFERENCES users (id) ON DELETE CASCADE,
    company_id  bigint      NOT NULL REFERENCES company (id) ON DELETE CASCADE,
    member_role varchar(20) NOT NULL DEFAULT 'RECRUITER' CHECK (member_role IN ('OWNER', 'RECRUITER')),
    job_title   varchar(100),
    joined_at   timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX idx_company_member_company ON company_member (company_id);
```

### V5__create_candidate_profile.sql

```sql
-- 1-1 with users: the PK is also the FK (@MapsId in JPA)
CREATE TABLE candidate_profile (
    user_id       bigint       PRIMARY KEY REFERENCES users (id) ON DELETE CASCADE,
    full_name     varchar(150) NOT NULL,
    headline      varchar(200),                 -- "Java developer, 3 years"
    birthdate     date CHECK (birthdate > '1900-01-01'),
    location      varchar(150),
    phone         varchar(30),
    bio           text,
    photo_file_id bigint       REFERENCES stored_file (id) ON DELETE SET NULL,
    open_to_work  boolean      NOT NULL DEFAULT true,
    updated_at    timestamptz
);

CREATE TABLE education (
    id             bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    candidate_id   bigint       NOT NULL REFERENCES candidate_profile (user_id) ON DELETE CASCADE,
    degree         varchar(150) NOT NULL,
    field_of_study varchar(150),
    institution    varchar(150) NOT NULL,
    start_date     date,
    end_date       date,                          -- null = still studying
    CONSTRAINT chk_education_dates CHECK (end_date IS NULL OR start_date IS NULL OR end_date >= start_date)
);

CREATE TABLE experience (
    id           bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    candidate_id bigint       NOT NULL REFERENCES candidate_profile (user_id) ON DELETE CASCADE,
    job_title    varchar(150) NOT NULL,
    company_name varchar(150) NOT NULL,
    start_date   date         NOT NULL,
    end_date     date,                            -- null = current job
    description  text,
    CONSTRAINT chk_experience_dates CHECK (end_date IS NULL OR end_date >= start_date)
);

CREATE TABLE certification (
    id              bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    candidate_id    bigint       NOT NULL REFERENCES candidate_profile (user_id) ON DELETE CASCADE,
    name            varchar(150) NOT NULL,
    issuer          varchar(150) NOT NULL,
    issue_date      date,
    expiration_date date,
    credential_url  varchar(255),
    CONSTRAINT chk_certification_dates CHECK (expiration_date IS NULL OR issue_date IS NULL OR expiration_date >= issue_date)
);

CREATE INDEX idx_education_candidate     ON education (candidate_id);
CREATE INDEX idx_experience_candidate    ON experience (candidate_id);
CREATE INDEX idx_certification_candidate ON certification (candidate_id);
```

### V6__create_skill.sql

```sql
-- shared list, so "Java" on a CV and "Java" on a job are the same row (needed for matching)
CREATE TABLE skill (
    id   bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name varchar(60) NOT NULL UNIQUE CHECK (name = lower(trim(name)))
);

CREATE TABLE candidate_skill (
    candidate_id bigint   NOT NULL REFERENCES candidate_profile (user_id) ON DELETE CASCADE,
    skill_id     bigint   NOT NULL REFERENCES skill (id) ON DELETE CASCADE,
    level        smallint NOT NULL DEFAULT 3 CHECK (level BETWEEN 1 AND 5),
    PRIMARY KEY (candidate_id, skill_id)
);

CREATE INDEX idx_candidate_skill_skill ON candidate_skill (skill_id);
```

### V7__create_cv_document.sql

```sql
-- a candidate can keep several CVs (EN, FR...) and pick one when applying
CREATE TABLE cv_document (
    id             bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    candidate_id   bigint       NOT NULL REFERENCES candidate_profile (user_id) ON DELETE CASCADE,
    file_id        bigint       NOT NULL UNIQUE REFERENCES stored_file (id) ON DELETE RESTRICT,
    label          varchar(100) NOT NULL,          -- "CV English"
    is_default     boolean      NOT NULL DEFAULT false,
    extracted_text text,                           -- filled by PDFBox, read by the AI scoring
    created_at     timestamptz  NOT NULL DEFAULT now()
);

CREATE INDEX idx_cv_document_candidate ON cv_document (candidate_id);

-- at most one default CV per candidate
CREATE UNIQUE INDEX uq_cv_document_default ON cv_document (candidate_id) WHERE is_default;
```

### V8__create_assessment.sql

```sql
-- "assessment" and not "test": a Java class called Test clashes with JUnit's @Test
CREATE TABLE assessment (
    id               bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    company_id       bigint       NOT NULL REFERENCES company (id) ON DELETE CASCADE,
    created_by       bigint       REFERENCES users (id) ON DELETE SET NULL,
    title            varchar(200) NOT NULL,
    instructions     text,
    duration_minutes int          NOT NULL CHECK (duration_minutes BETWEEN 5 AND 480),
    pass_percent     numeric(5,2) NOT NULL DEFAULT 50 CHECK (pass_percent BETWEEN 0 AND 100),
    archived         boolean      NOT NULL DEFAULT false,
    lock_version     int          NOT NULL DEFAULT 0,
    created_at       timestamptz  NOT NULL DEFAULT now(),
    updated_at       timestamptz
);

CREATE TABLE assessment_question (
    id            bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    assessment_id bigint       NOT NULL REFERENCES assessment (id) ON DELETE CASCADE,
    position      int          NOT NULL CHECK (position > 0),
    type          varchar(20)  NOT NULL CHECK (type IN ('SINGLE_CHOICE', 'MULTIPLE_CHOICE', 'TEXT', 'CODING')),
    prompt        text         NOT NULL,
    points        numeric(6,2) NOT NULL DEFAULT 1 CHECK (points > 0),
    code_language varchar(30),                      -- only for CODING: java, python...
    starter_code  text,
    CONSTRAINT uq_question_position UNIQUE (assessment_id, position) DEFERRABLE INITIALLY DEFERRED,
    CONSTRAINT chk_question_code CHECK (type = 'CODING' OR (code_language IS NULL AND starter_code IS NULL))
);

-- the choices of a SINGLE_CHOICE / MULTIPLE_CHOICE question
CREATE TABLE question_option (
    id          bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    question_id bigint       NOT NULL REFERENCES assessment_question (id) ON DELETE CASCADE,
    position    int          NOT NULL CHECK (position > 0),
    label       varchar(500) NOT NULL,
    is_correct  boolean      NOT NULL DEFAULT false,
    CONSTRAINT uq_option_position UNIQUE (question_id, position) DEFERRABLE INITIALLY DEFERRED
);

CREATE INDEX idx_assessment_company ON assessment (company_id, archived);
```

### V9__create_job.sql

```sql
CREATE TABLE job_category (
    id   bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name varchar(100) NOT NULL UNIQUE,
    slug varchar(110) NOT NULL UNIQUE
);

CREATE TABLE job (
    id               bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    company_id       bigint       NOT NULL REFERENCES company (id) ON DELETE CASCADE,
    created_by       bigint       REFERENCES users (id) ON DELETE SET NULL,
    category_id      bigint       REFERENCES job_category (id) ON DELETE SET NULL,
    assessment_id    bigint       REFERENCES assessment (id) ON DELETE SET NULL,  -- optional test for this job
    title            varchar(200) NOT NULL,
    description      text         NOT NULL,
    location         varchar(150),
    work_mode        varchar(10)  NOT NULL DEFAULT 'ONSITE' CHECK (work_mode IN ('ONSITE', 'HYBRID', 'REMOTE')),
    contract_type    varchar(20)  NOT NULL CHECK (contract_type IN ('FULL_TIME', 'PART_TIME', 'CONTRACT', 'INTERNSHIP')),
    experience_level varchar(10)  CHECK (experience_level IN ('JUNIOR', 'MID', 'SENIOR', 'LEAD')),
    salary_min       int CHECK (salary_min >= 0),
    salary_max       int,
    currency         char(3)      NOT NULL DEFAULT 'TND',
    status           varchar(20)  NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'PUBLISHED', 'CLOSED', 'ARCHIVED')),
    published_at     timestamptz,
    closes_at        timestamptz,                    -- deadline to apply, optional
    lock_version     int          NOT NULL DEFAULT 0,
    created_at       timestamptz  NOT NULL DEFAULT now(),
    updated_at       timestamptz,
    CONSTRAINT chk_job_salary    CHECK (salary_max IS NULL OR salary_min IS NULL OR salary_max >= salary_min),
    CONSTRAINT chk_job_published CHECK (status = 'DRAFT' OR published_at IS NOT NULL)
);

CREATE TABLE job_skill (
    job_id   bigint  NOT NULL REFERENCES job (id) ON DELETE CASCADE,
    skill_id bigint  NOT NULL REFERENCES skill (id) ON DELETE CASCADE,
    required boolean NOT NULL DEFAULT true,          -- false = nice to have
    PRIMARY KEY (job_id, skill_id)
);

CREATE INDEX idx_job_public    ON job (status, published_at DESC);   -- public list, newest first
CREATE INDEX idx_job_company   ON job (company_id, status);
CREATE INDEX idx_job_category  ON job (category_id);
CREATE INDEX idx_job_skill_skill ON job_skill (skill_id);

-- candidates bookmark jobs
CREATE TABLE saved_job (
    candidate_id bigint      NOT NULL REFERENCES candidate_profile (user_id) ON DELETE CASCADE,
    job_id       bigint      NOT NULL REFERENCES job (id) ON DELETE CASCADE,
    created_at   timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (candidate_id, job_id)
);
```

### V10__create_application.sql

```sql
CREATE TABLE application (
    id           bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    job_id       bigint       NOT NULL REFERENCES job (id) ON DELETE RESTRICT,
    candidate_id bigint       NOT NULL REFERENCES candidate_profile (user_id) ON DELETE CASCADE,
    -- the exact file sent: points to stored_file, so deleting the cv_document later doesn't change it
    cv_file_id   bigint       NOT NULL REFERENCES stored_file (id) ON DELETE RESTRICT,
    cover_letter text,
    status       varchar(20)  NOT NULL DEFAULT 'SUBMITTED' CHECK (status IN (
                     'SUBMITTED', 'SHORTLISTED', 'ASSESSMENT', 'INTERVIEW', 'OFFER',
                     'HIRED', 'REJECTED', 'WITHDRAWN')),
    ai_status    varchar(10)  NOT NULL DEFAULT 'PENDING' CHECK (ai_status IN ('PENDING', 'DONE', 'FAILED', 'SKIPPED')),
    ai_score     numeric(5,2) CHECK (ai_score BETWEEN 0 AND 100),
    ai_breakdown jsonb,                              -- {"skills": 80, "experience": 60, "summary": "..."}
    ai_scored_at timestamptz,
    lock_version int          NOT NULL DEFAULT 0,
    created_at   timestamptz  NOT NULL DEFAULT now(),
    updated_at   timestamptz,
    CONSTRAINT uq_application_job_candidate UNIQUE (job_id, candidate_id),   -- apply once per job
    CONSTRAINT chk_application_ai CHECK (ai_status <> 'DONE' OR (ai_score IS NOT NULL AND ai_scored_at IS NOT NULL))
);

CREATE INDEX idx_application_candidate ON application (candidate_id, created_at DESC);
CREATE INDEX idx_application_job       ON application (job_id, status, ai_score DESC);
CREATE INDEX idx_application_ai_todo   ON application (id) WHERE ai_status = 'PENDING';   -- the AI worker's queue

-- every status change, insert-only: gives the timeline of an application
CREATE TABLE application_status_history (
    id             bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    application_id bigint      NOT NULL REFERENCES application (id) ON DELETE CASCADE,
    from_status    varchar(20),                      -- null for the first row (SUBMITTED)
    to_status      varchar(20) NOT NULL,
    changed_by     bigint      REFERENCES users (id) ON DELETE SET NULL,
    note           text,                             -- reason, shown to the candidate
    created_at     timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX idx_app_history_application ON application_status_history (application_id, id);

-- private notes of the recruiters, the candidate never sees them
CREATE TABLE application_note (
    id             bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    application_id bigint      NOT NULL REFERENCES application (id) ON DELETE CASCADE,
    author_id      bigint      REFERENCES users (id) ON DELETE SET NULL,
    body           text        NOT NULL CHECK (length(trim(body)) > 0),
    created_at     timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX idx_application_note_application ON application_note (application_id, id);
```

### V11__create_assessment_attempt.sql

```sql
-- one try of the job's assessment, by one application
CREATE TABLE assessment_attempt (
    id             bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    application_id bigint       NOT NULL UNIQUE REFERENCES application (id) ON DELETE CASCADE,
    assessment_id  bigint       NOT NULL REFERENCES assessment (id) ON DELETE RESTRICT,
    status         varchar(20)  NOT NULL DEFAULT 'IN_PROGRESS'
        CHECK (status IN ('IN_PROGRESS', 'SUBMITTED', 'GRADED', 'EXPIRED')),
    started_at     timestamptz  NOT NULL DEFAULT now(),
    deadline_at    timestamptz  NOT NULL,            -- started_at + duration: the timer lives on the server
    submitted_at   timestamptz,
    max_score      numeric(7,2) NOT NULL CHECK (max_score > 0),   -- sum of the points, copied at start
    auto_score     numeric(7,2),                     -- choice questions, computed on submit
    manual_score   numeric(7,2),                     -- text/coding, given by the recruiter
    total_score    numeric(7,2),
    passed         boolean,
    graded_by      bigint       REFERENCES users (id) ON DELETE SET NULL,
    graded_at      timestamptz,
    lock_version   int          NOT NULL DEFAULT 0,
    CONSTRAINT chk_attempt_deadline  CHECK (deadline_at > started_at),
    CONSTRAINT chk_attempt_submitted CHECK (status = 'IN_PROGRESS' OR status = 'EXPIRED' OR submitted_at IS NOT NULL),
    CONSTRAINT chk_attempt_graded    CHECK (status <> 'GRADED' OR (total_score IS NOT NULL AND passed IS NOT NULL)),
    CONSTRAINT chk_attempt_total     CHECK (total_score IS NULL OR total_score BETWEEN 0 AND max_score)
);

CREATE INDEX idx_attempt_assessment ON assessment_attempt (assessment_id);
CREATE INDEX idx_attempt_open       ON assessment_attempt (deadline_at) WHERE status = 'IN_PROGRESS';  -- expiry job

CREATE TABLE attempt_answer (
    id             bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    attempt_id     bigint       NOT NULL REFERENCES assessment_attempt (id) ON DELETE CASCADE,
    question_id    bigint       NOT NULL REFERENCES assessment_question (id) ON DELETE RESTRICT,
    text_answer    text,                             -- TEXT and CODING
    points_awarded numeric(6,2) CHECK (points_awarded >= 0),
    answered_at    timestamptz  NOT NULL DEFAULT now(),
    CONSTRAINT uq_answer_question UNIQUE (attempt_id, question_id)
);

-- the options ticked for a choice question
CREATE TABLE attempt_answer_option (
    answer_id bigint NOT NULL REFERENCES attempt_answer (id) ON DELETE CASCADE,
    option_id bigint NOT NULL REFERENCES question_option (id) ON DELETE RESTRICT,
    PRIMARY KEY (answer_id, option_id)
);
```

### V12__create_interview.sql

```sql
CREATE TABLE interview (
    id                bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    application_id    bigint       NOT NULL REFERENCES application (id) ON DELETE CASCADE,
    scheduled_by      bigint       REFERENCES users (id) ON DELETE SET NULL,
    interviewer_id    bigint       REFERENCES users (id) ON DELETE SET NULL,
    scheduled_at      timestamptz  NOT NULL,
    duration_minutes  int          NOT NULL DEFAULT 45 CHECK (duration_minutes BETWEEN 10 AND 480),
    mode              varchar(10)  NOT NULL CHECK (mode IN ('VIDEO', 'PHONE', 'ONSITE')),
    provider          varchar(20)  CHECK (provider IN ('GOOGLE_MEET', 'ZOOM', 'TEAMS', 'OTHER')),
    meeting_url       varchar(500),
    location          varchar(255),
    external_event_id varchar(255),                  -- id in Google Calendar / Zoom, once you call their API
    status            varchar(20)  NOT NULL DEFAULT 'SCHEDULED'
        CHECK (status IN ('SCHEDULED', 'COMPLETED', 'CANCELLED', 'NO_SHOW')),
    feedback          text,
    rating            smallint CHECK (rating BETWEEN 1 AND 5),
    lock_version      int          NOT NULL DEFAULT 0,
    created_at        timestamptz  NOT NULL DEFAULT now(),
    updated_at        timestamptz,
    CONSTRAINT chk_interview_video  CHECK (mode <> 'VIDEO'  OR (provider IS NOT NULL AND meeting_url IS NOT NULL)),
    CONSTRAINT chk_interview_onsite CHECK (mode <> 'ONSITE' OR location IS NOT NULL),
    CONSTRAINT chk_interview_rating CHECK (rating IS NULL OR status = 'COMPLETED')
);

CREATE INDEX idx_interview_application ON interview (application_id);
CREATE INDEX idx_interview_interviewer ON interview (interviewer_id, scheduled_at);   -- "my agenda" + overlap check
```

### V13__create_notification.sql

```sql
CREATE TABLE notification (
    id         bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id    bigint       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    type       varchar(40)  NOT NULL CHECK (type IN (
                   'APPLICATION_RECEIVED', 'APPLICATION_STATUS_CHANGED',
                   'ASSESSMENT_ASSIGNED', 'ASSESSMENT_SUBMITTED',
                   'INTERVIEW_SCHEDULED', 'INTERVIEW_CANCELLED')),
    title      varchar(200) NOT NULL,
    link       varchar(255),                          -- front-end path, e.g. /applications/42
    read_at    timestamptz,
    created_at timestamptz  NOT NULL DEFAULT now()
);

CREATE INDEX idx_notification_user   ON notification (user_id, id DESC);
CREATE INDEX idx_notification_unread ON notification (user_id) WHERE read_at IS NULL;
```

### V14__seed_reference_data.sql

```sql
INSERT INTO job_category (name, slug) VALUES
    ('Software development', 'software-development'),
    ('Data & AI',            'data-ai'),
    ('Design',               'design'),
    ('Marketing',            'marketing'),
    ('Sales',                'sales'),
    ('Finance',              'finance'),
    ('Human resources',      'human-resources'),
    ('Customer support',     'customer-support');

INSERT INTO skill (name) VALUES
    ('java'), ('spring boot'), ('sql'), ('postgresql'), ('docker'), ('angular'), ('react'),
    ('typescript'), ('python'), ('git'), ('rest api'), ('english'), ('french');
```


Start the app once: Flyway runs V1..V14, then Hibernate fails on `validate` only if you already wrote entities. Check in the database:

```powershell
docker compose exec db psql -U recruit -d recruit -c "\dt"
```

You should see 27 tables + `flyway_schema_history`.

> Rule from drive: **never edit a migration that already ran**. A change = a new file `V15__...sql`. Ask me and I give you the SQL.

## B5. Play the pipeline by hand before coding (20 minutes, worth it)

Open `psql` (`docker compose exec db psql -U recruit -d recruit`) and do it in SQL first, so you know exactly what your services will have to do:

1. Insert an employer user, a company `acme`, and the `company_member` row (OWNER).
2. Insert a candidate user and their `candidate_profile`.
3. Insert a `stored_file` + `cv_document` (default) for the candidate.
4. Insert an assessment with 2 questions (one SINGLE_CHOICE with 2 options, one TEXT).
5. Insert a job PUBLISHED with that assessment. Try with `status = 'PUBLISHED'` and no `published_at`: what happens?
6. Apply (application + first history row SUBMITTED). Apply a second time: which constraint stops you?
7. Move it to SHORTLISTED then ASSESSMENT: one `UPDATE application` + one history row each time.
8. Start the attempt (`deadline_at = now() + interval '30 minutes'`, `max_score` = sum of points), answer, then grade it.
9. Schedule a VIDEO interview without `meeting_url`: what happens?
10. Write the query the recruiter screen needs: applications of job 1 with candidate name, status and AI score, best first, nulls last.

Questions (answer them before stage 5):
1. Why does `application` point to `stored_file` and not to `cv_document`?
2. Why is the timer `deadline_at` stored, instead of computing it from `started_at` in the browser?
3. A recruiter of company B calls `GET /api/applications/7`, which belongs to company A. 403 or 404? Why?
4. Why does the AI scoring not run inside the `apply()` transaction?

---

# Part C: build stages

Same as drive: one stage at a time, show me when a stage works and I review it. Package by feature: `com.recruit.recruit.<feature>`.

### Stage 1: common + auth (copy from drive)
- `common/entity`: `BaseEntity` (id + createdAt) and `BaseUpdatedAtEntity` (+ updatedAt), same as drive.
- `common/exception`: `NotFoundException` (404), `BusinessException` (409, "wrong status"), `GlobalExceptionHandler` (also `DataIntegrityViolationException` → 409 and `ObjectOptimisticLockingFailureException` → 409 "someone changed it, reload").
- `auth` + `user`: copy drive's JWT + refresh token. Put the role in the JWT, protect with `@PreAuthorize("hasRole('EMPLOYER')")`.
- Two register endpoints, each one `@Transactional`:
  - `POST /api/auth/register/candidate` {email, password, fullName} → users + candidate_profile.
  - `POST /api/auth/register/employer` {email, password, companyName} → users + company (slug from the name, add `-2` if taken) + company_member OWNER.
- A small `CurrentUser` helper: user id + role from the JWT, and for an employer their `companyId` (one query on company_member). You'll use it in every service for rule A3.1.
- Blocked user (`active = false`) can't log in or refresh.
- ✅ Done when: both registrations work, login returns the role, a CANDIDATE gets 403 on an EMPLOYER endpoint.

### Stage 2: candidate profile
- `CandidateProfile` with `@MapsId` + `@OneToOne` to `User` (first time you see a shared PK: the profile has no id of its own).
- `GET/PUT /api/me/profile`, then CRUD for education, experience, certification under `/api/me/...` (always the logged-in candidate, never an id from the URL for the owner).
- Skills: `PUT /api/me/skills` [{name, level}]: lower-case + trim the name, find or create the `skill`, replace the candidate's list. `CandidateSkill` needs an `@EmbeddedId` (composite PK).
- Public read for recruiters: `GET /api/candidates/{id}` (only if that candidate applied to one of their company's jobs, else 404).
- ✅ Done when: the profile JSON shows the lists, and a wrong end date (before start) returns 400 from validation, not 500 from the DB.

### Stage 3: files + CVs (copy storage from drive)
- `StorageService` from drive (random key, write to `app.storage.root`), `stored_file` entity.
- `POST /api/me/cvs` (multipart + label): PDF or DOCX only, max 10 MB → stored_file + cv_document. First CV becomes default.
- `PUT /api/me/cvs/{id}/default`: unset the old default **then** set the new one, same transaction (the partial unique index forbids two).
- Extract the text with PDFBox (like drive) into `extracted_text`. Synchronous is fine for a CV.
- `GET /api/files/{id}`: stream the file, with the access check of A3.8.
- Photo and company logo use the same `stored_file` (images only, 2 MB).
- ✅ Done when: upload 2 CVs, switch the default, and an employer of another company gets 404 on the file.

### Stage 4: companies + jobs
- Company: `GET /api/companies/{slug}` public, `PUT /api/my-company` (OWNER only), add a recruiter by email (`company_member` RECRUITER).
- Job CRUD for the employer, always filtered by their `companyId`. Transitions `publish()` (sets `published_at`), `close()`, `archive()`. Edit content only in DRAFT or PUBLISHED.
- Job skills: same "find or create" as stage 2.
- Public search `GET /api/jobs`: only PUBLISHED and not past `closes_at`, filters `q` (title/description, `ILIKE`), category, contract, work mode, location, salary min, skill. Use a JPA `Specification` + `Pageable` (you did Pageable in the learning labs).
- `POST/DELETE /api/me/saved-jobs/{jobId}`, `GET /api/me/saved-jobs`.
- ✅ Done when: a DRAFT job never shows in the public search, and filters combine (`?contract=FULL_TIME&skill=java&page=0&size=10`).

### Stage 5: applications (the heart)
- `POST /api/jobs/{id}/apply` {cvDocumentId?, coverLetter}: job must be PUBLISHED and open, CV must belong to the candidate (default CV if none given), unique per job. Inserts application (SUBMITTED, ai_status PENDING) + history row + notification APPLICATION_RECEIVED to the company's members.
- `ApplicationStatus` enum with `canMoveTo()` (table A3.2). One service method `changeStatus(appId, newStatus, note)` for the recruiter, `withdraw()` for the candidate. Each: check ownership (A3.1), check the move, update, history row, notification. ASSESSMENT is refused if the job has no assessment.
- Candidate: `GET /api/me/applications` (paged, with job title + company + status) and `GET /api/me/applications/{id}` with the timeline (history), **without** notes or AI breakdown.
- Recruiter: `GET /api/jobs/{id}/applications?status=` sorted by `ai_score DESC NULLS LAST`, `GET /api/applications/{id}` with the candidate profile, history, notes. `POST /api/applications/{id}/notes`.
- Use a DTO projection or `JOIN FETCH` for the lists: check the SQL log, no N+1 (same lesson as drive).
- ✅ Done when: apply twice → 409, SUBMITTED → HIRED directly → 409, the candidate's timeline shows each move with its date.

### Stage 6: assessment builder (employer)
- CRUD assessment + questions + options under `/api/assessments`, only for the employer's company.
- Validation in the service: SINGLE_CHOICE has ≥ 2 options and exactly 1 correct; MULTIPLE_CHOICE ≥ 2 options and ≥ 1 correct; TEXT/CODING have no options.
- Reorder questions: `PUT /api/assessments/{id}/order` [questionIds]. The unique `(assessment_id, position)` is `DEFERRABLE INITIALLY DEFERRED`, so swapping positions inside one transaction works (it's checked at commit, not row by row).
- Once an attempt exists for an assessment, editing questions is refused (409): make a copy instead (`POST /api/assessments/{id}/duplicate`).
- Attach to a job: `job.assessment_id`.
- ✅ Done when: a SINGLE_CHOICE with 2 correct options is refused, and you can't delete an option of a test someone already took.

### Stage 7: taking the assessment (candidate)
- When an application moves to ASSESSMENT: notification ASSESSMENT_ASSIGNED.
- `POST /api/me/applications/{id}/attempt`: only in status ASSESSMENT, only once (unique application_id). Sets `deadline_at`, copies `max_score`. Returns the questions **with a candidate DTO without `is_correct`**.
- `PUT /api/attempts/{id}/answers/{questionId}` (save as you go): refused after `deadline_at`. `POST /api/attempts/{id}/submit`: auto-grade the choice questions (A3.6), status SUBMITTED, or GRADED if there's nothing manual. Notification ASSESSMENT_SUBMITTED to the recruiters.
- Recruiter: `GET /api/attempts/{id}` with answers + correct options, `PUT /api/attempts/{id}/answers/{questionId}/grade` {points}, last one sets GRADED + `passed`.
- `@Scheduled` every minute: IN_PROGRESS attempts past `deadline_at` → submit what was answered (or EXPIRED if nothing).
- ✅ Done when: an answer sent 1 second after the deadline is refused, and the candidate's JSON never contains `isCorrect`.

### Stage 8: interviews
- `POST /api/applications/{id}/interviews` (status must be ASSESSMENT or INTERVIEW; moves it to INTERVIEW if it wasn't). For now the recruiter pastes the Meet/Zoom link.
- Overlap check for the interviewer: refuse if another SCHEDULED interview of the same interviewer overlaps `[scheduled_at, scheduled_at + duration)`.
- `cancel()`, `complete(feedback, rating)`, `noShow()`. Notifications INTERVIEW_SCHEDULED / CANCELLED.
- `GET /api/me/interviews` for both roles: the candidate's upcoming ones, or the recruiter's agenda.
- ✅ Done when: two interviews at 10:00 and 10:30 (45 min) for the same interviewer → the second is refused.

### Stage 9: AI scoring (async)
- `AiScoringWorker` with `@Scheduled(fixedDelay = 10s)`, same pattern as drive's extraction job: take a few PENDING applications, score them one by one, each in its own transaction.
- The prompt gets: job title, description, required / nice-to-have skills, the CV `extracted_text` and the candidate's skills. Ask for **JSON only**: `{"score": 0-100, "skills": .., "experience": .., "education": .., "strengths": [..], "gaps": [..]}`. Parse it, save `ai_score`, `ai_breakdown`, `ai_status = DONE`.
- No CV text → `SKIPPED`. API error → keep PENDING with a retry count, or FAILED after 3 tries (you'll need a `V15` with an `ai_attempts` column: ask me for the SQL).
- Put the API key in `.env`, never in git. Write the client behind an interface (`CvScorer`) so tests use a fake.
- ✅ Done when: applying returns immediately, and 10 seconds later the recruiter list is sorted by score.

### Stage 10: notifications, admin, dashboard
- `GET /api/me/notifications` (paged, newest first), unread count, `POST .../{id}/read`, `POST .../read-all`.
- Admin: list users + block/unblock, verify a company, CRUD categories, merge two skills (move candidate_skill/job_skill rows, then delete the duplicate).
- Employer dashboard: per job, count of applications per status, average AI score, interviews this week.
- ✅ Done when: the employer dashboard is one or two SQL queries (GROUP BY status), not a loop over applications in Java.

### Later (once all of the above works)
Emails (MailHog like ecommerce) on status change and interview; 2FA with TOTP (`totp_secret` encrypted + `totp_enabled` on users); Google Calendar / Zoom API to create the meeting link and fill `external_event_id`; running the CODING answers in a sandbox; job alerts (saved searches); candidate ↔ job "recommended for you" from the skills; Angular front like drive-front; deploy on the VPS next to drive.
