package dev.samuelvbt.casulo.notification;

import dev.samuelvbt.casulo.shared.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

/**
 * Envia e-mails de texto. Uma falha no envio é registrada, mas não derruba a operação
 * que pediu o e-mail: o cadastro já foi salvo e a pessoa pode pedir o reenvio.
 */
@Component
class EmailSender {

    private static final Logger LOG = LoggerFactory.getLogger(EmailSender.class);

    private final JavaMailSender mailSender;
    private final AppProperties properties;

    EmailSender(JavaMailSender mailSender, AppProperties properties) {
        this.mailSender = mailSender;
        this.properties = properties;
    }

    void send(String to, String subject, String body) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(properties.mailFrom());
        message.setTo(to);
        message.setSubject(subject);
        message.setText(body);
        try {
            mailSender.send(message);
        } catch (MailException failure) {
            LOG.warn("Não foi possível enviar o e-mail \"{}\": {}", subject, failure.getMessage());
        }
    }
}
