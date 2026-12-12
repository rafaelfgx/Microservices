package com.company.starter.outbox;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@Tag(name = "Outbox")
@RequestMapping("/outbox")
@RequiredArgsConstructor
@RestController
public class OutboxController {
    private final OutboxRepository outboxRepository;

    @Operation(summary = "List")
    @GetMapping
    public Page<Outbox> list(@ParameterObject final Pageable pageable) {
        return outboxRepository.findAll(pageable);
    }

    @Operation(summary = "Get")
    @GetMapping("{id}")
    public ResponseEntity<Outbox> get(@PathVariable final UUID id) {
        return ResponseEntity.of(outboxRepository.findById(id));
    }

    @Operation(summary = "List By Topic")
    @GetMapping("topics/{topic}")
    public Page<Outbox> listByTopic(@PathVariable final String topic, @ParameterObject final Pageable pageable) {
        return outboxRepository.findByTopic(topic, pageable);
    }

    @Operation(summary = "List By Key")
    @GetMapping("keys/{key}")
    public Page<Outbox> listByKey(@PathVariable final String key, @ParameterObject final Pageable pageable) {
        return outboxRepository.findByKey(key, pageable);
    }

    @Operation(summary = "List By Attempts")
    @GetMapping("attempts/{attempts}")
    public Page<Outbox> listByAttempts(@PathVariable final int attempts, @ParameterObject final Pageable pageable) {
        return outboxRepository.findByAttemptsGreaterThanEqual(attempts, pageable);
    }

    @Operation(summary = "Create")
    @PostMapping
    public Outbox create(@RequestBody @Valid final Outbox outbox) {
        return outboxRepository.save(outbox);
    }

    @Operation(summary = "Delete")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @DeleteMapping("{id}")
    public void delete(@PathVariable final UUID id) {
        outboxRepository.deleteById(id);
    }
}
