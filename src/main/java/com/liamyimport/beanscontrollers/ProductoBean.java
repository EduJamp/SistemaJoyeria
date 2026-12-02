package com.liamyimport.beanscontrollers;

import com.liamyimport.facade.CategoriaFacade;
import com.liamyimport.facade.ProductoFacade;
import com.liamyimport.facade.interfaces.ICategoriaFacade;
import com.liamyimport.facade.interfaces.IProductoFacade;
import com.liamyimport.model.Categoria;
import com.liamyimport.model.Usuario;
import com.liamyimport.model.dto.CategoriaDTO;
import com.liamyimport.model.dto.ProductoDTO;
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
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

@Named("productoBean")
@ViewScoped
public class ProductoBean implements Serializable {

    private static final long serialVersionUID = 1L;

    private transient IProductoFacade facade;
    private transient ICategoriaFacade categoriaFacade;

    private List<ProductoDTO> productos;
    private List<CategoriaDTO> categorias;
    private String criterio;
    private String error;
    private String vistaActiva = "productos";

    // Campos del formulario de Producto
    private Integer idProducto;
    private String codigoBarras;
    private String nombre;
    private String descripcion;
    private String imagen;
    private Double precioUnidad;
    private Double precio3;
    private Double precio6;
    private Double precio12;
    private Double precioPaquete;
    private String estado = "activo";
    private Integer idCategoria;
    private Integer cantidad;

    @PostConstruct
    public void init() {
        facade = new ProductoFacade();
        categoriaFacade = new CategoriaFacade();
        cargarProductos();
    }

    private IProductoFacade getFacade() {
        if (facade == null) {
            facade = new ProductoFacade();
        }
        return facade;
    }

