package com.homi.accounts.application;

import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSenderImpl;

/** Sends plain-text email over SMTP with TLS required (API.md §10.5: 10-second timeouts). */
class SmtpEmailSender implements EmailSender {

    private static final String TIMEOUT_MILLIS = "10000";

    private final JavaMailSenderImpl mailSender;
    private final String from;

    SmtpEmailSender(MailProperties properties) {
        this.from = properties.from();
        this.mailSender = new JavaMailSenderImpl();
        mailSender.setHost(properties.host());
        mailSender.setPort(properties.port());
        mailSender.setUsername(properties.username());
        mailSender.setPassword(properties.password());
        mailSender.setDefaultEncoding("UTF-8");
        var session = mailSender.getJavaMailProperties();
        session.put("mail.smtp.auth", "true");
        // Port 465 speaks TLS from the first byte; every other port must upgrade with STARTTLS
        boolean implicitTls = properties.port() == 465;
        session.put("mail.smtp.ssl.enable", String.valueOf(implicitTls));
        session.put("mail.smtp.starttls.enable", String.valueOf(!implicitTls));
        session.put("mail.smtp.starttls.required", String.valueOf(!implicitTls));
        session.put("mail.smtp.ssl.checkserveridentity", "true");
        session.put("mail.smtp.connectiontimeout", TIMEOUT_MILLIS);
        session.put("mail.smtp.timeout", TIMEOUT_MILLIS);
        session.put("mail.smtp.writetimeout", TIMEOUT_MILLIS);
    }

    @Override
    public void send(String recipient, String subject, String text) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(recipient);
        message.setSubject(subject);
        message.setText(text);
        mailSender.send(message);
    }
}
