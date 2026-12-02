package com.liamyimport.beanscontrollers;

import com.liamyimport.facade.PromocionFacade;
import com.liamyimport.facade.SedeFacade;
import com.liamyimport.facade.interfaces.IPromocionFacade;
import com.liamyimport.facade.interfaces.ISedeFacade;
import com.liamyimport.model.Usuario;
import com.liamyimport.model.dto.PromocionDTO;
import com.liamyimport.model.dto.SedeDTO;
import com.liamyimport.util.enums.StatePromotion;
import jakarta.annotation.PostConstruct;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.io.Serializable;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Named("promocionBean")
@ViewScoped
public class PromocionBean implements Serializable {

    private static final long serialVersionUID = 1L;

    private static final String COLOR_FONDO_DEFAULT = "linear-gradient(135deg, #475569, #1e293b)";

    private transient IPromocionFacade promocionFacade;
    private transient ISedeFacade sedeFacade;

    private List<PromocionDTO> promociones;
    private List<SedeDTO> sedes;
    private String criterio;
    private String vistaActiva = "promociones";

    // Campos del formulario de Promoción
    private int id;
    private String nombre;
    private String descripcion;
    private LocalDate fechaInicio;
    private LocalDate fechaFin;
    private Double porcentajeDescuento;
    private String colorFondo;
    private Integer sede;
    private boolean promocionActiva;

    @PostConstruct
    public void init() {
        promocionFacade = new PromocionFacade();
        sedeFacade = new SedeFacade();
        cargarPromociones();
    }

