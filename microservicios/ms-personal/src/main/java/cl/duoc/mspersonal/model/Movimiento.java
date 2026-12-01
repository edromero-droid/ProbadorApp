package cl.duoc.mspersonal.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/** Cambio de departamento de una persona (F-06 de la app). */
@Entity
@Table(name = "movimientos")
public class Movimiento {

    @Id
    @Column(length = 36)
    private String id;

    @NotBlank(message = "La persona es obligatoria")
    @Column(nullable = false, length = 40)
    private String usuarioUid;

    /** Departamento de origen; null si la persona no tenía departamento. */
    @Column(length = 40)
    private String origenId;

    @Column(length = 40)
    private String destinoId;

    @NotBlank(message = "El tipo es obligatorio")
    @Pattern(regexp = "DIRECTO|CESION|SOLICITUD|JEFATURA", message = "Tipo de movimiento no válido")
    @Column(nullable = false, length = 20)
    private String tipo;

    @NotNull(message = "La hora es obligatoria")
    @Column(nullable = false)
    private Long hora;

    @NotBlank(message = "El autor es obligatorio")
    @Column(nullable = false, length = 40)
    private String autorUid;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getUsuarioUid() { return usuarioUid; }
    public void setUsuarioUid(String usuarioUid) { this.usuarioUid = usuarioUid; }
    public String getOrigenId() { return origenId; }
    public void setOrigenId(String origenId) { this.origenId = origenId; }
    public String getDestinoId() { return destinoId; }
    public void setDestinoId(String destinoId) { this.destinoId = destinoId; }
    public String getTipo() { return tipo; }
    public void setTipo(String tipo) { this.tipo = tipo; }
    public Long getHora() { return hora; }
    public void setHora(Long hora) { this.hora = hora; }
    public String getAutorUid() { return autorUid; }
    public void setAutorUid(String autorUid) { this.autorUid = autorUid; }
}
