package com.liamyimport.beanscontrollers;

import com.liamyimport.facade.EmpleadoFacade;
import com.liamyimport.facade.InventarioFacade;
import com.liamyimport.facade.ProductoFacade;
import com.liamyimport.facade.SedeFacade;
import com.liamyimport.facade.interfaces.IEmpleadoFacade;
import com.liamyimport.facade.interfaces.IInventarioFacade;
import com.liamyimport.facade.interfaces.IProductoFacade;
import com.liamyimport.facade.interfaces.ISedeFacade;
import com.liamyimport.model.Usuario;
import com.liamyimport.model.dto.EmpleadoDTO;
import com.liamyimport.model.dto.InventarioDTO;
import com.liamyimport.model.dto.ProductoDTO;
import com.liamyimport.model.dto.SedeDTO;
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
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Named("inventarioBean")
@ViewScoped
public class InventarioBean implements Serializable {

    private static final long serialVersionUID = 1L;

    private transient IInventarioFacade inventarioFacade;
    private transient IProductoFacade productoFacade;
    private transient ISedeFacade sedeFacade;
    private transient IEmpleadoFacade empleadoFacade;

    private List<InventarioDTO> listaInventario;
    private List<SedeDTO> listaSedes;
    private List<EmpleadoDTO> listaEmpleados;

    private String criterio;
    private String vistaActiva = "conteo-productos";

    // Mapa para el conteo masivo en la tabla (clave: idProducto, valor: stockFisico ingresado)
    private Map<Integer, Integer> conteosIngresados = new HashMap<>();

    // Campos del formulario individual (crear / actualizar)
    private Integer idInventario;
    private Integer stockSistema;
    private Integer stockFisico;
    private Integer idProducto;
    private Integer idSede;
    private Integer idEmpleado;
    private String estado = "REGISTRADO";

    @PostConstruct
    public void init() {
        inventarioFacade = new InventarioFacade();
        productoFacade = new ProductoFacade();
        sedeFacade = new SedeFacade();
        empleadoFacade = new EmpleadoFacade();
        cargarDatos();
    }

    private IInventarioFacade getInventarioFacade() {
        if (inventarioFacade == null) {
            inventarioFacade = new InventarioFacade();
        }
        return inventarioFacade;
    }

    private IProductoFacade getProductoFacade() {
        if (productoFacade == null) {
            productoFacade = new ProductoFacade();
        }
        return productoFacade;
    }

