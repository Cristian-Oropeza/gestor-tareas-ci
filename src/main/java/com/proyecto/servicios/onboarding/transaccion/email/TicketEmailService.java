package com.proyecto.servicios.onboarding.transaccion.email;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.proyecto.servicios.onboarding.transaccion.entity.CatalogoProducto;
import com.proyecto.servicios.onboarding.transaccion.entity.Transaccion;
import com.proyecto.servicios.onboarding.transaccion.entity.enums.EstadoTransaccion;
import com.proyecto.servicios.onboarding.transaccion.repository.CatalogoProductoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Envio del comprobante de una transaccion por correo via Resend.
 *
 * Diseño:
 *   - @Async: se dispara en un hilo aparte desde TransaccionService; si el
 *     servicio de correo falla, la transaccion ya esta persistida y no se
 *     rompe el flujo del usuario.
 *   - Resend se llama por HTTP (JSON) con RestClient. No usamos SDK para
 *     mantener dependencias chicas.
 *   - El HTML incluye las 3 leyendas descritas en la guia de comprobantes:
 *       1) leyenda del producto (si viene en el catalogo)
 *       2) atencion a clientes (fija)
 *       3) soporte GestoPago (fija)
 *   - Si enabled=false o la key esta vacia, se loguea y no se envia (dev).
 *
 * Por que no imagen inline: GestoPago no publica logos por producto; usamos
 * un monograma SVG embebido como data URI para no romper en Gmail.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class TicketEmailService {

    public static final String LEYENDA_ATENCION =
            "Atencion a clientes: para dudas sobre el producto adquirido, "
            + "comunicate con el proveedor del servicio.";
    public static final String LEYENDA_SOPORTE =
            "Soporte GestoPago: conserva tu numero de referencia y este "
            + "comprobante para cualquier aclaracion.";

    private static final String RESEND_URL = "https://api.resend.com/emails";
    private static final DateTimeFormatter FECHA_FMT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final ResendProperties props;
    private final ObjectMapper objectMapper;
    private final CatalogoProductoRepository catalogoRepository;

    /**
     * Envia el comprobante al correo del cliente. Nunca lanza excepciones:
     * cualquier fallo se loguea. Idempotente a nivel API: Resend tolera reenvios.
     */
    @Async
    public void enviarTicket(Transaccion tx, String correoDestino, String nombreCliente) {
        if (!props.isEnabled() || props.getApiKey() == null || props.getApiKey().isBlank()) {
            log.info("Email deshabilitado o sin API key, no se envia ticket referencia={}",
                    tx.getReferenciaOperacion());
            return;
        }
        if (correoDestino == null || correoDestino.isBlank()) {
            log.warn("Sin correo destino, no se envia ticket referencia={}",
                    tx.getReferenciaOperacion());
            return;
        }

        // Leyenda del producto: la buscamos por idServicio+idProducto en el catalogo.
        String legend = catalogoRepository
                .findByIdServicioAndIdProducto(tx.getIdServicio(), tx.getIdProducto())
                .map(CatalogoProducto::getLegend)
                .orElse(null);

        String subject = switch (tx.getEstado()) {
            case APLICADA        -> "Tu comprobante de pago - " + tx.getIdServicio();
            case RECHAZADA       -> "Tu operacion fue rechazada - " + tx.getIdServicio();
            case EN_CONFIRMACION -> "Tu operacion esta en confirmacion - " + tx.getIdServicio();
            default              -> "Comprobante de operacion - " + tx.getIdServicio();
        };

        String html = construirHtml(tx, nombreCliente, legend);
        String texto = construirTextoPlano(tx, nombreCliente, legend);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("from", props.getFrom());
        body.put("to", List.of(correoDestino));
        body.put("subject", subject);
        body.put("html", html);
        body.put("text", texto);

        try {
            RestClient client = RestClient.create();
            client.post()
                    .uri(RESEND_URL)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + props.getApiKey())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(objectMapper.writeValueAsString(body))
                    .retrieve()
                    .toBodilessEntity();
            log.info("Ticket enviado por correo to={} referencia={} estado={}",
                    correoDestino, tx.getReferenciaOperacion(), tx.getEstado());
        } catch (RestClientException | com.fasterxml.jackson.core.JsonProcessingException ex) {
            log.warn("Fallo al enviar ticket via Resend referencia={} - {}",
                    tx.getReferenciaOperacion(), ex.getMessage());
        }
    }

    // ========================= HTML =========================

    private String construirHtml(Transaccion tx, String nombreCliente, String legendProducto) {
        String banner = switch (tx.getEstado()) {
            case APLICADA        -> banner("#DCFCE7", "#166534", "Operacion exitosa");
            case RECHAZADA       -> banner("#FEE2E2", "#991B1B", "Operacion rechazada");
            case EN_CONFIRMACION -> banner("#FEF3C7", "#92400E", "Operacion en confirmacion");
            default              -> banner("#E5E7EB", "#1F2937", tx.getEstado().name());
        };

        String monograma = monogramaSvg(tx.getIdServicio());
        String monto = formatoMoneda(tx.getMonto(), tx.getMoneda());
        String motivo = tx.getTextoProveedor() == null || tx.getTextoProveedor().isBlank()
                ? "" : escape(tx.getTextoProveedor());
        String nombre = (nombreCliente == null || nombreCliente.isBlank()) ? "cliente" : escape(nombreCliente);

        StringBuilder leyendas = new StringBuilder();
        if (legendProducto != null && !legendProducto.isBlank()) {
            leyendas.append(leyenda(escape(legendProducto)));
        }
        leyendas.append(leyenda(LEYENDA_ATENCION));
        leyendas.append(leyenda(LEYENDA_SOPORTE));

        return """
            <!DOCTYPE html>
            <html lang="es">
            <head><meta charset="utf-8"><title>Comprobante GestoPago</title></head>
            <body style="margin:0;padding:0;background:#f3f4f6;font-family:Arial,Helvetica,sans-serif;color:#0f172a;">
              <table role="presentation" width="100%%" cellpadding="0" cellspacing="0" style="background:#f3f4f6;padding:24px 0;">
                <tr><td align="center">
                  <table role="presentation" width="560" cellpadding="0" cellspacing="0" style="background:#ffffff;border:1px solid #e5e7eb;border-radius:12px;overflow:hidden;">
                    <tr><td style="background:#0D9488;color:#ffffff;padding:16px 24px;">
                      <div style="font-size:20px;font-weight:700;">GestoPago</div>
                      <div style="font-size:13px;opacity:.8;">Comprobante de operacion</div>
                    </td></tr>
                    <tr><td style="padding:24px;">
                      <div style="display:flex;align-items:center;gap:12px;margin-bottom:16px;">
                        %s
                        <div>
                          <div style="font-size:12px;color:#64748b;text-transform:uppercase;letter-spacing:.5px;">%s / %s</div>
                          <div style="font-size:18px;font-weight:700;">%s</div>
                        </div>
                      </div>
                      %s
                      <div style="text-align:center;margin:24px 0;">
                        <div style="font-size:12px;color:#64748b;text-transform:uppercase;">Monto</div>
                        <div style="font-size:36px;font-weight:700;color:#0D9488;">%s</div>
                      </div>
                      %s
                      <table role="presentation" width="100%%" cellpadding="6" cellspacing="0" style="font-size:14px;margin-top:12px;border-top:1px solid #e5e7eb;">
                        %s
                        %s
                        <tr><td style="color:#64748b;">Referencia</td><td style="font-family:monospace;word-break:break-all;">%s</td></tr>
                        <tr><td style="color:#64748b;">Fecha</td><td>%s</td></tr>
                        <tr><td style="color:#64748b;">Estado</td><td><strong>%s</strong></td></tr>
                      </table>
                      <div style="margin-top:24px;font-size:12px;color:#475569;line-height:1.5;">
                        Hola %s,<br>
                        %s
                      </div>
                    </td></tr>
                    <tr><td style="background:#f8fafc;padding:12px 24px;font-size:11px;color:#64748b;text-align:center;">
                      Este correo fue generado automaticamente, no es necesario responder.
                    </td></tr>
                  </table>
                </td></tr>
              </table>
            </body>
            </html>
            """.formatted(
                monograma,
                escape(tx.getIdServicio()), escape(tx.getIdProducto()),
                escape(tx.getIdProducto()),
                banner,
                escape(monto),
                motivo.isBlank() ? "" : "<div style=\"padding:8px 12px;background:#fee2e2;color:#991B1B;border-radius:6px;font-size:13px;margin-bottom:12px;\"><strong>Motivo:</strong> " + motivo + "</div>",
                (tx.getNumAutorizacion() != null && tx.getNumAutorizacion() > 0)
                    ? "<tr><td style=\"color:#64748b;\">Autorizacion</td><td style=\"font-family:monospace;\">" + tx.getNumAutorizacion() + "</td></tr>"
                    : "",
                (tx.getUpc() != null && !tx.getUpc().isBlank())
                    ? "<tr><td style=\"color:#64748b;\">UPC</td><td style=\"font-family:monospace;word-break:break-all;\">" + escape(tx.getUpc()) + "</td></tr>"
                    : "",
                escape(tx.getReferenciaOperacion()),
                formatearFecha(tx.getFechaConfirmacion() != null ? tx.getFechaConfirmacion() : tx.getFechaCreacion()),
                tx.getEstado().name(),
                nombre,
                leyendas.toString()
            );
    }

    private String banner(String bg, String fg, String texto) {
        return "<div style=\"padding:10px 14px;background:" + bg + ";color:" + fg
                + ";border-radius:6px;font-weight:700;text-align:center;margin-bottom:12px;\">"
                + escape(texto) + "</div>";
    }

    private String leyenda(String texto) {
        return "<div style=\"margin-top:10px;padding:10px 12px;background:#f8fafc;"
                + "border-left:3px solid #0D9488;font-size:12px;color:#334155;"
                + "line-height:1.5;border-radius:0 6px 6px 0;\">" + texto + "</div>";
    }

    /** Monograma SVG embebido como data URI: no requiere red, no se bloquea en Gmail. */
    private String monogramaSvg(String idServicio) {
        String inicial = (idServicio == null || idServicio.isEmpty())
                ? "?" : idServicio.substring(0, 1).toUpperCase();
        int hue = Math.abs(idServicio == null ? 0 : idServicio.hashCode()) % 360;
        String bg = "hsl(" + hue + ",50%,92%)";
        String fg = "hsl(" + hue + ",45%,30%)";
        String svg = "<svg xmlns='http://www.w3.org/2000/svg' width='56' height='56' viewBox='0 0 56 56'>"
                + "<rect width='56' height='56' rx='10' fill='" + bg + "'/>"
                + "<text x='28' y='36' text-anchor='middle' font-family='Arial,sans-serif' "
                + "font-size='24' font-weight='700' fill='" + fg + "'>" + inicial + "</text>"
                + "</svg>";
        String base64 = java.util.Base64.getEncoder().encodeToString(svg.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        return "<img src=\"data:image/svg+xml;base64," + base64
                + "\" width=\"56\" height=\"56\" alt=\"" + escape(idServicio == null ? "" : idServicio) + "\" />";
    }

    private String construirTextoPlano(Transaccion tx, String nombreCliente, String legendProducto) {
        StringBuilder sb = new StringBuilder();
        sb.append("Comprobante GestoPago\n");
        sb.append("---------------------\n");
        sb.append("Hola ").append(nombreCliente == null ? "cliente" : nombreCliente).append(",\n\n");
        sb.append("Estado: ").append(tx.getEstado()).append("\n");
        sb.append("Concepto: ").append(tx.getIdProducto()).append("\n");
        sb.append("Servicio: ").append(tx.getIdServicio()).append("\n");
        sb.append("Monto: ").append(formatoMoneda(tx.getMonto(), tx.getMoneda())).append("\n");
        if (tx.getNumAutorizacion() != null && tx.getNumAutorizacion() > 0) {
            sb.append("Autorizacion: ").append(tx.getNumAutorizacion()).append("\n");
        }
        if (tx.getUpc() != null && !tx.getUpc().isBlank()) {
            sb.append("UPC: ").append(tx.getUpc()).append("\n");
        }
        sb.append("Referencia: ").append(tx.getReferenciaOperacion()).append("\n");
        sb.append("Fecha: ").append(formatearFecha(tx.getFechaConfirmacion() != null
                ? tx.getFechaConfirmacion() : tx.getFechaCreacion())).append("\n");
        if (tx.getTextoProveedor() != null && !tx.getTextoProveedor().isBlank()) {
            sb.append("Motivo: ").append(tx.getTextoProveedor()).append("\n");
        }
        sb.append("\n");
        if (legendProducto != null && !legendProducto.isBlank()) {
            sb.append(legendProducto).append("\n\n");
        }
        sb.append(LEYENDA_ATENCION).append("\n\n");
        sb.append(LEYENDA_SOPORTE).append("\n");
        return sb.toString();
    }

    private String formatoMoneda(BigDecimal monto, String moneda) {
        if (monto == null) return "$0.00";
        return "$" + monto.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString()
                + (moneda == null ? "" : " " + moneda);
    }

    private String formatearFecha(OffsetDateTime f) {
        if (f == null) return "";
        return f.format(FECHA_FMT);
    }

    /** Escape minimo para evitar inyeccion de HTML desde textos externos. */
    private String escape(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }
}
