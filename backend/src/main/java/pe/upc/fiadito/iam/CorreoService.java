package pe.upc.fiadito.iam;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

/**
 * Envía correos (código de verificación y clave temporal). Si el correo está apagado, lo deja en el log.
 */
@Service
public class CorreoService {

    private static final Logger log = LoggerFactory.getLogger(CorreoService.class);

    private final JavaMailSender mailSender;
    private final boolean habilitado;
    private final String remitente;

    public CorreoService(JavaMailSender mailSender,
                         @Value("${app.mail.habilitado}") boolean habilitado,
                         @Value("${app.mail.remitente}") String remitente) {
        this.mailSender = mailSender;
        this.habilitado = habilitado;
        this.remitente = remitente;
    }

    public void enviar(String para, String asunto, String texto) {
        if (!habilitado) {
            log.info("[Correo apagado] Para: {} | {} | {}", para, asunto, texto);
            return;
        }
        SimpleMailMessage msg = new SimpleMailMessage();
        msg.setFrom(remitente);
        msg.setTo(para);
        msg.setSubject(asunto);
        msg.setText(texto);
        mailSender.send(msg);
    }
}
