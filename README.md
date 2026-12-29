# Jobsearch API

The backend of a job site, built with Spring Boot. Candidates look for jobs and apply, and employers choose who to hire.

**Live demo:** https://jobs.207-11-163-143.sslip.io (click "Try the demo", then choose a candidate, an employer or an admin; all three are read-only)

![The list of jobs](docs/images/jobs.png)

**The front end:** [jobsearch-front (Angular)](https://github.com/bhiri-achraf/jobsearch-front)

## What it does

- **Candidates:** profile, CVs, job search with filters, saved jobs, applications and online tests
- **Employers:** company page, job offers, applications with private notes, tests, interviews and a dashboard
- **Admins:** users, companies, categories and skills
- **Online tests:** choice, text and code questions, with a time limit
- **CV score:** each application gets a score out of 100, with the candidate's strengths and gaps
- **Notifications** when an application moves, a test is waiting or an interview is planned

## Built with

Java 21, Spring Boot 4.2, Spring Security, Spring Data JPA, PostgreSQL 17, Flyway, PDFBox, Claude API (optional), Lombok, Docker

## How some parts work

- **Two ways to score a CV.** By default, a simple scorer compares skills, experience and education, for free. With an API key, Claude reads the CV instead. Both follow the same interface, so the rest of the code doesn't change. The live demo uses the free one.
- **Scoring runs in the background.** Every 10 seconds, a job takes the waiting applications. No database connection is held during the slow call to the AI, and an application that fails is tried three times.
- **The timer of a test is on the server.** Changing the clock of the computer doesn't help. An answer is accepted up to 10 seconds late, for slow connections, and a job closes the forgotten tests.
- **An application follows fixed steps.** For example, a rejected application can't move again.
- **No double booking.** An interviewer can't have two interviews at the same time.

## What I learned

- **`@Component`:** for a class that Spring should create, but that is not a service or a controller. Here I use it for the jobs that run by themselves, for reading the text of a CV, and for the demo data.
- **A join table with its own data:** a job has many skills, and a skill belongs to many jobs. The link also says if the skill is required, so `job_skill` has its own entity, with a key made of the two ids (`@EmbeddedId` and `@MapsId`). When the link has nothing to add, `@ManyToMany` is enough, like for the options ticked in a test.

## Run it on your computer

You need Java 21 and Docker.

1. Create a secret key for the login tokens:

   ```bash
   openssl rand -base64 32
   ```

2. Copy `.env.example` to `.env`, and replace the value of `JWT_SECRET` with your key. Add this line for the demo accounts and their data:

   ```properties
   DEMO_ENABLED=true
   ```

   To score the CVs with Claude, also add `ANTHROPIC_API_KEY` with your own key. This is a paid service.

3. Start the database:

   ```bash
   docker compose up -d
   ```

4. Start the app (on Windows, use `mvnw.cmd`):

   ```bash
   ./mvnw spring-boot:run
   ```

Flyway creates the tables on the first start. To check that it works, open http://localhost:8080/api/jobs: you should see the demo jobs.

To use the app, start [jobsearch-front](https://github.com/bhiri-achraf/jobsearch-front) too, and log in with `candidate@demo.com`, `employer@demo.com` or `admin@demo.com`. The password is `demo1234` for all three.

## Where things are

| Folder in `src/main/java/com/job/jobsearch` | What is inside |
|---|---|
| `job`, `company`, `skill` | job offers, companies, skills |
| `candidate` | profile, CVs, experience, education |
| `application`, `interview` | applications and interviews |
| `assessment` | online tests |
| `ai` | the two CV scorers |
| `notification`, `dashboard`, `admin` | notifications, figures, admin pages |
| `auth`, `user` | login and accounts |
| `storage`, `common`, `demo` | files, shared code, demo data |

The database diagram is in `docs/recruit.dbml` (open it on [dbdiagram.io](https://dbdiagram.io)), and its changes are in `src/main/resources/db/migration`.
