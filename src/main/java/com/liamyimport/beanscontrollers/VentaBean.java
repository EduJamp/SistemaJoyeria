package com.liamyimport.beanscontrollers;

import com.liamyimport.model.Usuario;
import com.liamyimport.model.Venta;
import jakarta.annotation.PostConstruct;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.io.OutputStream;
import java.io.Serializable;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

@Named("ventaBean")
@ViewScoped
public class VentaBean implements Serializable {

    private static final long serialVersionUID = 1L;

    // Se mantiene estática igual que en SvVenta para conservar las ventas registradas en memoria
    private static List<Venta> listaVentas = new ArrayList<>();

    private String vistaActiva = "nueva-venta";

    // Campos del formulario de registro de venta
    private String comprobante = "Boleta";
    private String cliente;

    // Campos de filtro para Detalle de Ventas (formato yyyy-MM-dd de <input type="date">)
    private String fechaInicio;
    private String fechaFin;
    private List<Venta> ventasFiltradas;

    // Campos para Mis Ventas
    private String criterioMisVentas;
    private List<Venta> misVentasFiltradas;

    @PostConstruct
    public void init() {
        if (listaVentas.isEmpty()) {
            listaVentas.add(new Venta(1, "B001-000512", "Rosa Fernández", "Sede Central", 350.00, 30.00, 320.00, "Pagado", "08/09/2026 09:12", "Edu Caceres", "Efectivo"));
            listaVentas.add(new Venta(2, "B001-000498", "Carlos Injante", "Sede Central", 160.00, 14.50, 145.50, "Pagado", "07/09/2026 16:48", "Edu Caceres", "Yape"));
            listaVentas.add(new Venta(3, "F002-000089", "Importadora Vega SAC", "Sede Central", 2300.00, 120.00, 2180.00, "Pendiente", "07/09/2026 11:05", "Maria Lopez", "Transferencia"));
        }

        this.ventasFiltradas = new ArrayList<>(listaVentas);
        this.misVentasFiltradas = new ArrayList<>(listaVentas);

        ExternalContext ec = FacesContext.getCurrentInstance().getExternalContext();
        String viewParam = ec.getRequestParameterMap().get("view");
        if (viewParam != null && !viewParam.trim().isEmpty()) {
            this.vistaActiva = viewParam.trim();
        } else if (this.vistaActiva == null || this.vistaActiva.isEmpty()) {
            this.vistaActiva = "nueva-venta";
        }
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

    // Equivalente exacto a accion = "registrar" en doPost
    public void registrarVenta() {
        try {
            String clienteFinal = (this.cliente == null || this.cliente.trim().isEmpty())
                    ? "Cliente General"
                    : this.cliente.trim();

            double total = 150.00;
            double subtotal = 165.00;
            double ahorro = 15.00;

            String fechaActual = new SimpleDateFormat("dd/MM/yyyy HH:mm").format(new Date());
            int nuevoId = listaVentas.size() + 1;
            String nroComprobante = (this.comprobante != null && this.comprobante.equalsIgnoreCase("Factura"))
                    ? "F002-0000" + (89 + nuevoId)
                    : "B001-000" + (512 + nuevoId);

            listaVentas.add(new Venta(
                    nuevoId,
                    nroComprobante,
                    clienteFinal,
                    "Sede Central",
                    subtotal,
                    ahorro,
                    total,
                    "Pagado",
                    fechaActual,
                    "Usuario Actual",
                    "Efectivo"
            ));

            this.ventasFiltradas = new ArrayList<>(listaVentas);
            filtrarMisVentas();

            // Limpia el formulario y cambia a la vista de historial igual que response.sendRedirect("svventa?view=mis-ventas")
            this.cliente = null;
            this.comprobante = "Boleta";
            this.vistaActiva = "mis-ventas";

            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_INFO, "Venta registrada", "Comprobante " + nroComprobante + " generado correctamente."));
        } catch (Exception e) {
            e.printStackTrace();
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_ERROR, "Error", "No se pudo registrar la venta."));
        }
    }

    // ==================== DETALLE DE VENTAS ====================

    public void buscarVentas() {
        try {
            boolean tieneInicio = fechaInicio != null && !fechaInicio.trim().isEmpty();
            boolean tieneFin = fechaFin != null && !fechaFin.trim().isEmpty();

            if (!tieneInicio && !tieneFin) {
                this.ventasFiltradas = new ArrayList<>(listaVentas);
                return;
            }

            LocalDate inicio = tieneInicio ? LocalDate.parse(fechaInicio.trim()) : null;
            LocalDate fin = tieneFin ? LocalDate.parse(fechaFin.trim()) : null;

            if (inicio != null && fin != null && inicio.isAfter(fin)) {
                FacesContext.getCurrentInstance().addMessage(null,
                        new FacesMessage(FacesMessage.SEVERITY_WARN, "Rango inválido", "La fecha de inicio no puede ser mayor a la fecha fin."));
                return;
            }

            DateTimeFormatter fmtVenta = DateTimeFormatter.ofPattern("dd/MM/yyyy");
            List<Venta> resultado = new ArrayList<>();

            for (Venta v : listaVentas) {
                if (v.getFechaHora() == null || v.getFechaHora().length() < 10) {
                    continue;
                }
                LocalDate fechaVenta = LocalDate.parse(v.getFechaHora().substring(0, 10), fmtVenta);
                boolean cumpleInicio = (inicio == null) || !fechaVenta.isBefore(inicio);
                boolean cumpleFin = (fin == null) || !fechaVenta.isAfter(fin);

                if (cumpleInicio && cumpleFin) {
                    resultado.add(v);
                }
            }

            this.ventasFiltradas = resultado;
        } catch (Exception e) {
            e.printStackTrace();
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_ERROR, "Error", "No se pudo filtrar las ventas por fecha."));
        }
    }

    public void limpiarFiltros() {
        this.fechaInicio = null;
        this.fechaFin = null;
        this.ventasFiltradas = new ArrayList<>(listaVentas);
    }

    public void exportarCsv() {
        generarDescargaCsv("detalle_ventas.csv", getVentasList(), false);
    }

    // ==================== MIS VENTAS ====================

    public void filtrarMisVentas() {
        if (this.criterioMisVentas == null || this.criterioMisVentas.trim().isEmpty()) {
            this.misVentasFiltradas = new ArrayList<>(listaVentas);
            return;
        }

        String q = this.criterioMisVentas.trim().toLowerCase(Locale.ROOT);
        List<Venta> resultado = new ArrayList<>();

        for (Venta v : listaVentas) {
            String clienteStr = v.getCliente() != null ? v.getCliente().toLowerCase(Locale.ROOT) : "";
            String compStr = v.getComprobante() != null ? v.getComprobante().toLowerCase(Locale.ROOT) : "";

            if (clienteStr.contains(q) || compStr.contains(q)) {
                resultado.add(v);
            }
        }

        this.misVentasFiltradas = resultado;
    }

    public void exportarCsvMisVentas() {
        generarDescargaCsv("mis_ventas.csv", getMisVentasList(), true);
    }

    public String getFechaHoyStr() {
        return new SimpleDateFormat("dd/MM/yyyy").format(new Date());
    }

    public double getTotalDia() {
        return calcularTotalHoyPorMetodo("TODOS");
    }

    public double getTotalEfectivo() {
        return calcularTotalHoyPorMetodo("EFECTIVO");
    }

    public double getTotalTarjeta() {
        return calcularTotalHoyPorMetodo("TARJETA");
    }

    public double getTotalYape() {
        return calcularTotalHoyPorMetodo("YAPE");
    }

    public double getTotalPlin() {
        return calcularTotalHoyPorMetodo("PLIN");
    }

    public double getTotalTransaccion() {
        return calcularTotalHoyPorMetodo("TRANS");
    }

    public double getTotalSip() {
        return calcularTotalHoyPorMetodo("SIP");
    }

    private double calcularTotalHoyPorMetodo(String filtroMetodo) {
        String hoy = getFechaHoyStr();
        double suma = 0.0;

        for (Venta v : listaVentas) {
            if (v.getFechaHora() != null && v.getFechaHora().startsWith(hoy)) {
                double monto = v.getTotal();
                String metodo = v.getMetodoPago() != null ? v.getMetodoPago().toUpperCase(Locale.ROOT) : "EFECTIVO";

                if ("TODOS".equals(filtroMetodo)) {
                    suma += monto;
                } else if ("TRANS".equals(filtroMetodo) && (metodo.contains("TRANS") || metodo.contains("TRANSFERENCIA"))) {
                    suma += monto;
                } else if (metodo.contains(filtroMetodo)) {
                    suma += monto;
                }
            }
        }
        return suma;
    }

    // ==================== UTILIDAD CSV ====================

    private void generarDescargaCsv(String nombreArchivo, List<Venta> registros, boolean esMisVentas) {
        try {
            FacesContext fc = FacesContext.getCurrentInstance();
            ExternalContext ec = fc.getExternalContext();

            ec.responseReset();
            ec.setResponseContentType("text/csv; charset=UTF-8");
            ec.setResponseHeader("Content-Disposition", "attachment; filename=\"" + nombreArchivo + "\"");

            StringBuilder sb = new StringBuilder();
            sb.append('\uFEFF');

            if (esMisVentas) {
                sb.append("FECHA Y HORA;COMPROBANTE;CLIENTE;SEDE;METODO DE PAGO;TOTAL;ESTADO\n");
                for (Venta v : registros) {
                    sb.append(escaparCsv(v.getFechaHora())).append(';')
                            .append(escaparCsv(v.getComprobante())).append(';')
                            .append(escaparCsv(v.getCliente())).append(';')
                            .append(escaparCsv(v.getSede())).append(';')
                            .append(escaparCsv(v.getMetodoPago())).append(';')
                            .append(String.format(Locale.US, "%.2f", v.getTotal())).append(';')
                            .append(escaparCsv(v.getEstado()))
                            .append('\n');
                }
            } else {
                sb.append("FECHA Y HORA;COMPROBANTE;CLIENTE;EMPLEADO;METODO DE PAGO;TOTAL\n");
                for (Venta v : registros) {
                    sb.append(escaparCsv(v.getFechaHora())).append(';')
                            .append(escaparCsv(v.getComprobante())).append(';')
                            .append(escaparCsv(v.getCliente())).append(';')
                            .append(escaparCsv(v.getEmpleado())).append(';')
                            .append(escaparCsv(v.getMetodoPago())).append(';')
                            .append(String.format(Locale.US, "%.2f", v.getTotal()))
                            .append('\n');
                }
            }

            try (OutputStream out = ec.getResponseOutputStream()) {
                out.write(sb.toString().getBytes(StandardCharsets.UTF_8));
                out.flush();
            }

            fc.responseComplete();
        } catch (IOException e) {
            e.printStackTrace();
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_ERROR, "Error", "No se pudo exportar el archivo CSV."));
        }
    }

    private String escaparCsv(String valor) {
        if (valor == null) {
            return "";
        }
        String limpio = valor.replace("\"", "\"\"");
        return "\"" + limpio + "\"";
    }

    public void cambiarVista(String nuevaVista) {
        if (nuevaVista != null && !nuevaVista.trim().isEmpty()) {
            this.vistaActiva = nuevaVista.trim();
        }
    }

    // Getters y Setters
    public List<Venta> getVentasList() {
        if (this.ventasFiltradas == null) {
            this.ventasFiltradas = new ArrayList<>(listaVentas);
        }
        return this.ventasFiltradas;
    }

    public List<Venta> getMisVentasList() {
        if (this.misVentasFiltradas == null) {
            this.misVentasFiltradas = new ArrayList<>(listaVentas);
        }
        return this.misVentasFiltradas;
    }

    public String getVistaActiva() {
        return vistaActiva;
    }

    public void setVistaActiva(String vistaActiva) {
        this.vistaActiva = vistaActiva;
    }

    public String getComprobante() {
        return comprobante;
    }

    public void setComprobante(String comprobante) {
        this.comprobante = comprobante;
    }

    public String getCliente() {
        return cliente;
    }

    public void setCliente(String cliente) {
        this.cliente = cliente;
    }

    public String getFechaInicio() {
        return fechaInicio;
    }

    public void setFechaInicio(String fechaInicio) {
        this.fechaInicio = fechaInicio;
    }

    public String getFechaFin() {
        return fechaFin;
    }

    public void setFechaFin(String fechaFin) {
        this.fechaFin = fechaFin;
    }

    public String getCriterioMisVentas() {
        return criterioMisVentas;
    }

    public void setCriterioMisVentas(String criterioMisVentas) {
        this.criterioMisVentas = criterioMisVentas;
    }
}