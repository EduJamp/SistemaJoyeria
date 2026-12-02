package com.liamyimport.beanscontrollers;

import com.liamyimport.facade.InventarioFacade;
import com.liamyimport.facade.interfaces.IInventarioFacade;
import com.liamyimport.model.Usuario;
import com.liamyimport.model.dto.InventarioDTO;
import jakarta.annotation.PostConstruct;
import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import jakarta.servlet.http.HttpSession;
import org.primefaces.PrimeFaces;

import java.io.IOException;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Named("auditoriaInventarioBean")
@ViewScoped
public class AuditoriaInventarioBean implements Serializable {

    private static final long serialVersionUID = 1L;

    private transient IInventarioFacade inventarioFacade;

    private List<InventarioDTO> auditoriaList;
    private InventarioDTO auditoriaSeleccionada;
    private Map<Integer, Integer> conteosFisicos = new HashMap<>();
    private String criterio;
    private String vistaActiva = "auditoria-inventario";

    // Propiedades del Modal de mensajes/errores
    private String modalTitulo;
    private String modalMensaje;
    private String modalTipo = "exito";

    @PostConstruct
    public void init() {
        inventarioFacade = new InventarioFacade();
        auditoriaSeleccionada = new InventarioDTO();
        auditoriaSeleccionada.setEstado("REGISTRADO");
        cargarAuditorias();
    }

