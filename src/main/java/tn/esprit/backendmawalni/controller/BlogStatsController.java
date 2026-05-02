package tn.esprit.backendmawalni.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.dto.BlogStatsDTO;
import tn.esprit.backendmawalni.service.BlogStatsService;

@RestController
@RequestMapping("/api/admin/blog-stats")
@RequiredArgsConstructor
public class BlogStatsController {

    private final BlogStatsService blogStatsService;

    @GetMapping
    public ResponseEntity<BlogStatsDTO> getStats() {
        return ResponseEntity.ok(blogStatsService.getStats());
    }
}