    private ICategoriaFacade getCategoriaFacade() {
        if (categoriaFacade == null) {
            categoriaFacade = new CategoriaFacade();
        }
        return categoriaFacade;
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
                        this.vistaActiva = "productos";
                        return "/view/admin_vista.xhtml?faces-redirect=true";
                    case VENDEDOR:
                        this.vistaActiva = "productos";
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

    // Lógica exacta de carga y búsqueda en doGet
    public void cargarProductos() {
        this.error = null;
        try {
            if (criterio != null && !criterio.trim().isEmpty()) {
                ProductoDTO searchDto = new ProductoDTO();
                searchDto.setNombre(criterio);
                productos = getFacade().searchProducts(searchDto);
            } else {
                productos = getFacade().getAllProducts();
            }

            if (productos == null) {
                productos = new ArrayList<>();
            }

            categorias = getCategoriaFacade().getCategorias();
            if (categorias == null) {
                categorias = new ArrayList<>();
            }

        } catch (SQLException e) {
            e.printStackTrace();
            this.error = "Error al cargar los productos: " + e.getMessage();
            productos = new ArrayList<>();
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_ERROR, "Error", this.error));
        }
    }

    public void limpiarFiltro() {
        this.criterio = null;
        cargarProductos();
    }

    // Prepara el formulario limpio antes de abrir el modal de registro
    public void prepararNuevo() {
        this.idProducto = null;
        this.codigoBarras = null;
        this.nombre = null;
        this.descripcion = null;
        this.imagen = null;
        this.precioUnidad = null;
        this.precio3 = null;
        this.precio6 = null;
        this.precio12 = null;
        this.precioPaquete = null;
        this.estado = "activo";
        this.idCategoria = null;
        this.cantidad = null;
    }

    // Carga los datos del producto seleccionado antes de abrir el modal de edición
    public void prepararEdicion(ProductoDTO prod) {
        if (prod != null) {
            this.idProducto = prod.getId();
            this.codigoBarras = prod.getCodigoBarras();
            this.nombre = prod.getNombre();
            this.descripcion = prod.getDescripcion();
            this.imagen = prod.getImagen();
            this.precioUnidad = prod.getPrecioUnidad();
            this.precio3 = prod.getPrecioX3();
            this.precio6 = prod.getPrecioX6();
            this.precio12 = prod.getPrecioX12();
            this.precioPaquete = prod.getPrecioPaquete();
            this.estado = (prod.getEstado() != null) ? prod.getEstado().name() : "activo";
            this.idCategoria = (prod.getCategoria() != null) ? prod.getCategoria().getId() : null;
            this.cantidad = prod.getCantidad();
        }
    }

    // Acción unificada por si usas un solo modal para crear y editar
    public void guardarProducto() {
        if (this.idProducto != null && this.idProducto > 0) {
            actualizarProducto();
        } else {
            crearProducto();
        }
    }

    // Equivalente a accion = "crear"
    public void crearProducto() {
        try {
            ProductoDTO dto = construirProductoDTO();

            ExternalContext ec = FacesContext.getCurrentInstance().getExternalContext();
            HttpSession session = (HttpSession) ec.getSession(false);
            if (session != null && session.getAttribute("usuarioLogueado") != null) {
                dto.setIdSede(1);
            }

            getFacade().addProduct(dto);
            cargarProductos();
            prepararNuevo();

            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_INFO, "Éxito", "Producto registrado correctamente."));
        } catch (SQLException e) {
            e.printStackTrace();
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_ERROR, "Error", "No se pudo registrar el producto: " + e.getMessage()));
        }
    }

    // Equivalente a accion = "actualizar"
    public void actualizarProducto() {
        try {
            ProductoDTO dto = construirProductoDTO();

            if (this.idProducto != null && this.idProducto > 0) {
                dto.setId(this.idProducto);
            }

            ExternalContext ec = FacesContext.getCurrentInstance().getExternalContext();
            HttpSession session = (HttpSession) ec.getSession(false);
            if (session != null && session.getAttribute("usuarioLogueado") != null) {
                dto.setIdSede(1);
            }

            getFacade().updateProduct(dto);
            cargarProductos();

            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_INFO, "Éxito", "Producto actualizado correctamente."));
        } catch (SQLException e) {
            e.printStackTrace();
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_ERROR, "Error", "No se pudo actualizar el producto: " + e.getMessage()));
        }
    }

    // Equivalente a accion = "eliminar"
    public void eliminarProducto(int id) {
        try {
            if (id > 0) {
                getFacade().deleteProduct(id);
                cargarProductos();

                FacesContext.getCurrentInstance().addMessage(null,
                        new FacesMessage(FacesMessage.SEVERITY_INFO, "Eliminado", "Producto eliminado correctamente."));
            }
        } catch (SQLException e) {
            e.printStackTrace();
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_ERROR, "Error", "No se pudo eliminar el producto: " + e.getMessage()));
        }
    }

    // Sobrecarga sin parámetros por si confirmas desde un modal tras seleccionar el producto
    public void eliminarProducto() {
        if (this.idProducto != null) {
            eliminarProducto(this.idProducto);
        }
    }

    // Lógica exacta de extraerProductoDelFormulario
    private ProductoDTO construirProductoDTO() {
        ProductoDTO dto = new ProductoDTO();

        dto.setCodigoBarras(this.codigoBarras);
        dto.setNombre(this.nombre);
        dto.setDescripcion(this.descripcion);
        dto.setImagen(this.imagen);

        if (this.precioUnidad != null) dto.setPrecioUnidad(this.precioUnidad);
        if (this.precio3 != null) dto.setPrecioX3(this.precio3);
        if (this.precio6 != null) dto.setPrecioX6(this.precio6);
        if (this.precio12 != null) dto.setPrecioX12(this.precio12);
        if (this.precioPaquete != null) dto.setPrecioPaquete(this.precioPaquete);

        if (this.estado != null && !this.estado.isEmpty()) {
            dto.setEstado(State.valueOf(this.estado.toLowerCase()));
        }

        if (this.idCategoria != null && this.idCategoria > 0) {
            Categoria cat = new Categoria();
            cat.setId(this.idCategoria);
            dto.setCategoria(cat);
        }

        if (this.cantidad != null) {
            dto.setCantidad(this.cantidad);
        }

        return dto;
    }

    public long getTotalProductosActivos() {
        if (productos == null || productos.isEmpty()) {
            return 0L;
        }
        return productos.stream()
                .filter(pr -> pr != null && pr.getEstado() != null
                        && pr.getEstado().name().equalsIgnoreCase("activo"))
                .count();
    }

    public long getTotalProductosStockBajo() {
        if (productos == null || productos.isEmpty()) {
            return 0L;
        }
        return productos.stream()
                .filter(pr -> pr != null && pr.getCantidad() <= 5)
                .count();
    }

    public double getValorTotalInventario() {
        if (productos == null || productos.isEmpty()) {
            return 0.0;
        }
        double total = 0.0;
        for (ProductoDTO pr : productos) {
            if (pr != null) {
                double precio = pr.getPrecioUnidad();
                int cant = pr.getCantidad();
                total += precio * cant;
            }
        }
        return total;
    }

    public List<ProductoDTO> getProductos() {
        return productos;
    }

    public void setProductos(List<ProductoDTO> productos) {
        this.productos = productos;
    }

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

    public String getError() {
        return error;
    }

    public void setError(String error) {
        this.error = error;
    }

    public String getVistaActiva() {
        return vistaActiva;
    }

    public void setVistaActiva(String vistaActiva) {
        this.vistaActiva = vistaActiva;
    }

    public Integer getIdProducto() {
        return idProducto;
    }

    public void setIdProducto(Integer idProducto) {
        this.idProducto = idProducto;
    }

    public String getCodigoBarras() {
        return codigoBarras;
    }

    public void setCodigoBarras(String codigoBarras) {
        this.codigoBarras = codigoBarras;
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

    public String getImagen() {
        return imagen;
    }

    public void setImagen(String imagen) {
        this.imagen = imagen;
    }

    public Double getPrecioUnidad() {
        return precioUnidad;
    }

    public void setPrecioUnidad(Double precioUnidad) {
        this.precioUnidad = precioUnidad;
    }

    public Double getPrecio3() {
        return precio3;
    }

    public void setPrecio3(Double precio3) {
        this.precio3 = precio3;
    }

    public Double getPrecio6() {
        return precio6;
    }

    public void setPrecio6(Double precio6) {
        this.precio6 = precio6;
    }

    public Double getPrecio12() {
        return precio12;
    }

    public void setPrecio12(Double precio12) {
        this.precio12 = precio12;
    }

    public Double getPrecioPaquete() {
        return precioPaquete;
    }

    public void setPrecioPaquete(Double precioPaquete) {
        this.precioPaquete = precioPaquete;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public Integer getIdCategoria() {
        return idCategoria;
    }

    public void setIdCategoria(Integer idCategoria) {
        this.idCategoria = idCategoria;
    }

    public Integer getCantidad() {
        return cantidad;
    }

    public void setCantidad(Integer cantidad) {
        this.cantidad = cantidad;
    }
}
