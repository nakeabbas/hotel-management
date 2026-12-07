package com.hotelmanagement.housekeeping;

import com.hotelmanagement.common.PageResponse;
import com.hotelmanagement.housekeeping.HousekeepingDtos.AssignRequest;
import com.hotelmanagement.housekeeping.HousekeepingDtos.CompleteRequest;
import com.hotelmanagement.housekeeping.HousekeepingDtos.CreateTaskRequest;
import com.hotelmanagement.housekeeping.HousekeepingDtos.TaskResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.time.LocalDate;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

@Tag(name = "Housekeeping")
@RestController
@RequestMapping("/api/v1/housekeeping/tasks")
public class HousekeepingController {

    private final HousekeepingService housekeepingService;

    public HousekeepingController(HousekeepingService housekeepingService) {
        this.housekeepingService = housekeepingService;
    }

    @GetMapping
    public PageResponse<TaskResponse> list(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) HousekeepingTaskStatus status,
            @PageableDefault(size = 20, sort = "scheduledFor") Pageable pageable) {
        return housekeepingService.list(date, status, pageable);
    }

    @GetMapping("/open")
    public PageResponse<TaskResponse> open(@PageableDefault(size = 50, sort = "scheduledFor") Pageable pageable) {
        return housekeepingService.openTasks(pageable);
    }

    @PostMapping
    public ResponseEntity<TaskResponse> create(
            @Valid @RequestBody CreateTaskRequest request, UriComponentsBuilder uriBuilder) {
        TaskResponse created = housekeepingService.create(request);
        URI location = uriBuilder.path("/api/v1/housekeeping/tasks/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PatchMapping("/{id}/assign")
    public TaskResponse assign(@PathVariable Long id, @Valid @RequestBody AssignRequest request) {
        return housekeepingService.assign(id, request);
    }

    @PatchMapping("/{id}/start")
    public TaskResponse start(@PathVariable Long id) {
        return housekeepingService.start(id);
    }

    @PatchMapping("/{id}/complete")
    public TaskResponse complete(@PathVariable Long id, @Valid @RequestBody CompleteRequest request) {
        return housekeepingService.complete(id, request);
    }

    @PatchMapping("/{id}/skip")
    public TaskResponse skip(@PathVariable Long id, @Valid @RequestBody CompleteRequest request) {
        return housekeepingService.skip(id, request);
    }
}
