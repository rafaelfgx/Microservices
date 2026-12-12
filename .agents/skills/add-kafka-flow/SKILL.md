---
name: add-kafka-flow
description: Publish or consume Kafka events and send emails with the transactional outbox. Use for asynchronous communication between services.
---

# Add Kafka Flow

## Publish

1. Create the event record in `events/` (e.g. `@NotNull UUID id`) and a `to<PastTenseAction>Event` mapper method.
2. In a `@Transactional` handler, save the change and call `outboxService.save("<topic>", entity.getId().toString(), event)`.
3. Add the topic to the `kafka` topic loop in `.docker/docker-compose.yaml` (it also creates `<topic>-dlt`) and to the topics table in `AGENTS.md`.

## Send an Email

1. Call `notificationService.otp(new OtpEmailRequest(email, otp))`, or add a starter `NotificationService` method that saves an `EmailEvent` to `notifications.email`.
2. Add `<template>.html` to `notificationservice/src/main/resources/templates/`; its `<title>` is the subject.

## Consume

1. Create the service's own event record in `events/`.
2. Create `<Event>Handler implements RequestHandler<<Event>>` in `handlers/`, tolerant of missing data (`findById(...).ifPresent(...)`).
3. Create `<Event>Listener` in `listeners/` with `@KafkaListener(topics = "<topic>")` and `listen(@Payload @Valid final <Event> event)` calling the handler.

## Rules

- Domain topics: `<plural-entity>.<past-tense-action>`.
- Events carry identifiers or minimal data.
- Listeners hold no business rules.
