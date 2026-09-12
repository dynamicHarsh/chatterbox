package dev.harsh.chatterbox.user;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserRepository userRepository;

    @GetMapping("/search")
    public ResponseEntity<List<Map<String, Object>>> searchUsers(@RequestParam String q) {
        if (q == null || q.trim().length() < 2) {
            return ResponseEntity.ok(List.of());
        }
        List<Map<String, Object>> results = userRepository.searchByUsername(q.trim()).stream()
                .map(u -> Map.<String, Object>of("id", u.getId(), "username", u.getUsername()))
                .toList();
        return ResponseEntity.ok(results);
    }
}