    private IPromocionFacade getPromocionFacade() {
        if (promocionFacade == null) {
            promocionFacade = new PromocionFacade();
        }
        return promocionFacade;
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

    public void cargarPromociones() {
        try {
            if (criterio != null && !criterio.trim().isEmpty()) {
                PromocionDTO dtoBusqueda = new PromocionDTO(0, criterio, null, null, null, null, 0.0, null, 0);
                promociones = getPromocionFacade().searchPromocion(dtoBusqueda);
            } else {
                promociones = getPromocionFacade().getAllPromociones();
            }

            if (promociones == null) {
                promociones = new ArrayList<>();
            }

            sedes = getSedeFacade().getSedes();
            if (sedes == null) {
                sedes = new ArrayList<>();
            }
        } catch (Exception e) {
            e.printStackTrace();
            promociones = new ArrayList<>();
            sedes = new ArrayList<>();
        }
    }

    public void limpiarFiltro() {
        this.criterio = null;
        cargarPromociones();
    }

    public void prepararNuevo() {
        this.id = 0;
        this.nombre = null;
        this.descripcion = null;
        this.fechaInicio = null;
        this.fechaFin = null;
        this.porcentajeDescuento = null;
        this.colorFondo = COLOR_FONDO_DEFAULT;
        this.sede = (sedes != null && !sedes.isEmpty()) ? sedes.get(0).getId() : null;
        this.promocionActiva = true;
    }

    public void prepararEdicion(PromocionDTO promo) {
        if (promo != null) {
            this.id = promo.idPromocion();
            this.nombre = promo.nombre();
            this.descripcion = promo.descripcion();
            this.fechaInicio = promo.fechaInicio();
            this.fechaFin = promo.fechaFin();
            this.porcentajeDescuento = promo.porcentajeDescuento();
            this.colorFondo = promo.colorFondo();
            this.sede = promo.sede();
            this.promocionActiva = (promo.estado() != null && promo.estado() == StatePromotion.activo);
        }
    }

    public void guardarPromocion() {
        if (this.id > 0) {
            actualizarPromocion();
        } else {
            crearPromocion();
        }
    }

    public void crearPromocion() {
        try {
            PromocionDTO dto = construirPromocionDTO(0);
            getPromocionFacade().addPromocion(dto);
            cargarPromociones();
            prepararNuevo();

            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_INFO, "Éxito", "Promoción creada correctamente."));
        } catch (Exception e) {
            e.printStackTrace();
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_ERROR, "Error", "No se pudo crear la promoción."));
        }
    }

    public void actualizarPromocion() {
        try {
            if (this.id > 0) {
                PromocionDTO dto = construirPromocionDTO(this.id);
                getPromocionFacade().updatePromocion(dto);
                cargarPromociones();

                FacesContext.getCurrentInstance().addMessage(null,
                        new FacesMessage(FacesMessage.SEVERITY_INFO, "Éxito", "Promoción actualizada correctamente."));
            }
        } catch (Exception e) {
            e.printStackTrace();
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_ERROR, "Error", "No se pudo actualizar la promoción."));
        }
    }

    public void eliminarPromocion(int idPromocion) {
        try {
            if (idPromocion > 0) {
                getPromocionFacade().deletePromocion(idPromocion);
                cargarPromociones();

                FacesContext.getCurrentInstance().addMessage(null,
                        new FacesMessage(FacesMessage.SEVERITY_INFO, "Eliminado", "Promoción eliminada correctamente."));
            }
        } catch (Exception e) {
            e.printStackTrace();
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_ERROR, "Error", "No se pudo eliminar la promoción."));
        }
    }

    public void eliminarPromocion() {
        eliminarPromocion(this.id);
    }

    private PromocionDTO construirPromocionDTO(int idPromocion) {
        StatePromotion estado = this.promocionActiva ? StatePromotion.activo : StatePromotion.inactivo;

        double porcentaje = (this.porcentajeDescuento != null) ? this.porcentajeDescuento : 0.0;

        int sedeId = 0;
        if (this.sede != null && this.sede > 0) {
            sedeId = this.sede;
        } else if (this.sedes != null && !this.sedes.isEmpty()) {
            sedeId = this.sedes.get(0).getId();
        }

        String color = (this.colorFondo == null || this.colorFondo.trim().isEmpty())
                ? COLOR_FONDO_DEFAULT
                : this.colorFondo;

        return new PromocionDTO(
                idPromocion,
                this.nombre,
                estado,
                this.descripcion,
                this.fechaInicio,
                this.fechaFin,
                porcentaje,
                color,
                sedeId
        );
    }

    public List<PromocionDTO> getPromocionesActivas() {
        if (promociones == null || promociones.isEmpty()) {
            return new ArrayList<>();
        }
        return promociones.stream()
                .filter(p -> p != null && p.estado() == StatePromotion.activo)
                .toList();
    }

    public List<PromocionDTO> getPromociones() {
        return promociones;
    }

    public void setPromociones(List<PromocionDTO> promociones) {
        this.promociones = promociones;
    }

    public List<SedeDTO> getSedes() {
        return sedes;
    }

    public void setSedes(List<SedeDTO> sedes) {
        this.sedes = sedes;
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

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public LocalDate getFechaInicio() {
        return fechaInicio;
    }

    public void setFechaInicio(LocalDate fechaInicio) {
        this.fechaInicio = fechaInicio;
    }

    public LocalDate getFechaFin() {
        return fechaFin;
    }

    public void setFechaFin(LocalDate fechaFin) {
        this.fechaFin = fechaFin;
    }

    public Double getPorcentajeDescuento() {
        return porcentajeDescuento;
    }

    public void setPorcentajeDescuento(Double porcentajeDescuento) {
        this.porcentajeDescuento = porcentajeDescuento;
    }

    public String getColorFondo() {
        return colorFondo;
    }

    public void setColorFondo(String colorFondo) {
        this.colorFondo = colorFondo;
    }

    public Integer getSede() {
        return sede;
    }

    public void setSede(Integer sede) {
        this.sede = sede;
    }

    public boolean isPromocionActiva() {
        return promocionActiva;
    }

    public void setPromocionActiva(boolean promocionActiva) {
        this.promocionActiva = promocionActiva;
    }
}