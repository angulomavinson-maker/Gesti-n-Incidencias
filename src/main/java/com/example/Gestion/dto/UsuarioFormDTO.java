package com.example.Gestion.dto;

import com.example.Gestion.entity.Usuario;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class UsuarioFormDTO {

    private Integer id;

    @NotBlank(message = "El nombre completo es obligatorio.")
    @Size(min = 2, max = 100, message = "El nombre debe tener entre 2 y 100 caracteres.")
    private String nombre;

    @NotBlank(message = "El número de documento es obligatorio.")
    @Size(min = 4, max = 20, message = "El documento debe tener entre 4 y 20 caracteres.")
    private String documento;

    @NotBlank(message = "El correo electrónico es obligatorio.")
    @Email(message = "Debe ingresar un correo electrónico válido.")
    @Size(max = 100, message = "El correo no puede superar los 100 caracteres.")
    private String correo;

    @Size(max = 100, message = "La contraseña no puede superar los 100 caracteres.")
    private String clave;

    @NotNull(message = "Debe seleccionar un rol.")
    private Integer rolId;

    private Integer areaAtencionId;

    @NotNull(message = "Debe seleccionar un estado.")
    private Usuario.EstadoUsuario estado = Usuario.EstadoUsuario.ACTIVO;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getDocumento() {
        return documento;
    }

    public void setDocumento(String documento) {
        this.documento = documento;
    }

    public String getCorreo() {
        return correo;
    }

    public void setCorreo(String correo) {
        this.correo = correo;
    }

    public String getClave() {
        return clave;
    }

    public void setClave(String clave) {
        this.clave = clave;
    }

    public Integer getRolId() {
        return rolId;
    }

    public void setRolId(Integer rolId) {
        this.rolId = rolId;
    }

    public Integer getAreaAtencionId() {
        return areaAtencionId;
    }

    public void setAreaAtencionId(Integer areaAtencionId) {
        this.areaAtencionId = areaAtencionId;
    }

    public Usuario.EstadoUsuario getEstado() {
        return estado;
    }

    public void setEstado(Usuario.EstadoUsuario estado) {
        this.estado = estado;
    }
}
