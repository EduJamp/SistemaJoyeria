package com.liamyimport.beanscontrollers;

import com.liamyimport.facade.EmpleadoFacade;
import com.liamyimport.facade.UsuarioFacade;
import com.liamyimport.facade.interfaces.IEmpleadoFacade;
import com.liamyimport.facade.interfaces.IUsuarioFacade;
import com.liamyimport.model.Usuario;
import com.liamyimport.model.dto.EmpleadoDTO;
import com.liamyimport.model.dto.UsuarioDTO;
import com.liamyimport.util.enums.Rol;
import jakarta.annotation.PostConstruct;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

@Named("usuarioBean")
@ViewScoped
public class UsuarioBean implements Serializable {

    private static final long serialVersionUID = 1L;

    private transient IUsuarioFacade usuarioFacade;
    private transient IEmpleadoFacade empleadoFacade;

    private List<UsuarioDTO> usuarios;
    private List<EmpleadoDTO> empleados;
    private String criterio;
    private String vistaActiva = "usuarios";

    // Campos del formulario de Usuario
    private Integer idUsuario;
    private String nombreUsuario;
    private String password;
    private String rol;
    private Integer idEmpleado;

    @PostConstruct
    public void init() {
        usuarioFacade = new UsuarioFacade();
        empleadoFacade = new EmpleadoFacade();
        cargarUsuarios();
    }

    private IUsuarioFacade getUsuarioFacade() {
        if (usuarioFacade == null) {
            usuarioFacade = new UsuarioFacade();
        }
        return usuarioFacade;
    }

    private IEmpleadoFacade getEmpleadoFacade() {
        if (empleadoFacade == null) {
            empleadoFacade = new EmpleadoFacade();
        }
        return empleadoFacade;
    }

