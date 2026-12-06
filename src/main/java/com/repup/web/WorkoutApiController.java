package com.repup.web;

import com.repup.dto.SetRequest;
import com.repup.service.UserService;
import com.repup.service.WorkoutService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * JSON endpoints used by workout.js while training (SPEC §10). Each tap on ✓ saves the set at once,
 * so nothing is lost if the phone locks or the page reloads. Requests must send the X-CSRF-TOKEN header.
 */
@RestController
public class WorkoutApiController {

    private final UserService userService;
    private final WorkoutService workoutService;

    public WorkoutApiController(UserService userService, WorkoutService workoutService) {
        this.userService = userService;
        this.workoutService = workoutService;
    }

    @PostMapping("/api/workouts/{id}/sets")
    public Map<String, Long> saveSet(@PathVariable Long id, @Valid @RequestBody SetRequest request, Authentication auth) {
        if (request.trainingExerciseId() == null || request.setNumber() == null) {
            throw new IllegalArgumentException("trainingExerciseId and setNumber are required");
        }
        return Map.of("id", workoutService.saveSet(userId(auth), id, request));
    }

    @PutMapping("/api/sets/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updateSet(@PathVariable Long id, @Valid @RequestBody SetRequest request, Authentication auth) {
        workoutService.updateSet(userId(auth), id, request);
    }

    @DeleteMapping("/api/sets/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteSet(@PathVariable Long id, Authentication auth) {
        workoutService.deleteSet(userId(auth), id);
    }

    public record FinishRequest(String notes) {
    }

    @PostMapping("/api/workouts/{id}/finish")
    public Map<String, String> finish(@PathVariable Long id, @RequestBody(required = false) FinishRequest body,
                                      Authentication auth) {
        boolean kept = workoutService.finish(userId(auth), id, body == null ? null : body.notes());
        return Map.of("redirect", kept ? "/app/workouts/" + id : "/app?discarded");
    }

    @ExceptionHandler({IllegalArgumentException.class, MethodArgumentNotValidException.class})
    public ResponseEntity<Map<String, String>> badRequest() {
        return ResponseEntity.badRequest().body(Map.of("error", "Please check the weight and reps."));
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<Map<String, String>> conflict(IllegalStateException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", e.getMessage()));
    }

    private Long userId(Authentication auth) {
        return userService.getByEmail(auth.getName()).getId();
    }
}
