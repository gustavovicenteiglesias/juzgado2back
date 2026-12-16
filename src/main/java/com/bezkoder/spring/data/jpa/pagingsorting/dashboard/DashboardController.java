package com.bezkoder.spring.data.jpa.pagingsorting.dashboard;

import java.util.*;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {
    private final DashboardService service;

    public DashboardController(DashboardService service) {
        this.service = service;
    }

    @GetMapping
    public DashboardResult report(@ModelAttribute DashboardFilter filters) {
        return service.report(filters);
    }

    @GetMapping("/opciones")
    public Map<String,List<String>> options() {
        return service.options();
    }

    @GetMapping("/expedientes")
    public List<Long> cases(@ModelAttribute DashboardFilter filters,
                            @RequestParam(defaultValue="0") @Min(0) @Max(1000000) int page) {
        return service.cases(filters,page);
    }

    @GetMapping("/excel")
    public ResponseEntity<byte[]> export(@ModelAttribute DashboardFilter filters) throws java.io.IOException {
        return ResponseEntity.ok().header("Content-Disposition", "attachment; filename=gestion.xlsx")
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(DashboardExcel.write(service.report(filters)));
    }
}
