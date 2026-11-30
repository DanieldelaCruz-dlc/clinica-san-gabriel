package com.clinica.sangabriel.service;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class RecoveryEmailSender {
    private final ObjectProvider<JavaMailSender> senders;
    private final String host;
    private final String from;

    public RecoveryEmailSender(
            ObjectProvider<JavaMailSender> senders,
            @Value("${spring.mail.host:}") String host,
            @Value("${MAIL_FROM:}") String from) {
        this.senders = senders;
        this.host = host;
        this.from = from;
    }

    public boolean disponible() {
        return !host.isBlank() && !from.isBlank() && senders.getIfAvailable() != null;
    }

    public void enviar(String destino, String codigo) {
        JavaMailSender sender = senders.getIfAvailable();
        if (sender == null || host.isBlank() || from.isBlank()) {
            throw new IllegalStateException("El envío de correo de recuperación no está configurado.");
        }
        SimpleMailMessage mensaje = new SimpleMailMessage();
        mensaje.setFrom(from);
        mensaje.setTo(destino);
        mensaje.setSubject("Código para restablecer tu contraseña");
        mensaje.setText("Tu código de verificación de Clínica San Gabriel es " + codigo
                + ". Vence en 15 minutos. Si no solicitaste este código, ignora este mensaje.");
        sender.send(mensaje);
    }
}
