package cl.duoc.msincidencias.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Incidencia reportada por el personal sobre un probador (F-04 de la app). */
@Entity
@Table(name = "incidencias")
public class Incidencia {

    /** La app genera el id (UUID); si no viene, lo asigna el servicio. */
    @Id
    @Column(length = 36)
    private String id;

    @NotBlank(message = "El probador es obligatorio")
    @Column(nullable = false, length = 40)
    private String probadorId;

    @NotBlank(message = "El tipo es obligatorio")
    @Pattern(regexp = "PROBADOR_DANADO|PROBADOR_SUCIO|OTRO", message = "Tipo de incidencia no válido")
    @Column(nullable = false, length = 20)
    private String tipo;

    @NotBlank(message = "La descripción es obligatoria")
    @Size(min = 10, max = 200, message = "La descripción debe tener entre 10 y 200 caracteres")
    @Column(nullable = false, length = 200)
    private String descripcion;

    @Column(length = 500)
    private String fotoUri;

    @NotBlank(message = "El usuario es obligatorio")
    @Column(nullable = false, length = 40)
    private String usuarioUid;

    @NotNull(message = "La fecha es obligatoria")
    @Column(nullable = false)
    private Long fecha;

    @Column(nullable = false)
    private Boolean abierta = true;

    private Long cierre;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getProbadorId() { return probadorId; }
    public void setProbadorId(String probadorId) { this.probadorId = probadorId; }
    public String getTipo() { return tipo; }
    public void setTipo(String tipo) { this.tipo = tipo; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public String getFotoUri() { return fotoUri; }
    public void setFotoUri(String fotoUri) { this.fotoUri = fotoUri; }
    public String getUsuarioUid() { return usuarioUid; }
    public void setUsuarioUid(String usuarioUid) { this.usuarioUid = usuarioUid; }
    public Long getFecha() { return fecha; }
    public void setFecha(Long fecha) { this.fecha = fecha; }
    public Boolean getAbierta() { return abierta; }
    public void setAbierta(Boolean abierta) { this.abierta = abierta; }
    public Long getCierre() { return cierre; }
    public void setCierre(Long cierre) { this.cierre = cierre; }
}
