package com.proyecto.servicios.onboarding.transaccion.email;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Configuracion del envio de emails via Resend. Mapea app.email.resend.*
 *
 * - apiKey:   token "re_..." de Resend. En prod viene de env var RESEND_API_KEY.
 * - from:     email remitente mostrado al usuario. En sandbox:
 *             "onboarding@resend.dev"; con dominio verificado,
 *             por ejemplo "tickets@tudominio.com".
 * - enabled:  permite apagar el envio para desarrollo sin tener que borrar la key.
 */
@Component
@ConfigurationProperties(prefix = "app.email.resend")
@Getter @Setter
public class ResendProperties {
    private String apiKey = "";
    private String from = "onboarding@resend.dev";
    private boolean enabled = true;
}
