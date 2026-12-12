package com.company.notificationservice.email;

import com.samskivert.mustache.Mustache;
import com.samskivert.mustache.Template;
import lombok.RequiredArgsConstructor;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

@RequiredArgsConstructor
@Service
public class EmailService {
    private static final Pattern TITLE = Pattern.compile("<title>(.*?)</title>");
    private final EmailProperties properties;
    private final Mustache.Compiler compiler;
    private final JavaMailSender sender;
    private final Map<String, Template> templates = new ConcurrentHashMap<>();

    public void send(final EmailEvent event) {
        final var html = templates.computeIfAbsent(event.template(), compiler::loadTemplate).execute(event.variables());
        final var subject = TITLE.matcher(html).results().findFirst().map(result -> HtmlUtils.htmlUnescape(result.group(1))).orElseThrow();

        sender.send(message -> {
            final var helper = new MimeMessageHelper(message);
            helper.setFrom(properties.from());
            helper.setTo(event.recipient());
            helper.setSubject(subject);
            helper.setText(html, true);
        });
    }
}
