package tn.esprit.backendmawalni.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.service.SystemConfigService;

import java.util.Map;

@RestController
@RequestMapping("/api/admin/config")
@RequiredArgsConstructor
public class SystemConfigController {

    private final SystemConfigService configService;

    /** GET /api/admin/config — all config entries */
    @GetMapping
    public ResponseEntity<?> getAll() {
        return ResponseEntity.ok(configService.getAll());
    }

    /**
     * PUT /api/admin/config/{key}
     * Body: { "value": "1.5", "description": "optional" }
     */
    @PutMapping("/{key}")
    public ResponseEntity<?> update(@PathVariable String key,
                                    @RequestBody Map<String, String> body) {
        String value = body.get("value");
        if (value == null || value.isBlank())
            return ResponseEntity.badRequest().body(Map.of("message", "value is required"));
        try {
            double v = Double.parseDouble(value);
            if (v < 0) return ResponseEntity.badRequest().body(Map.of("message", "value must be >= 0"));
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().body(Map.of("message", "value must be a number"));
        }
        return ResponseEntity.ok(configService.update(key, value, body.get("description")));
    }
}
