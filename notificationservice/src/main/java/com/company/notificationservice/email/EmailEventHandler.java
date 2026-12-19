package com.company.notificationservice.email;

import com.company.starter.mediator.RequestHandler;
import com.samskivert.mustache.Mustache;
import com.samskivert.mustache.Template;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

@RequiredArgsConstructor
@Component
public class EmailEventHandler implements RequestHandler<EmailEvent> {
    private static final Pattern TITLE = Pattern.compile("<title>(.*?)</title>", Pattern.DOTALL);
    private final Mustache.Compiler compiler;
    private final JavaMailSender sender;
    private final Map<String, Template> templates = new ConcurrentHashMap<>();

    @KafkaListener(topics = "notifications.email")
    @Override
    public void handle(@Payload @Valid final EmailEvent event) {
        final var html = templates
            .computeIfAbsent(event.template(), compiler::loadTemplate)
            .execute(event.variables());

        final var subject = HtmlUtils
            .htmlUnescape(TITLE.matcher(html).results().findFirst().orElseThrow().group(1))
            .replaceAll("\\s+", " ")
            .strip();

        sender.send(message -> {
            message.setFrom();
            final var helper = new MimeMessageHelper(message);
            helper.setTo(event.recipient());
            helper.setSubject(subject);
            helper.setText(html, true);
        });
    }
}
