---
name: add-kafka-flow
description: Publish or consume Kafka events and send emails with the transactional outbox. Use for asynchronous communication between services.
---

# Add Kafka Flow

## Publish

1. Set `outbox.enabled: true` in the service's `application.yml`.
2. Create the event record in `events/` (e.g. `@NotNull UUID id`) and a `to<PastTenseAction>Event` mapper method.
3. In a `@Transactional` handler, save the change and call `outboxService.save("<topic>", entity.getId().toString(), event)`.
4. Add the topic to the `kafka` topic loop in `.docker/docker-compose.yaml` (it also creates `<topic>-dlt`) and to the topics table in `AGENTS.md`.

## Send an Email

1. Set `outbox.enabled: true` in the service's `application.yml`.
2. Call `notificationService.otp(new OtpEmailRequest(email, otp))`, or add a starter `NotificationService` method that saves an `EmailEvent` to `notifications.email`.
3. Add `<template>.html` to `notificationservice/src/main/resources/templates/`; its `<title>` is the subject.

## Consume

1. Create the service's own event record in `events/`.
2. Create `<Event>Handler implements RequestHandler<<Event>>` in `handlers/`, tolerant of missing data (`findById(...).ifPresent(...)`), and annotate its method `@KafkaListener(topics = "<topic>") @Override public void handle(@Payload @Valid final <Event> event)`.

## Rules

- Domain topics: `<plural-entity>.<past-tense-action>`.
- Events carry identifiers or minimal data.
- No separate listener class for a handler; the `@KafkaListener` goes on the handler's method.
