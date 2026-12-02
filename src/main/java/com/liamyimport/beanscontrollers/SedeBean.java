package com.liamyimport.beanscontrollers;

import com.liamyimport.facade.SedeFacade;
import com.liamyimport.facade.interfaces.ISedeFacade;
import com.liamyimport.model.Usuario;
import com.liamyimport.model.dto.SedeDTO;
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

@Named("sedeBean")
@ViewScoped
public class SedeBean implements Serializable {

    private static final long serialVersionUID = 1L;

    private transient ISedeFacade sedeFacade;

    private List<SedeDTO> sedesList;
    private String criterio;
    private String vistaActiva = "sedes";

    // Campos del formulario de Sede
    private int id;
    private String nombre;
    private String direccion;
    private String ciudad;
    private String telefono;
    private boolean esPrincipal;
    private String estado = "activo";

    @PostConstruct
    public void init() {
        sedeFacade = new SedeFacade();
        cargarSedes();
    }

    private ISedeFacade getSedeFacade() {
        if (sedeFacade == null) {
            sedeFacade = new SedeFacade();
        }
        return sedeFacade;
    }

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
                        this.vistaActiva = "sedes";
                        return "/view/admin_vista.xhtml?faces-redirect=true";
                    case VENDEDOR:
                        return "/view/vendedor_sedes.xhtml?faces-redirect=true";
                    case CAJERO:
                        return "/view/cajero_sedes.xhtml?faces-redirect=true";
                    default:
                        return "/index.xhtml?faces-redirect=true";
                }
            }
        }
        return "/index.xhtml?faces-redirect=true";
    }

    public void cargarSedes() {
        try {
            if (criterio != null && !criterio.trim().isEmpty()) {
                SedeDTO dto = new SedeDTO();
                dto.setNombre(criterio);
                sedesList = getSedeFacade().searchSedes(dto);
            } else {
                sedesList = getSedeFacade().getSedes();
            }

            if (sedesList == null) {
                sedesList = new ArrayList<>();
            }
        } catch (Exception e) {
            e.printStackTrace();
            sedesList = new ArrayList<>();
        }
    }

    public void limpiarFiltro() {
        this.criterio = null;
        cargarSedes();
    }

    public void prepararNuevo() {
        this.id = 0;
        this.nombre = null;
        this.direccion = null;
        this.ciudad = null;
        this.telefono = null;
        this.esPrincipal = false;
        this.estado = "activo";
    }

    public void prepararEdicion(SedeDTO sede) {
        if (sede != null) {
            this.id = sede.getId();
            this.nombre = sede.getNombre();
            this.direccion = sede.getDireccion();
            this.ciudad = sede.getCiudad();
            this.telefono = sede.getTelefono();
            this.esPrincipal = sede.getEsPrincipal();
            this.estado = (sede.getEstado() != null) ? sede.getEstado().name().toLowerCase() : "activo";
        }
    }

    public void guardarSede() {
        if (this.id > 0) {
            actualizarSede();
        } else {
            crearSede();
        }
    }

    public void crearSede() {
        try {
            SedeDTO dto = construirSedeDTO();
            getSedeFacade().createSede(dto);
            cargarSedes();
            prepararNuevo();

            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_INFO, "Éxito", "Sede creada correctamente."));
        } catch (Exception e) {
            e.printStackTrace();
            String detalle = (e.getCause() != null && e.getCause().getMessage() != null)
                    ? e.getCause().getMessage()
                    : e.getMessage();
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_ERROR, "Error",
                            "No se pudo crear la sede" + (detalle != null ? ": " + detalle : ".")));
        }
    }

    public void actualizarSede() {
        try {
            if (this.id > 0) {
                SedeDTO dto = construirSedeDTO();
                dto.setId(this.id);
                getSedeFacade().modifySede(dto);
                cargarSedes();

                FacesContext.getCurrentInstance().addMessage(null,
                        new FacesMessage(FacesMessage.SEVERITY_INFO, "Éxito", "Sede actualizada correctamente."));
            }
        } catch (Exception e) {
            e.printStackTrace();
            String detalle = (e.getCause() != null && e.getCause().getMessage() != null)
                    ? e.getCause().getMessage()
                    : e.getMessage();
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_ERROR, "Error",
                            "No se pudo actualizar la sede" + (detalle != null ? ": " + detalle : ".")));
        }
    }

    public void eliminarSede(int idSede) {
        try {
            if (idSede > 0) {
                getSedeFacade().deleteSede(idSede);
                cargarSedes();

                FacesContext.getCurrentInstance().addMessage(null,
                        new FacesMessage(FacesMessage.SEVERITY_INFO, "Eliminado", "Sede eliminada correctamente."));
            }
        } catch (Exception e) {
            e.printStackTrace();
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_ERROR, "Error", "No se pudo eliminar la sede."));
        }
    }

    public void eliminarSede() {
        eliminarSede(this.id);
    }

    private SedeDTO construirSedeDTO() {
        SedeDTO dto = new SedeDTO();
        dto.setNombre(this.nombre != null ? this.nombre.trim() : null);
        dto.setDireccion(this.direccion != null ? this.direccion.trim() : null);
        dto.setCiudad(this.ciudad != null ? this.ciudad.trim() : null);
        dto.setTelefono(this.telefono != null ? this.telefono.trim() : null);
        dto.setEsPrincipal(this.esPrincipal);
        dto.setEstado(parsearEstado(this.estado));
        return dto;
    }

    private State parsearEstado(String valor) {
        if (valor == null || valor.trim().isEmpty()) {
            return State.activo;
        }
        String limpio = valor.trim().toLowerCase();
        for (State st : State.values()) {
            if (st.name().equalsIgnoreCase(limpio)) {
                return st;
            }
        }
        return "inactivo".equals(limpio) ? State.inactivo : State.activo;
    }

    public List<SedeDTO> getSedesList() {
        return sedesList;
    }

    public void setSedesList(List<SedeDTO> sedesList) {
        this.sedesList = sedesList;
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

    public String getDireccion() {
        return direccion;
    }

    public void setDireccion(String direccion) {
        this.direccion = direccion;
    }

    public String getCiudad() {
        return ciudad;
    }

    public void setCiudad(String ciudad) {
        this.ciudad = ciudad;
    }

    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(String telefono) {
        this.telefono = telefono;
    }

    public boolean isEsPrincipal() {
        return esPrincipal;
    }

    public void setEsPrincipal(boolean esPrincipal) {
        this.esPrincipal = esPrincipal;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }
}