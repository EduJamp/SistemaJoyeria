package com.liamyimport.beanscontrollers;

import com.liamyimport.facade.MetodoPagoFacade;
import com.liamyimport.facade.interfaces.IMetodoPagoFacade;
import com.liamyimport.model.Usuario;
import com.liamyimport.model.dto.MetodoPagoDTO;
import com.liamyimport.util.enums.State;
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

@Named("metodoPagoBean")
@ViewScoped
public class MetodoPagoBean implements Serializable {

    private static final long serialVersionUID = 1L;

    private transient IMetodoPagoFacade metodoPagoFacade;

    private List<MetodoPagoDTO> metodos;
    private String criterio;
    private String vistaActiva = "metodospago";

    // Campos del formulario de Método de Pago
    private int id;
    private String nombre;
    private String estado = "ACTIVO";

    @PostConstruct
    public void init() {
        metodoPagoFacade = new MetodoPagoFacade();
        cargarMetodosPago();
    }

    private IMetodoPagoFacade getMetodoPagoFacade() {
        if (metodoPagoFacade == null) {
            metodoPagoFacade = new MetodoPagoFacade();
        }
        return metodoPagoFacade;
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

    public String obtenerVistaPorRol() {
        ExternalContext ec = FacesContext.getCurrentInstance().getExternalContext();
        HttpSession session = (HttpSession) ec.getSession(false);

        if (session != null && session.getAttribute("usuarioLogueado") != null) {
            Usuario userLogueado = (Usuario) session.getAttribute("usuarioLogueado");
            if (userLogueado.getRol() != null) {
                switch (userLogueado.getRol()) {
                    case ADMINISTRADOR:
                        return "/view/admin_vista.xhtml?faces-redirect=true";
                    case VENDEDOR:
                        return "/view/vendedor_vista.xhtml?faces-redirect=true";
                    case CAJERO:
                        return "/view/cajero_vista.xhtml?faces-redirect=true";
                    default:
                        return "/index.xhtml?faces-redirect=true";
                }
            }
        }
        return "/index.xhtml?faces-redirect=true";
    }

    // Lógica exacta de búsqueda y listado en doGet
    public void cargarMetodosPago() {
        try {
            if (criterio != null && !criterio.trim().isEmpty()) {
                MetodoPagoDTO dtoBusqueda = new MetodoPagoDTO(0, criterio, null);
                metodos = getMetodoPagoFacade().searchMetodoPago(dtoBusqueda);
            } else {
                metodos = getMetodoPagoFacade().getAllMetodoPago();
            }

            if (metodos == null) {
                metodos = new ArrayList<>();
            }
        } catch (Exception e) {
            e.printStackTrace();
            metodos = new ArrayList<>();
        }
    }

    public void limpiarFiltro() {
        this.criterio = null;
        cargarMetodosPago();
    }

    // Prepara el formulario limpio antes de abrir el modal de registro
    public void prepararNuevo() {
        this.id = 0;
        this.nombre = null;
        this.estado = "ACTIVO";
    }

    // Carga los datos de la fila elegida antes de abrir el modal de edición
    public void prepararEdicion(MetodoPagoDTO item) {
        if (item != null) {
            this.id = item.id_metodo_pago();
            this.nombre = item.nombre();
            this.estado = (item.estado() != null && item.estado() == State.inactivo)
                    ? "INACTIVO"
                    : "ACTIVO";
        }
    }

    // Acción unificada por si usas un solo modal para crear y editar
    public void guardarMetodo() {
        if (this.id > 0) {
            actualizarMetodo();
        } else {
            crearMetodo();
        }
    }

    // Equivalente a accion = "crear"
    public void crearMetodo() {
        try {
            State estadoEnum = parsearEstado(this.estado);
            MetodoPagoDTO dto = new MetodoPagoDTO(0, this.nombre, estadoEnum);
            getMetodoPagoFacade().addMetodoPago(dto);
            cargarMetodosPago();
            prepararNuevo();

            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_INFO, "Éxito", "Método de pago creado correctamente."));
        } catch (Exception e) {
            e.printStackTrace();
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_ERROR, "Error", "No se pudo crear el método de pago."));
        }
    }

    // Equivalente a accion = "actualizar"
    public void actualizarMetodo() {
        try {
            if (this.id > 0) {
                State estadoEnum = parsearEstado(this.estado);
                MetodoPagoDTO dto = new MetodoPagoDTO(this.id, this.nombre, estadoEnum);
                getMetodoPagoFacade().updateMetodoPago(dto);
                cargarMetodosPago();

                FacesContext.getCurrentInstance().addMessage(null,
                        new FacesMessage(FacesMessage.SEVERITY_INFO, "Éxito", "Método de pago actualizado correctamente."));
            }
        } catch (Exception e) {
            e.printStackTrace();
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_ERROR, "Error", "No se pudo actualizar el método de pago."));
        }
    }

    // Equivalente a accion = "eliminar"
    public void eliminarMetodo(int idMetodo) {
        try {
            if (idMetodo > 0) {
                getMetodoPagoFacade().deleteMetodoPago(idMetodo);
                cargarMetodosPago();

                FacesContext.getCurrentInstance().addMessage(null,
                        new FacesMessage(FacesMessage.SEVERITY_INFO, "Eliminado", "Método de pago eliminado correctamente."));
            }
        } catch (Exception e) {
            e.printStackTrace();
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_ERROR, "Error", "No se pudo eliminar el método de pago."));
        }
    }

    // Sobrecarga sin parámetros por si confirmas desde un modal tras seleccionar el registro
    public void eliminarMetodo() {
        eliminarMetodo(this.id);
    }

    private State parsearEstado(String estadoStr) {
        State estadoEnum = State.activo;
        if (estadoStr != null && estadoStr.equalsIgnoreCase("INACTIVO")) {
            estadoEnum = State.inactivo;
        }
        return estadoEnum;
    }

    // Getters y Setters
    public List<MetodoPagoDTO> getMetodos() {
        return metodos;
    }

    public void setMetodos(List<MetodoPagoDTO> metodos) {
        this.metodos = metodos;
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

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }
}
