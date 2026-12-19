package com.job.jobsearch.dashboard;

import com.job.jobsearch.company.service.CompanyAccess;
import com.job.jobsearch.interview.dto.InterviewResponse;
import com.job.jobsearch.interview.entity.InterviewStatus;
import com.job.jobsearch.interview.repository.InterviewRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class DashboardService {

    private final JdbcClient jdbc;
    private final CompanyAccess companyAccess;
    private final InterviewRepository interviewRepository;

    public DashboardResponse forEmployer(Long userId) {
        Long companyId = companyAccess.membershipOf(userId).getCompany().getId();
        Instant now = Instant.now();

        Map<String, Long> jobsByStatus = groupCount(
                "select status, count(*) from job where company_id = :c group by status", companyId);
        Map<String, Long> appsByStatus = groupCount("""
                select a.status, count(*) from application a join job j on j.id = a.job_id
                where j.company_id = :c group by a.status""", companyId);
        long total = appsByStatus.values().stream().mapToLong(Long::longValue).sum();

        long thisWeek = jdbc.sql("""
                select count(*) from application a join job j on j.id = a.job_id
                where j.company_id = :c and a.created_at >= :since""")
                .param("c", companyId).param("since", java.sql.Timestamp.from(now.minus(7, ChronoUnit.DAYS)))
                .query(Long.class).single();

        BigDecimal avg = jdbc.sql("""
                select avg(a.ai_score) from application a join job j on j.id = a.job_id
                where j.company_id = :c and a.ai_status = 'DONE'""")
                .param("c", companyId).query(BigDecimal.class).optional().orElse(null);

        long toGrade = jdbc.sql("""
                select count(*) from assessment_attempt t join application a on a.id = t.application_id
                join job j on j.id = a.job_id where j.company_id = :c and t.status = 'SUBMITTED'""")
                .param("c", companyId).query(Long.class).single();

        List<DashboardResponse.JobCount> topJobs = jdbc.sql("""
                select j.id, j.title, j.status, count(a.id) as n
                from job j left join application a on a.job_id = j.id
                where j.company_id = :c and j.status in ('PUBLISHED', 'CLOSED')
                group by j.id, j.title, j.status order by n desc, j.id desc limit 5""")
                .param("c", companyId)
                .query((rs, i) -> new DashboardResponse.JobCount(rs.getLong(1), rs.getString(2), rs.getString(3), rs.getLong(4)))
                .list();

        List<DashboardResponse.RecentApplication> recent = jdbc.sql("""
                select a.id, j.id, p.full_name, j.title, a.status, a.ai_score, a.created_at
                from application a join job j on j.id = a.job_id join candidate_profile p on p.user_id = a.candidate_id
                where j.company_id = :c order by a.id desc limit 6""")
                .param("c", companyId)
                .query((rs, i) -> new DashboardResponse.RecentApplication(rs.getLong(1), rs.getLong(2), rs.getString(3),
                        rs.getString(4), rs.getString(5), rs.getBigDecimal(6), rs.getTimestamp(7).toInstant()))
                .list();

        long next7 = interviewRepository.countScheduledBetween(companyId, now, now.plus(7, ChronoUnit.DAYS));
        List<InterviewResponse> upcoming = interviewRepository.findByApplicationJobCompanyIdOrderByScheduledAtAsc(companyId)
                .stream()
                .filter(i -> i.getStatus() == InterviewStatus.SCHEDULED && i.getScheduledAt().isAfter(now.minus(1, ChronoUnit.HOURS)))
                .limit(5).map(InterviewResponse::forRecruiter).toList();

        return new DashboardResponse(jobsByStatus, appsByStatus, total, thisWeek,
                avg == null ? null : avg.setScale(1, RoundingMode.HALF_UP), next7, toGrade, topJobs, recent, upcoming);
    }

    private Map<String, Long> groupCount(String sql, Long companyId) {
        Map<String, Long> out = new LinkedHashMap<>();
        jdbc.sql(sql).param("c", companyId).query(rs -> {
            out.put(rs.getString(1), rs.getLong(2));
        });
        return out;
    }
}
