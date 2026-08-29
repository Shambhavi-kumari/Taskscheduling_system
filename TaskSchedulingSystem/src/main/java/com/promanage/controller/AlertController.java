package com.promanage.controller;

import com.promanage.dao.ProjectDAO;
import com.promanage.model.Project;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/**
 * AlertController
 *
 * Scans all projects for deadline urgency and returns categorised alerts.
 *
 * Endpoint:
 *   GET /api/alerts  → Returns urgent projects grouped by severity
 *
 * Urgency Rules:
 *   CRITICAL  — deadline = Day 1  (must start tomorrow / already today)
 *   HIGH      — deadline = Day 2
 *   MODERATE  — deadline = Day 3 AND AI predicts delayed (completed_on_time = 'No')
 */
@RestController
@RequestMapping("/api/alerts")
public class AlertController {

    private final ProjectDAO projectDAO;

    public AlertController(ProjectDAO projectDAO) {
        this.projectDAO = projectDAO;
    }

    @GetMapping
    public ResponseEntity<?> getAlerts() {
        try {
            List<Project> allProjects = projectDAO.findAll();

            List<Map<String, Object>> critical = new ArrayList<>();
            List<Map<String, Object>> high     = new ArrayList<>();
            List<Map<String, Object>> moderate = new ArrayList<>();

            for (Project p : allProjects) {
                int deadline = p.getDeadline();
                boolean isDelayed = "No".equalsIgnoreCase(p.getCompletedOnTime()) ||
                                    "0".equals(p.getCompletedOnTime());

                Map<String, Object> alert = buildAlert(p);

                if (deadline == 1) {
                    alert.put("urgency", "CRITICAL");
                    alert.put("urgency_message", "Deadline is Day 1 — Immediate action required!");
                    critical.add(alert);
                } else if (deadline == 2) {
                    alert.put("urgency", "HIGH");
                    alert.put("urgency_message", "Deadline is Day 2 — Schedule as soon as possible");
                    high.add(alert);
                } else if (deadline == 3 && isDelayed) {
                    alert.put("urgency", "MODERATE");
                    alert.put("urgency_message", "Day 3 deadline + AI predicts delay — Review needed");
                    moderate.add(alert);
                }
            }

            int totalAlerts = critical.size() + high.size() + moderate.size();

            Map<String, Object> response = new LinkedHashMap<>();
            response.put("total_alerts", totalAlerts);
            response.put("critical_count", critical.size());
            response.put("high_count", high.size());
            response.put("moderate_count", moderate.size());
            response.put("critical", critical);
            response.put("high", high);
            response.put("moderate", moderate);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("error", e.getMessage()));
        }
    }

    private Map<String, Object> buildAlert(Project p) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("project_id",              p.getProjectId());
        m.put("project_title",           p.getTitle());
        m.put("project_type",            p.getProjectType());
        m.put("deadline_days",           p.getDeadline());
        m.put("base_revenue",            p.getBaseRevenue());
        m.put("final_revenue_realized",  p.getFinalRevenueRealized());
        m.put("complexity_level",        p.getComplexityLevel());
        m.put("client_priority",         p.getClientPriority());
        m.put("predicted_delay_rate",    p.getPredictedDelayRate());
        m.put("completed_on_time",       p.getCompletedOnTime());
        m.put("delay_days",              p.getDelayDays());
        return m;
    }
}
