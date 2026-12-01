package cl.duoc.mspersonal.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Solicitud de refuerzo de un departamento a otro (F-07 y F-08 de la app). */
@Entity
@Table(name = "solicitudes_refuerzo")
public class SolicitudRefuerzo {

    @Id
    @Column(length = 36)
    private String id;

    @NotBlank(message = "El solicitante es obligatorio")
    @Column(nullable = false, length = 40)
    private String solicitanteUid;

    @NotBlank(message = "El departamento que pide es obligatorio")
    @Column(nullable = false, length = 40)
    private String departamentoOrigen;

    @NotBlank(message = "El departamento al que se pide es obligatorio")
    @Column(nullable = false, length = 40)
    private String departamentoPedido;

    @NotBlank(message = "El estado es obligatorio")
    @Pattern(regexp = "PENDIENTE|ESCALADA|ACEPTADA|RECHAZADA|CANCELADA", message = "Estado no válido")
    @Column(nullable = false, length = 20)
    private String estado;

    @NotNull(message = "La fecha de creación es obligatoria")
    @Column(nullable = false)
    private Long creada;

    private Long respuesta;

    @Column(length = 40)
    private String respondidaPor;

    @Column(length = 40)
    private String vendedorUid;

    @Size(max = 200, message = "El motivo admite hasta 200 caracteres")
    @Column(length = 200)
    private String motivo;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getSolicitanteUid() { return solicitanteUid; }
    public void setSolicitanteUid(String solicitanteUid) { this.solicitanteUid = solicitanteUid; }
    public String getDepartamentoOrigen() { return departamentoOrigen; }
    public void setDepartamentoOrigen(String departamentoOrigen) { this.departamentoOrigen = departamentoOrigen; }
    public String getDepartamentoPedido() { return departamentoPedido; }
    public void setDepartamentoPedido(String departamentoPedido) { this.departamentoPedido = departamentoPedido; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
    public Long getCreada() { return creada; }
    public void setCreada(Long creada) { this.creada = creada; }
    public Long getRespuesta() { return respuesta; }
    public void setRespuesta(Long respuesta) { this.respuesta = respuesta; }
    public String getRespondidaPor() { return respondidaPor; }
    public void setRespondidaPor(String respondidaPor) { this.respondidaPor = respondidaPor; }
    public String getVendedorUid() { return vendedorUid; }
    public void setVendedorUid(String vendedorUid) { this.vendedorUid = vendedorUid; }
    public String getMotivo() { return motivo; }
    public void setMotivo(String motivo) { this.motivo = motivo; }
}
