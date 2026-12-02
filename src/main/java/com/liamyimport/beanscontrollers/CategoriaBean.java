package com.liamyimport.beanscontrollers;

import com.liamyimport.facade.CategoriaFacade;
import com.liamyimport.facade.interfaces.ICategoriaFacade;
import com.liamyimport.model.Usuario;
import com.liamyimport.model.dto.CategoriaDTO;
import jakarta.annotation.PostConstruct;
import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import jakarta.servlet.http.HttpSession;
import org.primefaces.PrimeFaces;

import java.io.IOException;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

@Named("categoriaBean")
@ViewScoped
public class CategoriaBean implements Serializable {

    private static final long serialVersionUID = 1L;

    private transient ICategoriaFacade categoriaFacade;

    private List<CategoriaDTO> categorias;
    private String criterio;
    private String vistaActiva = "categorias";

    // Campos del formulario (compatibles directamente con el constructor de CategoriaDTO)
    private int id;
    private String nombre;
    private String descripcion;

    // Propiedades del Modal de mensajes/errores
    private String modalTitulo;
    private String modalMensaje;
    private String modalTipo = "exito";

    @PostConstruct
    public void init() {
        categoriaFacade = new CategoriaFacade();
        cargarCategorias();
    }

    private ICategoriaFacade getCategoriaFacade() {
        if (categoriaFacade == null) {
            categoriaFacade = new CategoriaFacade();
        }
        return categoriaFacade;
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

    public void cargarCategorias() {
        try {
            if (criterio != null && !criterio.trim().isEmpty()) {
                CategoriaDTO dtoBusqueda = new CategoriaDTO(0, criterio.trim(), null);
                categorias = getCategoriaFacade().searchCategorias(dtoBusqueda);
            } else {
                categorias = getCategoriaFacade().getCategorias();
            }

            if (categorias == null) {
                categorias = new ArrayList<>();
            }
        } catch (Exception e) {
            e.printStackTrace();
            categorias = new ArrayList<>();
            mostrarModal("Error de consulta", "No se pudieron cargar las categorías.", "error");
        }
    }

    public void limpiarFiltro() {
        this.criterio = null;
        cargarCategorias();
    }

    public void prepararNuevo() {
        this.id = 0;
        this.nombre = null;
        this.descripcion = null;
    }

    public void prepararEdicion(CategoriaDTO cat) {
        if (cat != null) {
            this.id = cat.id();
            this.nombre = cat.nombre();
            this.descripcion = cat.descripcion();
        }
    }

    public void prepararEliminacion(CategoriaDTO cat) {
        if (cat != null) {
            this.id = cat.id();
            this.nombre = cat.nombre();
            this.descripcion = cat.descripcion();
        }
    }

    public void guardarCategoria() {
        if (this.id > 0) {
            actualizarCategoria();
        } else {
            crearCategoria();
        }
    }

    public void crearCategoria() {
        if (this.nombre == null || this.nombre.trim().isEmpty()) {
            mostrarModal("Campo requerido",
                    "Por favor, ingresa el nombre de la categoría antes de guardar.",
                    "error");
            return;
        }

        try {
            String desc = (this.descripcion != null && !this.descripcion.trim().isEmpty()) ? this.descripcion.trim() : "";
            CategoriaDTO dto = new CategoriaDTO(0, this.nombre.trim(), desc);
            getCategoriaFacade().createCategoria(dto);
            cargarCategorias();
            prepararNuevo();

            PrimeFaces.current().executeScript("PF('dlgNuevaCategoria').hide();");
            mostrarModal("Categoría creada", "La categoría se registró correctamente.", "exito");
        } catch (Exception e) {
            e.printStackTrace();
            mostrarModal("Error al crear", "No se pudo crear la categoría.", "error");
        }
    }

    public void actualizarCategoria() {
        if (this.nombre == null || this.nombre.trim().isEmpty()) {
            mostrarModal("Campo requerido",
                    "El nombre de la categoría no puede quedar vacío.",
                    "error");
            return;
        }

        try {
            if (this.id > 0) {
                String desc = (this.descripcion != null && !this.descripcion.trim().isEmpty()) ? this.descripcion.trim() : "";
                CategoriaDTO dto = new CategoriaDTO(this.id, this.nombre.trim(), desc);
                getCategoriaFacade().modifyCategoria(dto);
                cargarCategorias();

                PrimeFaces.current().executeScript("PF('dlgEditarCategoria').hide();");
                mostrarModal("Categoría actualizada", "Los cambios se guardaron correctamente.", "exito");
            }
        } catch (Exception e) {
            e.printStackTrace();
            mostrarModal("Error al actualizar", "No se pudo actualizar la categoría.", "error");
        }
    }

    public void eliminarCategoria(int idCategoria) {
        try {
            if (idCategoria > 0) {
                getCategoriaFacade().deleteCategoria(idCategoria);
                cargarCategorias();
                prepararNuevo();

                mostrarModal("Categoría eliminada", "La categoría se eliminó correctamente.", "exito");
            }
        } catch (Exception e) {
            e.printStackTrace();
            mostrarModal("Error al eliminar", "No se pudo eliminar la categoría.", "error");
        }
    }

    public void eliminarCategoria() {
        eliminarCategoria(this.id);
    }

    private void mostrarModal(String titulo, String mensaje, String tipo) {
        this.modalTitulo = titulo;
        this.modalMensaje = mensaje;
        this.modalTipo = tipo;
        PrimeFaces.current().executeScript("PF('dlgMensajeCategoria').show();");
    }

    public int getTotalCategorias() {
        return categorias != null ? categorias.size() : 0;
    }

    // Getters y Setters
    public List<CategoriaDTO> getCategorias() {
        return categorias;
    }

    public void setCategorias(List<CategoriaDTO> categorias) {
        this.categorias = categorias;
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

    public String getModalTitulo() {
        return modalTitulo;
    }

    public String getModalMensaje() {
        return modalMensaje;
    }

    public String getModalTipo() {
        return modalTipo;
    }
}