    private IInventarioFacade getInventarioFacade() {
        if (inventarioFacade == null) {
            inventarioFacade = new InventarioFacade();
        }
        return inventarioFacade;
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

    public void cargarAuditorias() {
        try {
            if (criterio != null && !criterio.trim().isEmpty()) {
                String filtro = criterio.trim();
                InventarioDTO searchDto = new InventarioDTO();
                searchDto.setEstado(filtro);
                auditoriaList = getInventarioFacade().searchInventarios(searchDto);

                // Respaldo de búsqueda por nombre de producto o código de barras
                if (auditoriaList == null || auditoriaList.isEmpty()) {
                    List<InventarioDTO> todos = getInventarioFacade().getAllInventarios();
                    auditoriaList = new ArrayList<>();
                    if (todos != null) {
                        String filtroLower = filtro.toLowerCase();
                        for (InventarioDTO item : todos) {
                            boolean coincideNombre = item.getNombreProducto() != null &&
                                    item.getNombreProducto().toLowerCase().contains(filtroLower);
                            boolean coincideCodigo = item.getCodigoBarras() != null &&
                                    item.getCodigoBarras().toLowerCase().contains(filtroLower);
                            boolean coincideEstado = item.getEstado() != null &&
                                    item.getEstado().toLowerCase().contains(filtroLower);
                            if (coincideNombre || coincideCodigo || coincideEstado) {
                                auditoriaList.add(item);
                            }
                        }
                    }
                }
            } else {
                auditoriaList = getInventarioFacade().getAllInventarios();
            }

            if (auditoriaList == null) {
                auditoriaList = new ArrayList<>();
            }

            sincronizarConteosFisicos();
        } catch (Exception e) {
            e.printStackTrace();
            auditoriaList = new ArrayList<>();
            conteosFisicos.clear();
            mostrarModal("Error de consulta", "No se pudieron cargar los registros de inventario.", "error");
        }
    }

    private void sincronizarConteosFisicos() {
        conteosFisicos = new HashMap<>();
        if (auditoriaList != null) {
            for (InventarioDTO inv : auditoriaList) {
                int clave = obtenerClaveConteo(inv);
                if (inv.getStockFisico() > 0) {
                    conteosFisicos.put(clave, inv.getStockFisico());
                } else {
                    conteosFisicos.put(clave, null);
                }
            }
        }
    }

    private int obtenerClaveConteo(InventarioDTO inv) {
        return inv.getIdInventario() > 0 ? inv.getIdInventario() : -inv.getIdProducto();
    }

    public void limpiarFiltro() {
        this.criterio = null;
        cargarAuditorias();
    }

    // Equivalente a accion = "guardarConteo" en SvInventario (Kardex Cajero)
    public void guardarConteoMasivo() {
        if (auditoriaList == null || auditoriaList.isEmpty()) {
            mostrarModal("Sin registros",
                    "No hay productos disponibles en el inventario para registrar el conteo.",
                    "error");
            return;
        }

        try {
            int registrosActualizados = 0;

            for (InventarioDTO inv : auditoriaList) {
                int clave = obtenerClaveConteo(inv);
                Integer cantidadContada = conteosFisicos.get(clave);

                if (cantidadContada != null) {
                    if (cantidadContada < 0) {
                        mostrarModal("Cantidad inválida",
                                "Las cantidades contadas no pueden ser valores negativos.",
                                "error");
                        return;
                    }

                    inv.setStockFisico(cantidadContada);
                    procesarCalculosYMetadatos(inv);

                    if (inv.getIdInventario() > 0) {
                        getInventarioFacade().updateInventario(inv);
                    } else {
                        getInventarioFacade().addInventario(inv);
                    }
                    registrosActualizados++;
                }
            }

            if (registrosActualizados == 0) {
                mostrarModal("Sin datos ingresados",
                        "Ingresa al menos una cantidad física en la tabla antes de guardar el conteo.",
                        "error");
                return;
            }

            cargarAuditorias();
            mostrarModal("Conteo guardado",
                    "Se registró correctamente el conteo físico de " + registrosActualizados + " producto(s).",
                    "exito");
        } catch (Exception e) {
            e.printStackTrace();
            mostrarModal("Error al guardar",
                    "Ocurrió un problema inesperado al guardar el conteo de inventario.",
                    "error");
        }
    }

    public void exportarCsv() {
        if (auditoriaList == null || auditoriaList.isEmpty()) {
            mostrarModal("Sin datos para exportar",
                    "No hay registros de conteo disponibles para generar el archivo CSV.",
                    "error");
            return;
        }

        StringBuilder csv = new StringBuilder();
        csv.append("CODIGO,PRODUCTO,SEDE,RESPONSABLE,STOCK SISTEMA,CONTADO,DIFERENCIA,IMPACTO (S/),ESTADO,FECHA CONTEO\n");

        for (InventarioDTO inv : auditoriaList) {
            int dif = inv.getStockFisico() - inv.getStockSistema();
            String codigo = (inv.getCodigoBarras() != null && !inv.getCodigoBarras().isEmpty()) ? inv.getCodigoBarras() : "-";
            String producto = (inv.getNombreProducto() != null && !inv.getNombreProducto().isEmpty()) ? inv.getNombreProducto() : "Producto #" + inv.getIdProducto();
            String sede = (inv.getNombreSede() != null && !inv.getNombreSede().isEmpty()) ? inv.getNombreSede() : "Sede Principal";
            String responsable = (inv.getNombreEmpleado() != null && !inv.getNombreEmpleado().isEmpty()) ? inv.getNombreEmpleado() : "Sistema";
            String estado = (inv.getEstado() != null && !inv.getEstado().isEmpty()) ? inv.getEstado() : (dif == 0 ? "CORRECTO" : "DESVIACION");
            String fecha = (inv.getFechaConteo() != null && !inv.getFechaConteo().isEmpty()) ? inv.getFechaConteo() : "-";

            csv.append(escaparCsv(codigo)).append(",")
                    .append(escaparCsv(producto)).append(",")
                    .append(escaparCsv(sede)).append(",")
                    .append(escaparCsv(responsable)).append(",")
                    .append(inv.getStockSistema()).append(",")
                    .append(inv.getStockFisico()).append(",")
                    .append(dif > 0 ? "+" + dif : dif).append(",")
                    .append(String.format(java.util.Locale.US, "%.2f", inv.getImpacto())).append(",")
                    .append(escaparCsv(estado)).append(",")
                    .append(escaparCsv(fecha)).append("\n");
        }

        String csvEscapado = csv.toString()
                .replace("\\", "\\\\")
                .replace("'", "\\'")
                .replace("\n", "\\n")
                .replace("\r", "");

        String scriptDescarga =
                "(function(){" +
                        "  var blob = new Blob(['\\uFEFF" + csvEscapado + "'], {type: 'text/csv;charset=utf-8;'});" +
                        "  var link = document.createElement('a');" +
                        "  link.href = URL.createObjectURL(blob);" +
                        "  link.download = 'resultados_conteo.csv';" +
                        "  document.body.appendChild(link);" +
                        "  link.click();" +
                        "  document.body.removeChild(link);" +
                        "})();";

        PrimeFaces.current().executeScript(scriptDescarga);
        mostrarModal("Exportación completada", "El archivo CSV de resultados de conteo se descargó correctamente.", "exito");
    }

    private String escaparCsv(String valor) {
        if (valor == null) {
            return "";
        }
        if (valor.contains(",") || valor.contains("\"") || valor.contains("\n")) {
            return "\"" + valor.replace("\"", "\"\"") + "\"";
        }
        return valor;
    }

    public void prepararNuevo() {
        this.auditoriaSeleccionada = new InventarioDTO();
        this.auditoriaSeleccionada.setEstado("REGISTRADO");
    }

    public void prepararEdicion(InventarioDTO item) {
        this.auditoriaSeleccionada = new InventarioDTO();
        if (item != null) {
            this.auditoriaSeleccionada.setIdInventario(item.getIdInventario());
            this.auditoriaSeleccionada.setStockSistema(item.getStockSistema());
            this.auditoriaSeleccionada.setStockFisico(item.getStockFisico());
            this.auditoriaSeleccionada.setFaltantes(item.getFaltantes());
            this.auditoriaSeleccionada.setSobrantes(item.getSobrantes());
            this.auditoriaSeleccionada.setIdProducto(item.getIdProducto());
            this.auditoriaSeleccionada.setIdSede(item.getIdSede());
            this.auditoriaSeleccionada.setIdEmpleado(item.getIdEmpleado());
            this.auditoriaSeleccionada.setEstado(item.getEstado());
            this.auditoriaSeleccionada.setFechaConteo(item.getFechaConteo());
        }
    }

    public void guardarAuditoria() {
        if (auditoriaSeleccionada != null && auditoriaSeleccionada.getIdInventario() > 0) {
            actualizarAuditoria();
        } else {
            crearAuditoria();
        }
    }

    public void crearAuditoria() {
        try {
            if (auditoriaSeleccionada != null) {
                procesarCalculosYMetadatos(auditoriaSeleccionada);
                getInventarioFacade().addInventario(auditoriaSeleccionada);
                cargarAuditorias();
                prepararNuevo();
                mostrarModal("Registro exitoso", "Auditoría registrada correctamente.", "exito");
            }
        } catch (Exception e) {
            e.printStackTrace();
            mostrarModal("Error al registrar", "No se pudo registrar la auditoría.", "error");
        }
    }

    public void actualizarAuditoria() {
        try {
            if (auditoriaSeleccionada != null && auditoriaSeleccionada.getIdInventario() > 0) {
                procesarCalculosYMetadatos(auditoriaSeleccionada);
                getInventarioFacade().updateInventario(auditoriaSeleccionada);
                cargarAuditorias();
                mostrarModal("Actualización exitosa", "Auditoría actualizada correctamente.", "exito");
            }
        } catch (Exception e) {
            e.printStackTrace();
            mostrarModal("Error al actualizar", "No se pudo actualizar la auditoría.", "error");
        }
    }

    public void eliminarAuditoria(int idInventario) {
        try {
            if (idInventario > 0) {
                getInventarioFacade().deleteInventario(idInventario);
                cargarAuditorias();
                mostrarModal("Registro eliminado", "Auditoría eliminada correctamente.", "exito");
            }
        } catch (Exception e) {
            e.printStackTrace();
            mostrarModal("Error al eliminar", "No se pudo eliminar la auditoría.", "error");
        }
    }

    public void eliminarAuditoria() {
        if (auditoriaSeleccionada != null) {
            eliminarAuditoria(auditoriaSeleccionada.getIdInventario());
        }
    }

    private void procesarCalculosYMetadatos(InventarioDTO dto) {
        int stockSistema = dto.getStockSistema();
        int fisico = dto.getStockFisico();

        int diferencia = fisico - stockSistema;
        if (diferencia < 0) {
            dto.setFaltantes(Math.abs(diferencia));
            dto.setSobrantes(0);
        } else {
            dto.setSobrantes(diferencia);
            dto.setFaltantes(0);
        }

        if (dto.getEstado() == null || dto.getEstado().trim().isEmpty()) {
            dto.setEstado("REGISTRADO");
        }

        dto.setFechaConteo(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
    }

    private void mostrarModal(String titulo, String mensaje, String tipo) {
        this.modalTitulo = titulo;
        this.modalMensaje = mensaje;
        this.modalTipo = tipo;
        PrimeFaces.current().executeScript(
                "if (window.PF && PF('dlgMensajeKardex')) { PF('dlgMensajeKardex').show(); } " +
                        "else if (window.PF && PF('dlgMensajeAuditoria')) { PF('dlgMensajeAuditoria').show(); }"
        );
    }

    // KPIs para Kardex Cajero (VKardexCajero.xhtml)
    public int getTotalProductos() {
        return auditoriaList != null ? auditoriaList.size() : 0;
    }

    public int getProductosContados() {
        if (auditoriaList == null) return 0;
        int count = 0;
        for (InventarioDTO inv : auditoriaList) {
            if (inv.getFechaConteo() != null && !inv.getFechaConteo().trim().isEmpty() && !"-".equals(inv.getFechaConteo().trim())) {
                count++;
            }
        }
        return count;
    }

    public int getUnidadesRegistradas() {
        if (auditoriaList == null) return 0;
        int total = 0;
        for (InventarioDTO inv : auditoriaList) {
            total += inv.getStockFisico();
        }
        return total;
    }

    public int getProductosPendientes() {
        return Math.max(0, getTotalProductos() - getProductosContados());
    }

    // KPIs para Auditoría Admin (VAuditoriaInventario.xhtml)
    public int getTotalContados() {
        return auditoriaList != null ? auditoriaList.size() : 0;
    }

    public int getCoincidencias() {
        if (auditoriaList == null) return 0;
        int count = 0;
        for (InventarioDTO inv : auditoriaList) {
            if (inv.getStockFisico() == inv.getStockSistema()) {
                count++;
            }
        }
        return count;
    }

    public int getProductosFaltantes() {
        if (auditoriaList == null) return 0;
        int count = 0;
        for (InventarioDTO inv : auditoriaList) {
            if (inv.getStockFisico() < inv.getStockSistema()) {
                count++;
            }
        }
        return count;
    }

    public int getUnidadesFaltantes() {
        if (auditoriaList == null) return 0;
        int total = 0;
        for (InventarioDTO inv : auditoriaList) {
            if (inv.getStockFisico() < inv.getStockSistema()) {
                total += (inv.getStockSistema() - inv.getStockFisico());
            }
        }
        return total;
    }

    public int getUnidadesSobrantes() {
        if (auditoriaList == null) return 0;
        int total = 0;
        for (InventarioDTO inv : auditoriaList) {
            if (inv.getStockFisico() > inv.getStockSistema()) {
                total += (inv.getStockFisico() - inv.getStockSistema());
            }
        }
        return total;
    }

    public double getPerdidaValorizada() {
        if (auditoriaList == null) return 0.0;
        double total = 0.0;
        for (InventarioDTO inv : auditoriaList) {
            total += inv.getImpacto();
        }
        return total;
    }

    // Getters y Setters
    public List<InventarioDTO> getAuditoriaList() {
        return auditoriaList;
    }

    public void setAuditoriaList(List<InventarioDTO> auditoriaList) {
        this.auditoriaList = auditoriaList;
    }

    public InventarioDTO getAuditoriaSeleccionada() {
        return auditoriaSeleccionada;
    }

    public void setAuditoriaSeleccionada(InventarioDTO auditoriaSeleccionada) {
        this.auditoriaSeleccionada = auditoriaSeleccionada;
    }

    public Map<Integer, Integer> getConteosFisicos() {
        return conteosFisicos;
    }

    public void setConteosFisicos(Map<Integer, Integer> conteosFisicos) {
        this.conteosFisicos = conteosFisicos;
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