package com.bezkoder.spring.data.jpa.pagingsorting.dashboard;

import java.time.LocalDate;
import java.util.Map;

public record DashboardResult(DashboardFilter filters, LocalDate corte, Map<String, Long> metrics,
        Map<String, Long> previous, Map<String, Long> infractions, Map<String, Long> resolutions,
        Map<String, Long> scheduled, Map<String, Long> acts, Map<String, Long> organisms,
        Map<String, Long> types) {}