    private ISedeFacade getSedeFacade() {
        if (sedeFacade == null) {
            sedeFacade = new SedeFacade();
        }
        return sedeFacade;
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

    // Lógica exacta de doGet: cruce de productos, conteos previos y listas auxiliares
    public void cargarDatos() {
        listaInventario = new ArrayList<>();
        conteosIngresados = new HashMap<>();

        try {
            List<ProductoDTO> listaProductos = getProductoFacade().getAllProducts();
            List<InventarioDTO> conteosGuardados = getInventarioFacade().getAllInventarios();

            if (listaProductos != null) {
                for (ProductoDTO prod : listaProductos) {
                    if (criterio != null && !criterio.trim().isEmpty()) {
                        boolean matchNombre = prod.getNombre() != null
                                && prod.getNombre().toLowerCase().contains(criterio.toLowerCase());
                        boolean matchCodigo = prod.getCodigoBarras() != null
                                && prod.getCodigoBarras().toLowerCase().contains(criterio.toLowerCase());
                        if (!matchNombre && !matchCodigo) {
                            continue;
                        }
                    }

                    InventarioDTO invDto = new InventarioDTO();
                    invDto.setIdProducto(prod.getId());
                    invDto.setCodigoBarras(prod.getCodigoBarras());
                    invDto.setNombreProducto(prod.getNombre());
                    invDto.setNombreSede("Sede Central");
                    invDto.setStockSistema(10);

                    if (conteosGuardados != null) {
                        for (InventarioDTO guardado : conteosGuardados) {
                            if (guardado.getIdProducto() == prod.getId()) {
                                invDto.setIdInventario(guardado.getIdInventario());
                                invDto.setStockFisico(guardado.getStockFisico());
                                invDto.setFechaConteo(guardado.getFechaConteo());
                                invDto.setEstado(guardado.getEstado());
                                break;
                            }
                        }
                    }

                    listaInventario.add(invDto);
                }
            }

            listaSedes = getSedeFacade().getSedes();
            listaEmpleados = getEmpleadoFacade().getAllEmployees();

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public void limpiarFiltro() {
        this.criterio = null;
        cargarDatos();
    }

    // Prepara el formulario limpio antes de abrir el modal de registro individual
    public void prepararNuevo() {
        this.idInventario = null;
        this.stockSistema = null;
        this.stockFisico = null;
        this.idProducto = null;
        this.idSede = null;
        this.idEmpleado = null;
        this.estado = "REGISTRADO";
    }

    // Carga los datos de la fila seleccionada antes de abrir el modal de edición individual
    public void prepararEdicion(InventarioDTO item) {
        if (item != null) {
            this.idInventario = item.getIdInventario();
            this.stockSistema = item.getStockSistema();
            this.stockFisico = item.getStockFisico();
            this.idProducto = item.getIdProducto();
            this.idSede = item.getIdSede();
            this.idEmpleado = item.getIdEmpleado();
            this.estado = (item.getEstado() != null) ? item.getEstado() : "REGISTRADO";
        }
    }

    // Acción unificada si usas un solo modal para crear y editar
    public void guardarInventario() {
        if (this.idInventario != null && this.idInventario > 0) {
            actualizarInventario();
        } else {
            crearInventario();
        }
    }

    // Equivalente a accion = "crear"
    public void crearInventario() {
        InventarioDTO dto = construirInventarioDTO();
        if (dto != null) {
            getInventarioFacade().addInventario(dto);
            cargarDatos();
            prepararNuevo();
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_INFO, "Éxito", "Inventario registrado correctamente."));
        }
    }

    // Equivalente a accion = "actualizar"
    public void actualizarInventario() {
        InventarioDTO dto = construirInventarioDTO();
        if (this.idInventario != null && this.idInventario > 0 && dto != null) {
            dto.setIdInventario(this.idInventario);
            getInventarioFacade().updateInventario(dto);
            cargarDatos();
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_INFO, "Éxito", "Inventario actualizado correctamente."));
        }
    }

    // Equivalente a accion = "eliminar"
    public void eliminarInventario(int id) {
        if (id > 0) {
            getInventarioFacade().deleteInventario(id);
            cargarDatos();
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_INFO, "Eliminado", "Registro de inventario eliminado."));
        }
    }

    public void eliminarInventario() {
        if (this.idInventario != null) {
            eliminarInventario(this.idInventario);
        }
    }

    // Equivalente exacto a guardarConteoMasivo (soporta tanto conteosIngresados#{item.idProducto} como parámetros contado_ID)
    public void guardarConteoMasivo() {
        try {
            String fechaActual = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));

            ExternalContext ec = FacesContext.getCurrentInstance().getExternalContext();
            HttpSession session = (HttpSession) ec.getSession(false);
            int idEmpleadoLogueado = 0;
            if (session != null && session.getAttribute("usuarioLogueado") != null) {
                Usuario user = (Usuario) session.getAttribute("usuarioLogueado");
                if (user.getEmpleado() != null) {
                    idEmpleadoLogueado = user.getEmpleado().getIdEmpleado();
                }
            }

            // 1. Procesa los valores enlazados mediante PrimeFaces: value="#{inventarioBean.conteosIngresados[item.idProducto]}"
            if (conteosIngresados != null && !conteosIngresados.isEmpty()) {
                for (Map.Entry<Integer, Integer> entry : conteosIngresados.entrySet()) {
                    Integer idProd = entry.getKey();
                    Integer stockFisicoIngresado = entry.getValue();

                    if (idProd != null && stockFisicoIngresado != null) {
                        registrarConteoProducto(idProd, stockFisicoIngresado, idEmpleadoLogueado, fechaActual);
                    }
                }
            }

            // 2. Respaldo: procesa también parámetros HTML planos "contado_ID" si el input no usa value binding
            Map<String, String> requestParams = ec.getRequestParameterMap();
            if (requestParams != null) {
                for (Map.Entry<String, String> param : requestParams.entrySet()) {
                    String paramName = param.getKey();
                    String valorContadoStr = param.getValue();

                    if (paramName != null && paramName.startsWith("contado_")
                            && valorContadoStr != null && !valorContadoStr.trim().isEmpty()) {
                        int idProd = Integer.parseInt(paramName.substring("contado_".length()));
                        if (conteosIngresados == null || !conteosIngresados.containsKey(idProd)) {
                            int stockFisicoIngresado = Integer.parseInt(valorContadoStr.trim());
                            registrarConteoProducto(idProd, stockFisicoIngresado, idEmpleadoLogueado, fechaActual);
                        }
                    }
                }
            }

            cargarDatos();
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_INFO, "Éxito", "Conteo de inventario guardado correctamente."));
        } catch (Exception e) {
            e.printStackTrace();
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_ERROR, "Error", "Ocurrió un error al guardar el conteo."));
        }
    }

    private void registrarConteoProducto(int idProducto, int stockFisico, int idEmpleadoLogueado, String fechaActual) throws SQLException {
        ProductoDTO prod = getProductoFacade().getProductById(idProducto);
        int stockSistemaProd = (prod != null) ? prod.getCantidad() : 0;
        double precioUnidad = (prod != null) ? prod.getPrecioUnidad() : 0.0;

        InventarioDTO dto = new InventarioDTO();
        dto.setIdProducto(idProducto);
        dto.setStockFisico(stockFisico);
        dto.setStockSistema(stockSistemaProd);
        dto.setIdEmpleado(idEmpleadoLogueado);
        dto.setFechaConteo(fechaActual);
        dto.setIdSede(1);

        int diferencia = stockFisico - stockSistemaProd;
        if (diferencia < 0) {
            dto.setFaltantes(Math.abs(diferencia));
            dto.setSobrantes(0);
            dto.setEstado("faltante");
            dto.setImpacto(Math.abs(diferencia) * precioUnidad);
        } else if (diferencia > 0) {
            dto.setSobrantes(diferencia);
            dto.setFaltantes(0);
            dto.setEstado("sobrante");
            dto.setImpacto(0.0);
        } else {
            dto.setFaltantes(0);
            dto.setSobrantes(0);
            dto.setEstado("correcto");
            dto.setImpacto(0.0);
        }

        getInventarioFacade().addInventario(dto);
    }

    // Lógica exacta de extraerInventarioDelFormulario
    private InventarioDTO construirInventarioDTO() {
        try {
            InventarioDTO dto = new InventarioDTO();

            if (this.stockSistema != null) {
                dto.setStockSistema(this.stockSistema);
            }

            if (this.stockFisico != null) {
                int fisico = this.stockFisico;
                dto.setStockFisico(fisico);

                int diferencia = fisico - dto.getStockSistema();
                if (diferencia < 0) {
                    dto.setFaltantes(Math.abs(diferencia));
                    dto.setSobrantes(0);
                } else {
                    dto.setSobrantes(diferencia);
                    dto.setFaltantes(0);
                }
            }

            if (this.idProducto != null) {
                dto.setIdProducto(this.idProducto);
            }

            if (this.idSede != null) {
                dto.setIdSede(this.idSede);
            }

            if (this.idEmpleado != null) {
                dto.setIdEmpleado(this.idEmpleado);
            }

            dto.setEstado(this.estado != null ? this.estado : "REGISTRADO");
            dto.setFechaConteo(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));

            return dto;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    // Getters y Setters
    public List<InventarioDTO> getListaInventario() {
        return listaInventario;
    }

    public void setListaInventario(List<InventarioDTO> listaInventario) {
        this.listaInventario = listaInventario;
    }

    public List<SedeDTO> getListaSedes() {
        return listaSedes;
    }

    public void setListaSedes(List<SedeDTO> listaSedes) {
        this.listaSedes = listaSedes;
    }

    public List<EmpleadoDTO> getListaEmpleados() {
        return listaEmpleados;
    }

    public void setListaEmpleados(List<EmpleadoDTO> listaEmpleados) {
        this.listaEmpleados = listaEmpleados;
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

    public Map<Integer, Integer> getConteosIngresados() {
        return conteosIngresados;
    }

    public void setConteosIngresados(Map<Integer, Integer> conteosIngresados) {
        this.conteosIngresados = conteosIngresados;
    }

    public Integer getIdInventario() {
        return idInventario;
    }

    public void setIdInventario(Integer idInventario) {
        this.idInventario = idInventario;
    }

    public Integer getStockSistema() {
        return stockSistema;
    }

    public void setStockSistema(Integer stockSistema) {
        this.stockSistema = stockSistema;
    }

    public Integer getStockFisico() {
        return stockFisico;
    }

    public void setStockFisico(Integer stockFisico) {
        this.stockFisico = stockFisico;
    }

    public Integer getIdProducto() {
        return idProducto;
    }

    public void setIdProducto(Integer idProducto) {
        this.idProducto = idProducto;
    }

    public Integer getIdSede() {
        return idSede;
    }

    public void setIdSede(Integer idSede) {
        this.idSede = idSede;
    }

    public Integer getIdEmpleado() {
        return idEmpleado;
    }

    public void setIdEmpleado(Integer idEmpleado) {
        this.idEmpleado = idEmpleado;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }
}