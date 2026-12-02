package com.liamyimport.beanscontrollers;

import com.liamyimport.facade.UsuarioFacade;
import com.liamyimport.facade.interfaces.IUsuarioFacade;
import com.liamyimport.mapper.UsuarioMapper;
import com.liamyimport.model.Usuario;
import com.liamyimport.model.dto.UsuarioDTO;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.SessionScoped;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Named;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.io.Serializable;
import java.util.List;

@Named("loginBean")
@SessionScoped
public class LoginBean implements Serializable {

    private static final long serialVersionUID = 1L;

    private transient IUsuarioFacade usuarioFacade;

    private String nombreUsuario;
    private String password;
    private Usuario usuarioLogueado;

    private boolean error;
    private String mensajeError;

    @PostConstruct
    public void init() {
        usuarioFacade = new UsuarioFacade();
    }

    private IUsuarioFacade getUsuarioFacade() {
        if (usuarioFacade == null) {
            usuarioFacade = new UsuarioFacade();
        }
        return usuarioFacade;
    }

    // Equivalente a doGet de SvLogin: limpia el estado de error al entrar o recargar la vista
    public void limpiarEstadoInicial() {
        if (!FacesContext.getCurrentInstance().isPostback()) {
            this.error = false;
            this.mensajeError = null;
        }
    }

    // Lógica exacta de SvLogin (doPost)
    public String iniciarSesion() {
        this.error = false;
        this.mensajeError = null;
        Usuario usuarioAutenticado = null;

        try {
            List<UsuarioDTO> listaDTOs = getUsuarioFacade().getAllUsers();

            if (listaDTOs != null) {
                for (UsuarioDTO dto : listaDTOs) {
                    if (dto.getNombreUsuario() != null &&
                            dto.getNombreUsuario().equals(nombreUsuario) &&
                            dto.getPassword() != null &&
                            dto.getPassword().equals(password)) {

                        usuarioAutenticado = UsuarioMapper.toEntity(dto);
                        break;
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        ExternalContext ec = FacesContext.getCurrentInstance().getExternalContext();

        if (usuarioAutenticado != null) {
            this.usuarioLogueado = usuarioAutenticado;
            this.password = null;

            HttpSession sesion = (HttpSession) ec.getSession(true);
            sesion.setAttribute("usuarioLogueado", usuarioAutenticado);

            String rutaDestino = "/index";
            if (usuarioAutenticado.getRol() != null) {
                switch (usuarioAutenticado.getRol()) {
                    case ADMINISTRADOR:
                        rutaDestino = "/view/admin_vista";
                        break;
                    case VENDEDOR:
                        rutaDestino = "/view/vendedor_vista";
                        break;
                    case CAJERO:
                        rutaDestino = "/view/cajero_vista";
                        break;
                    default:
                        rutaDestino = "/index";
                        break;
                }
            }

            try {
                // Redirige a .xhtml si la vista ya fue migrada, o a .jsp mientras siga pendiente
                String extension = (ec.getResource(rutaDestino + ".xhtml") != null) ? ".xhtml" : ".jsp";
                ec.redirect(ec.getRequestContextPath() + rutaDestino + extension);
            } catch (IOException e) {
                e.printStackTrace();
            }
            return null;

        } else {
            this.error = true;
            this.mensajeError = "El usuario o la contraseña no coinciden.";
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_ERROR, "Error", this.mensajeError));
            return null;
        }
    }

    public String cerrarSesion() {
        ExternalContext ec = FacesContext.getCurrentInstance().getExternalContext();
        HttpSession sesion = (HttpSession) ec.getSession(false);

        if (sesion != null) {
            sesion.invalidate();
        }

        this.usuarioLogueado = null;
        this.nombreUsuario = null;
        this.password = null;
        this.error = false;
        this.mensajeError = null;

        try {
            ec.redirect(ec.getRequestContextPath() + "/index.xhtml");
        } catch (IOException e) {
            e.printStackTrace();
        }
        return null;
    }

    // Getters y Setters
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

    public Usuario getUsuarioLogueado() {
        return usuarioLogueado;
    }

    public void setUsuarioLogueado(Usuario usuarioLogueado) {
        this.usuarioLogueado = usuarioLogueado;
    }

    public boolean isError() {
        return error;
    }

    public void setError(boolean error) {
        this.error = error;
    }

    public String getMensajeError() {
        return mensajeError;
    }

    public void setMensajeError(String mensajeError) {
        this.mensajeError = mensajeError;
    }
}