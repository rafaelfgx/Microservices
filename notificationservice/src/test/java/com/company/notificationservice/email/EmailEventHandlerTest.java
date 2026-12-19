package com.company.notificationservice.email;

import com.company.notificationservice.shared.Data;
import com.samskivert.mustache.Mustache;
import com.samskivert.mustache.MustacheException;
import jakarta.mail.Address;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.boot.mustache.autoconfigure.MustacheResourceTemplateLoader;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessagePreparator;

import java.io.StringReader;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Properties;

class EmailEventHandlerTest {
    private static final Mustache.Compiler TEMPLATES = Mustache.compiler().withLoader(new MustacheResourceTemplateLoader("classpath:/templates/", ".html"));

    private final JavaMailSender sender = Mockito.mock();

    @Test
    void shouldSendRenderedTemplateWhenEventIsReceived() throws Exception {
        final var message = handle(handler(TEMPLATES), Data.EMAIL_VARIABLES);
        Assertions.assertThat(message.getFrom()).extracting(Address::toString).containsExactly(Data.EMAIL_SENDER);
        Assertions.assertThat(message.getAllRecipients()).extracting(Address::toString).containsExactly(Data.EMAIL_RECIPIENT);
        Assertions.assertThat(message.getSubject()).isEqualTo(Data.EMAIL_SUBJECT);
        Assertions.assertThat(message.getContent()).asString().contains(Data.EMAIL_OTP).doesNotContain("{{otp}}");
        Assertions.assertThat(message.getDataHandler().getContentType()).startsWith("text/html");
    }

    @Test
    void shouldEscapeVariablesAndUseUnescapedSubjectWhenRenderingHtml() throws Exception {
        final var message = handle(handler(compiler("<html><head><title>OTP {{otp}}</title></head><body>{{otp}}</body></html>")), Map.of("otp", "<1 & 2>"));
        Assertions.assertThat(message.getSubject()).isEqualTo("OTP <1 & 2>");
        Assertions.assertThat(message.getContent()).isEqualTo("<html><head><title>OTP &lt;1 &amp; 2&gt;</title></head><body>&lt;1 &amp; 2&gt;</body></html>");
    }

    @Test
    void shouldUseSingleLineSubjectWhenTitleSpansMultipleLines() throws Exception {
        final var message = handle(handler(compiler("<html><head><title>\n    OTP\n    {{otp}}\n</title></head><body>{{otp}}</body></html>")), Data.EMAIL_VARIABLES);
        Assertions.assertThat(message.getSubject()).isEqualTo("OTP " + Data.EMAIL_OTP);
    }

    @Test
    void shouldLoadTemplateOnceWhenSentRepeatedly() {
        final var compiler = Mockito.spy(TEMPLATES);
        final var handler = handler(compiler);

        handler.handle(Data.EMAIL_EVENT);
        handler.handle(Data.EMAIL_EVENT);

        Mockito.verify(compiler).loadTemplate(Data.EMAIL_TEMPLATE_NAME);
        Mockito.verify(sender, Mockito.times(2)).send(Mockito.any(MimeMessagePreparator.class));
    }

    @Test
    void shouldThrowWhenTemplateHasNoTitle() {
        final var handler = handler(compiler("<html><body>{{otp}}</body></html>"));

        Assertions
            .assertThatThrownBy(() -> handler.handle(Data.EMAIL_EVENT))
            .isInstanceOf(NoSuchElementException.class);

        Mockito.verifyNoInteractions(sender);
    }

    @Test
    void shouldThrowWhenTemplateDoesNotExist() {
        final var handler = handler(TEMPLATES);

        Assertions
            .assertThatThrownBy(() -> handler.handle(new EmailEvent("unknown", Data.EMAIL_RECIPIENT, Data.EMAIL_VARIABLES)))
            .isInstanceOf(MustacheException.class);

        Mockito.verifyNoInteractions(sender);
    }

    @Test
    void shouldThrowWhenVariableIsMissing() {
        final var handler = handler(TEMPLATES);

        Assertions
            .assertThatThrownBy(() -> handler.handle(new EmailEvent(Data.EMAIL_TEMPLATE_NAME, Data.EMAIL_RECIPIENT, Map.of())))
            .isInstanceOf(MustacheException.class)
            .hasMessageContaining("otp");

        Mockito.verifyNoInteractions(sender);
    }

    private EmailEventHandler handler(final Mustache.Compiler compiler) {
        return new EmailEventHandler(compiler, sender);
    }

    private MimeMessage handle(final EmailEventHandler handler, final Map<String, String> variables) throws Exception {
        final var preparator = ArgumentCaptor.forClass(MimeMessagePreparator.class);
        final var properties = new Properties();
        properties.setProperty("mail.from", Data.EMAIL_SENDER);
        final var message = new MimeMessage(Session.getInstance(properties));
        handler.handle(new EmailEvent(Data.EMAIL_TEMPLATE_NAME, Data.EMAIL_RECIPIENT, variables));
        Mockito.verify(sender).send(preparator.capture());
        preparator.getValue().prepare(message);
        return message;
    }

    private static Mustache.Compiler compiler(final String template) {
        return Mustache.compiler().withLoader(_ -> new StringReader(template));
    }
}
