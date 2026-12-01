package cl.duoc.msincidencias.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Objeto de un cliente encontrado en un probador (F-05 de la app). */
@Entity
@Table(name = "objetos_encontrados")
public class ObjetoEncontrado {

    @Id
    @Column(length = 36)
    private String id;

    @NotBlank(message = "El probador es obligatorio")
    @Column(nullable = false, length = 40)
    private String probadorId;

    @NotBlank(message = "El tipo es obligatorio")
    @Pattern(regexp = "CELULAR|BILLETERA|LLAVES|DOCUMENTO|BOLSO|OTRO", message = "Tipo de objeto no válido")
    @Column(nullable = false, length = 20)
    private String tipo;

    @NotBlank(message = "La descripción es obligatoria")
    @Size(max = 200, message = "La descripción admite hasta 200 caracteres")
    @Column(nullable = false, length = 200)
    private String descripcion;

    @Column(length = 500)
    private String fotoUri;

    @Column(length = 36)
    private String ocupacionId;

    private Integer numero;

    @NotBlank(message = "Quién registra es obligatorio")
    @Column(nullable = false, length = 40)
    private String registradoPor;

    @NotNull(message = "La fecha es obligatoria")
    @Column(nullable = false)
    private Long fecha;

    @Pattern(regexp = "GUARDADO|ENTREGADO|DERIVADO", message = "Estado no válido")
    @Column(nullable = false, length = 20)
    private String estado = "GUARDADO";

    private Long cierre;

    @Column(length = 40)
    private String cerradoPor;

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
    public String getOcupacionId() { return ocupacionId; }
    public void setOcupacionId(String ocupacionId) { this.ocupacionId = ocupacionId; }
    public Integer getNumero() { return numero; }
    public void setNumero(Integer numero) { this.numero = numero; }
    public String getRegistradoPor() { return registradoPor; }
    public void setRegistradoPor(String registradoPor) { this.registradoPor = registradoPor; }
    public Long getFecha() { return fecha; }
    public void setFecha(Long fecha) { this.fecha = fecha; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
    public Long getCierre() { return cierre; }
    public void setCierre(Long cierre) { this.cierre = cierre; }
    public String getCerradoPor() { return cerradoPor; }
    public void setCerradoPor(String cerradoPor) { this.cerradoPor = cerradoPor; }
}
