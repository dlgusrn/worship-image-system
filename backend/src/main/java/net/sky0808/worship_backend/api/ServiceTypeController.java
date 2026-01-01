package net.sky0808.worship_backend.api;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/service/types")
public class ServiceTypeController {

    private final JdbcTemplate jdbc;

    public ServiceTypeController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping
    public List<String> list() {
        return jdbc.queryForList(
                "SELECT name FROM service_types ORDER BY id ASC",
                String.class
        );
    }

    @PostMapping
    public ResponseEntity<?> add(@RequestParam("name") String name) {
        String v = name == null ? "" : name.trim();
        if (v.isEmpty()) return ResponseEntity.badRequest().body("name is required");

        // 중복이면 그냥 OK 처리(업로더 UX 좋게)
        Integer cnt = jdbc.queryForObject(
                "SELECT COUNT(*) FROM service_types WHERE name = ?",
                Integer.class,
                v
        );
        if (cnt != null && cnt > 0) {
            return ResponseEntity.ok().body("exists");
        }

        jdbc.update("INSERT INTO service_types(name) VALUES (?)", v);
        return ResponseEntity.ok().body("ok");
    }
}