    // Equivalente a la validación de sesión en doGet
    public void verificarSesion() {
        ExternalContext ec = FacesContext.getCurrentInstance().getExternalContext();
        HttpSession session = (HttpSession) ec.getSession(false);

        if (session == null || session.getAttribute("usuarioLogueado") == null) {
            try {
                ec.redirect(ec.getRequestContextPath() + "/index.xhtml");
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    // Lógica exacta de redirección por rol en doGet
    public String obtenerVistaPorRol() {
        ExternalContext ec = FacesContext.getCurrentInstance().getExternalContext();
        HttpSession session = (HttpSession) ec.getSession(false);

        if (session != null && session.getAttribute("usuarioLogueado") != null) {
            Usuario userLogueado = (Usuario) session.getAttribute("usuarioLogueado");
            if (userLogueado.getRol() != null) {
                switch (userLogueado.getRol()) {
                    case ADMINISTRADOR:
                        return "/view/admin_vista.xhtml?faces-redirect=true";
                    default:
                        return userLogueado.getRol().name().equals("VENDEDOR")
                                ? "/view/vendedor_vista.xhtml?faces-redirect=true"
                                : "/view/cajero_vista.xhtml?faces-redirect=true";
                }
            }
        }
        return "/index.xhtml?faces-redirect=true";
    }

    // Lógica exacta de búsqueda y carga de listas en doGet
    public void cargarUsuarios() {
        try {
            if (criterio != null && !criterio.trim().isEmpty()) {
                UsuarioDTO searchDto = new UsuarioDTO();
                searchDto.setNombreUsuario(criterio);
                usuarios = getUsuarioFacade().searchUsers(searchDto);
            } else {
                usuarios = getUsuarioFacade().getAllUsers();
            }

            if (usuarios == null) {
                usuarios = new ArrayList<>();
            }

            // Lista de empleados en formato DTO para el selector del modal
            empleados = getEmpleadoFacade().getAllEmployees();
            if (empleados == null) {
                empleados = new ArrayList<>();
            }
        } catch (Exception e) {
            e.printStackTrace();
            usuarios = new ArrayList<>();
            empleados = new ArrayList<>();
        }
    }

    public void limpiarFiltro() {
        this.criterio = null;
        cargarUsuarios();
    }

    // Prepara el formulario limpio antes de abrir el modal de registro
    public void prepararNuevo() {
        this.idUsuario = null;
        this.nombreUsuario = null;
        this.password = null;
        this.rol = null;
        this.idEmpleado = null;
    }

    // Carga los datos del usuario elegido antes de abrir el modal de edición
    public void prepararEdicion(UsuarioDTO user) {
        if (user != null) {
            this.idUsuario = user.getIdUsuario();
            this.nombreUsuario = user.getNombreUsuario();
            this.password = user.getPassword();
            this.rol = (user.getRol() != null) ? user.getRol().name() : null;
            this.idEmpleado = user.getIdEmpleado();
        }
    }

    // Acción unificada por si usas un solo modal para crear y editar
    public void guardarUsuario() {
        if (this.idUsuario != null && this.idUsuario > 0) {
            actualizarUsuario();
        } else {
            crearUsuario();
        }
    }

    // Equivalente exacto a accion = "crear"
    public void crearUsuario() {
        try {
            UsuarioDTO dto = construirUsuarioDTO();
            if (dto != null) {
                getUsuarioFacade().addUser(dto);
                cargarUsuarios();
                prepararNuevo();

                FacesContext.getCurrentInstance().addMessage(null,
                        new FacesMessage(FacesMessage.SEVERITY_INFO, "Éxito", "Usuario creado correctamente."));
            }
        } catch (Exception e) {
            e.printStackTrace();
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_ERROR, "Error", "No se pudo crear el usuario."));
        }
    }

    // Equivalente exacto a accion = "actualizar"
    public void actualizarUsuario() {
        try {
            UsuarioDTO dto = construirUsuarioDTO();
            if (dto != null) {
                if (this.idUsuario != null && this.idUsuario > 0) {
                    dto.setIdUsuario(this.idUsuario);
                }
                getUsuarioFacade().updateUser(dto);
                cargarUsuarios();

                FacesContext.getCurrentInstance().addMessage(null,
                        new FacesMessage(FacesMessage.SEVERITY_INFO, "Éxito", "Usuario actualizado correctamente."));
            }
        } catch (Exception e) {
            e.printStackTrace();
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_ERROR, "Error", "No se pudo actualizar el usuario."));
        }
    }

    // Equivalente exacto a accion = "eliminar"
    public void eliminarUsuario(int id) {
        try {
            if (id > 0) {
                getUsuarioFacade().deleteUser(id);
                cargarUsuarios();

                FacesContext.getCurrentInstance().addMessage(null,
                        new FacesMessage(FacesMessage.SEVERITY_INFO, "Eliminado", "Usuario eliminado correctamente."));
            }
        } catch (Exception e) {
            e.printStackTrace();
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_ERROR, "Error", "No se pudo eliminar el usuario."));
        }
    }

    // Sobrecarga sin parámetros por si confirmas desde un modal tras seleccionar el usuario
    public void eliminarUsuario() {
        if (this.idUsuario != null) {
            eliminarUsuario(this.idUsuario);
        }
    }

    // Lógica exacta de extraerUsuarioDelFormulario
    private UsuarioDTO construirUsuarioDTO() {
        try {
            UsuarioDTO dto = new UsuarioDTO();

            dto.setNombreUsuario(this.nombreUsuario);
            dto.setPassword(this.password);

            if (this.rol != null && !this.rol.isEmpty()) {
                dto.setRol(Rol.valueOf(this.rol));
            }

            if (this.idEmpleado != null) {
                dto.setIdEmpleado(this.idEmpleado);
            }

            return dto;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    // Helper para poblar <p:selectOneMenu> con los valores del enum Rol
    public Rol[] getRoles() {
        return Rol.values();
    }

    // Getters y Setters
    public List<UsuarioDTO> getUsuarios() {
        return usuarios;
    }

    public void setUsuarios(List<UsuarioDTO> usuarios) {
        this.usuarios = usuarios;
    }

    public List<EmpleadoDTO> getEmpleados() {
        return empleados;
    }

    public void setEmpleados(List<EmpleadoDTO> empleados) {
        this.empleados = empleados;
    }

    public String getCriterio() {
        return criterio;
    }

    public void setCriterio(String criterio) {
        this.criterio = criterio;
    }

    public String getVistaActiva() {
        return vistaActiva;
    }

    public void setVistaActiva(String vistaActiva) {
        this.vistaActiva = vistaActiva;
    }

    public Integer getIdUsuario() {
        return idUsuario;
    }

    public void setIdUsuario(Integer idUsuario) {
        this.idUsuario = idUsuario;
    }

    public String getNombreUsuario() {
        return nombreUsuario;
    }

    public void setNombreUsuario(String nombreUsuario) {
        this.nombreUsuario = nombreUsuario;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getRol() {
        return rol;
    }

    public void setRol(String rol) {
        this.rol = rol;
    }

    public Integer getIdEmpleado() {
        return idEmpleado;
    }

    public void setIdEmpleado(Integer idEmpleado) {
        this.idEmpleado = idEmpleado;
    }
}
