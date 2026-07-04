package com.onlyswapx.email;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;


@Service
@Slf4j
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${mail.from:onboarding@resend.dev}")
    private String from;

    @Value("${spring.mail.host:}")
    private String host;

    @Value("${spring.mail.port:0}")
    private int port;

    @Value("${spring.mail.username:}")
    private String username;

    public EmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    @Async("taskExecutor")
    public void sendWelcomeEmail(String to, String fullName) {
        String html = """
            <div style="font-family:sans-serif;max-width:600px;margin:auto">
              <h2>¡Bienvenido a OnlySwapX, %s!</h2>
              <p>Tu cuenta ha sido creada exitosamente.</p>
              <p>Tienes <strong>10 créditos</strong> para comenzar a intercambiar habilidades.</p>
              <hr/>
              <small>OnlySwapX — Skill Exchange Platform</small>
            </div>
            """.formatted(fullName);
        send(to, "¡Bienvenido a OnlySwapX!", html);
    }

    @Async("taskExecutor")
    public void sendVerificationCodeEmail(String to, String fullName, String code) {
        String html = """
            <div style="font-family:sans-serif;max-width:600px;margin:auto">
              <h2>¡Hola, %s!</h2>
              <p>Gracias por registrarte en <strong>OnlySwapX</strong>. Para activar tu cuenta, ingresa el siguiente código de verificación en la aplicación:</p>
              <div style="text-align:center;margin:24px 0">
                <span style="display:inline-block;font-size:32px;letter-spacing:8px;font-weight:bold;color:#1A2B5F;background:#f0f2f8;padding:16px 24px;border-radius:8px">%s</span>
              </div>
              <p>Este código expira en <strong>15 minutos</strong>. Si tú no solicitaste este registro, puedes ignorar este correo.</p>
              <hr/>
              <small>OnlySwapX — Skill Exchange Platform</small>
            </div>
            """.formatted(fullName, code);
        send(to, "Verifica tu cuenta en OnlySwapX", html);
    }

    @Async("taskExecutor")
    public void sendLoginSuccessEmail(String to, String fullName) {
        String html = """
            <div style="font-family:sans-serif;max-width:600px;margin:auto">
              <h2>¡Registro exitoso, %s!</h2>
              <p>Tu cuenta en <strong>OnlySwapX</strong> ha sido confirmada correctamente y ya iniciaste sesión por primera vez.</p>
              <p>Ya puedes explorar habilidades, publicar las tuyas y comenzar a intercambiar conocimientos con otros estudiantes.</p>
              <hr/>
              <small>OnlySwapX — Skill Exchange Platform</small>
            </div>
            """.formatted(fullName);
        send(to, "Tu registro en OnlySwapX fue exitoso", html);
    }

    @Async("taskExecutor")
    public void sendExchangeAcceptedEmail(String to, String requesterName, String receiverName) {
        String html = """
            <div style="font-family:sans-serif;max-width:600px;margin:auto">
              <h2>Hola, %s</h2>
              <p><strong>%s</strong> ha aceptado tu solicitud de intercambio.</p>
              <p>Ya puedes coordinar una sesión.</p>
              <hr/>
              <small>OnlySwapX — Skill Exchange Platform</small>
            </div>
            """.formatted(requesterName, receiverName);
        send(to, "Tu solicitud fue aceptada", html);
    }

    @Async("taskExecutor")
    public void sendSessionCompletedEmail(String to, String fullName, String topic, int credits) {
        String html = """
            <div style="font-family:sans-serif;max-width:600px;margin:auto">
              <h2>Sesión completada, %s</h2>
              <p>La sesión <strong>"%s"</strong> ha sido completada exitosamente.</p>
              <p>Has recibido <strong>%d créditos</strong> en tu cuenta.</p>
              <hr/>
              <small>OnlySwapX — Skill Exchange Platform</small>
            </div>
            """.formatted(fullName, topic, credits);
        send(to, "Sesión completada — " + topic, html);
    }

    private void send(String to, String subject, String html) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(from);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(html, true);
            mailSender.send(message);
            log.info("[EMAIL] Sent '{}' to {}", subject, to);
        } catch (MessagingException e) {
            log.error("[EMAIL] Failed to build message for {}: {}", to, e.getMessage());
        } catch (Exception e) {
            log.error("[EMAIL] Failed to send '{}' to {} using {}:{} as {} from {}: {} - {}",
                    subject, to, host, port, username, from, e.getClass().getSimpleName(), e.getMessage());
        }
    }
}
