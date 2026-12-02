package com.liamyimport.beanscontrollers;

import com.liamyimport.model.Caja;
import com.liamyimport.model.Usuario;
import jakarta.annotation.PostConstruct;
import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import jakarta.servlet.http.HttpSession;
import org.primefaces.PrimeFaces;

import java.io.IOException;
import java.io.Serializable;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Named("cajaBean")
@ViewScoped
public class CajaBean implements Serializable {

    private static final long serialVersionUID = 1L;

    private static List<Caja> listaCajas = new ArrayList<>();
    private static Caja cajaActual = null;

    private String vistaActiva = "apertura-caja";

    // Campos del formulario de apertura
    private String sede = "Sede Central";
    private String responsable;
    private Double montoInicial;
    private String observaciones;

    // Campos del formulario de cierre
    private Double montoFisico;
    private String observacionesCierre;

    // Campos para Punto de Venta Cajero
    private int pedidosPendientesCajero = 8;
    private int ventasCobradasCajero = 24;
    private String pedidoSeleccionadoCodigo = "PED-00481";
    private String pedidoSeleccionadoCliente = "Carlos Mendoza";
    private Double pedidoSeleccionadoSubtotal = 2440.00;
    private Double pedidoSeleccionadoTotal = 2244.50;
    private String filtroEstadoPosCajero = "TODOS";
    private String criterioPosCajero;
    private String criterioBuscarVentaCajero;

    // Campos para Punto de Venta Administrador
    private String filtroEstadoVentaAdmin = "TODAS";
    private String criterioVentaAdmin;
    private String criterioModalVenta;

    private String fechaHistorialInicio = "2026-09-01";
    private String fechaHistorialFin = "2026-09-10";
    private String cajeroHistorialFiltro = "Todos";

    private String cajaGestionSeleccionada = "Caja 04";
    private String cajeroGestionSeleccionado = "";
    private Double fondoInicialGestion = 500.00;

    private String cajaDetalleNombre = "Caja 01";
    private String cajaDetalleCajero = "Ana Torres";
    private Double cajaDetalleFondo = 500.00;
    private Double cajaDetalleVentas = 3240.50;
    private Double cajaDetalleEfectivo = 1680.40;

    private String ventaDetalleCodigo = "#VTA-01092";
    private String ventaDetalleEstado = "Pagada";
    private String ventaDetalleCliente = "María Torres";
    private String ventaDetalleCajero = "Luis Ramírez";
    private String ventaDetalleVendedor = "Diego Pérez";
    private String ventaDetalleCaja = "Caja 02";
    private String ventaDetalleComprobante = "Boleta";
    private Double ventaDetalleTotal = 428.00;

    // Propiedades del Modal de mensajes/errores
    private String modalTitulo;
    private String modalMensaje;
    private String modalTipo = "exito";

    @PostConstruct
    public void init() {
        ExternalContext ec = FacesContext.getCurrentInstance().getExternalContext();
        Map<String, String> params = ec.getRequestParameterMap();
        String viewParam = params.get("view");
        String vistaParam = params.get("vistaActiva");

        if (viewParam != null && !viewParam.trim().isEmpty()) {
            this.vistaActiva = viewParam.trim();
        } else if (vistaParam != null && !vistaParam.trim().isEmpty()) {
            this.vistaActiva = vistaParam.trim();
        } else if (this.vistaActiva == null || this.vistaActiva.isEmpty()) {
            this.vistaActiva = "apertura-caja";
        }

        if (isCajaAbierta()) {
            this.sede = cajaActual.getSede();
            this.responsable = cajaActual.getResponsable();
            this.montoInicial = cajaActual.getMontoInicial();
            this.observaciones = cajaActual.getObservacionesApertura();
        } else {
            this.sede = "Sede Central";
            this.responsable = null;
        }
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

    public void aperturarCaja() {
        try {
            if (isCajaAbierta()) {
                mostrarModal("Caja ya abierta",
                        "La caja ya se encuentra abierta en este turno. Puedes dirigirte al Punto de Venta para operar.",
                        "error");
                return;
            }

            if (this.responsable == null || this.responsable.trim().isEmpty()) {
                mostrarModal("Campo requerido",
                        "Por favor, ingresa el nombre del responsable antes de aperturar la caja.",
                        "error");
                return;
            }

            if (this.montoInicial == null || this.montoInicial < 0) {
                mostrarModal("Monto inicial inválido",
                        "Por favor, ingresa un monto inicial válido mayor o igual a S/ 0.00.",
                        "error");
                return;
            }

            String fechaActual = new SimpleDateFormat("dd/MM/yyyy HH:mm").format(new Date());
            double montoInicialVal = this.montoInicial;
            String sedeVal = (this.sede != null && !this.sede.isEmpty()) ? this.sede : "Sede Central";
            String responsableVal = this.responsable.trim();

            int nuevoId = listaCajas.size() + 1;
            cajaActual = new Caja(nuevoId, sedeVal, responsableVal, montoInicialVal, fechaActual, observaciones, "ABIERTA");
            listaCajas.add(cajaActual);

            this.sede = cajaActual.getSede();
            this.responsable = cajaActual.getResponsable();
            this.montoInicial = cajaActual.getMontoInicial();
            this.observaciones = cajaActual.getObservacionesApertura();
            this.vistaActiva = "punto-venta";

            mostrarModal("Caja Aperturada",
                    String.format(Locale.US, "La caja se aperturó correctamente con S/ %.2f. Ya puedes usar el Punto de Venta.", montoInicialVal),
                    "exito");
        } catch (Exception e) {
            e.printStackTrace();
            mostrarModal("Error al aperturar",
                    "Ocurrió un problema inesperado al intentar aperturar la caja.",
                    "error");
        }
    }

    public void cerrarCaja() {
        if (!isCajaAbierta()) {
            mostrarModal("Caja cerrada",
                    "No hay ninguna caja abierta actualmente para cerrar. Primero debes aperturar la caja.",
                    "error");
            return;
        }

        if (this.montoFisico == null || this.montoFisico < 0) {
            mostrarModal("Monto físico inválido",
                    "Por favor, ingresa el efectivo contado físicamente en caja antes de realizar el cierre.",
                    "error");
            return;
        }

        try {
            String fechaActual = new SimpleDateFormat("dd/MM/yyyy HH:mm").format(new Date());
            double montoFisicoVal = this.montoFisico;

            double ventasSistema = 1500.50;
            double totalEsperado = cajaActual.getMontoInicial() + ventasSistema;
            double diferencia = montoFisicoVal - totalEsperado;

            cajaActual.setMontoFinalSistema(totalEsperado);
            cajaActual.setMontoFinalFisico(montoFisicoVal);
            cajaActual.setDiferencia(diferencia);
            cajaActual.setFechaCierre(fechaActual);
            cajaActual.setObservacionesCierre(observacionesCierre);
            cajaActual.setEstado("CERRADA");

            cajaActual = null;

            this.sede = "Sede Central";
            this.responsable = null;
            this.montoInicial = null;
            this.observaciones = null;
            this.montoFisico = null;
            this.observacionesCierre = null;
            this.vistaActiva = "apertura-caja";

            String detalleDiferencia = Math.abs(diferencia) < 0.005
                    ? "Cuadre exacto (S/ 0.00)."
                    : String.format(Locale.US, "Diferencia registrada: S/ %+.2f.", diferencia);

            mostrarModal("Caja Cerrada",
                    String.format(Locale.US, "Cierre registrado con S/ %.2f físicos frente a S/ %.2f esperados. %s",
                            montoFisicoVal, totalEsperado, detalleDiferencia),
                    "exito");
        } catch (Exception e) {
            e.printStackTrace();
            mostrarModal("Error al cerrar",
                    "Ocurrió un problema inesperado al cerrar la caja.",
                    "error");
        }
    }

    // Métodos de interacción para Punto de Venta Cajero
    public void seleccionarPedidoCajero(String codigo, String cliente, double subtotal, double total) {
        this.pedidoSeleccionadoCodigo = codigo;
        this.pedidoSeleccionadoCliente = cliente;
        this.pedidoSeleccionadoSubtotal = subtotal;
        this.pedidoSeleccionadoTotal = total;
    }

    public void confirmarCobroCajero() {
        if (!isCajaAbierta()) {
            mostrarModal("Caja cerrada",
                    "Debes aperturar la caja antes de confirmar y procesar cobros.",
                    "error");
            return;
        }

        if (this.pedidosPendientesCajero > 0) {
            this.pedidosPendientesCajero--;
        }
        this.ventasCobradasCajero++;

        mostrarModal("Pago Procesado",
                String.format(Locale.US, "¡Pago de S/ %.2f (#%s) procesado con éxito en la caja de la sede %s!",
                        pedidoSeleccionadoTotal, pedidoSeleccionadoCodigo, cajaActual.getSede()),
                "exito");
    }

    public boolean coincidePedidoCajero(String codigo, String cliente) {
        if (criterioPosCajero == null || criterioPosCajero.trim().isEmpty()) {
            return true;
        }
        String q = criterioPosCajero.trim().toLowerCase();
        return codigo.toLowerCase().contains(q) || cliente.toLowerCase().contains(q);
    }

    public boolean coincideBusquedaCajeroModal(String codigo, String cliente) {
        if (criterioBuscarVentaCajero == null || criterioBuscarVentaCajero.trim().isEmpty()) {
            return true;
        }
        String q = criterioBuscarVentaCajero.trim().toLowerCase();
        return codigo.toLowerCase().contains(q) || cliente.toLowerCase().contains(q);
    }

    // Métodos de interacción para Punto de Venta Administrador
    public void seleccionarCajaDetalle(String nombre, String cajero, double fondo, double ventas, double efectivo) {
        this.cajaDetalleNombre = nombre;
        this.cajaDetalleCajero = cajero;
        this.cajaDetalleFondo = fondo;
        this.cajaDetalleVentas = ventas;
        this.cajaDetalleEfectivo = efectivo;
    }

    public void seleccionarVentaDetalle(String codigo, String estado, String cliente, String cajero,
                                        String vendedor, String caja, String comprobante, double total) {
        this.ventaDetalleCodigo = codigo;
        this.ventaDetalleEstado = estado;
        this.ventaDetalleCliente = cliente;
        this.ventaDetalleCajero = cajero;
        this.ventaDetalleVendedor = vendedor;
        this.ventaDetalleCaja = caja;
        this.ventaDetalleComprobante = comprobante;
        this.ventaDetalleTotal = total;
    }

    public void abrirCajaAdmin() {
        if (cajeroGestionSeleccionado == null || cajeroGestionSeleccionado.trim().isEmpty()) {
            mostrarModal("Cajero requerido",
                    "Por favor, selecciona un cajero responsable antes de abrir la caja.",
                    "error");
            return;
        }
        if (fondoInicialGestion == null || fondoInicialGestion < 0) {
            mostrarModal("Fondo inicial inválido",
                    "Ingresa un fondo inicial válido mayor o igual a S/ 0.00.",
                    "error");
            return;
        }

        PrimeFaces.current().executeScript("PF('dlgAbrirCaja').hide();");
        mostrarModal("Caja Aperturada",
                String.format(Locale.US, "Se aperturó %s asignada a %s con un fondo inicial de S/ %.2f.",
                        cajaGestionSeleccionada, cajeroGestionSeleccionado, fondoInicialGestion),
                "exito");
    }

    public void cerrarCajaAdminDetalle() {
        mostrarModal("Caja Cerrada",
                "Se realizó el cierre administrativo de " + cajaDetalleNombre + " (" + cajaDetalleCajero + ").",
                "exito");
    }

    public void gestionarCobroPedido(String codigoPedido, double monto) {
        mostrarModal("Cobro Procesado",
                String.format(Locale.US, "El pedido %s por S/ %.2f ha sido enviado a caja y marcado como cobrado.", codigoPedido, monto),
                "exito");
    }

    public void anularVentaAdmin(String codigoVenta) {
        mostrarModal("Operación Anulada",
                "La operación " + codigoVenta + " fue anulada correctamente en el sistema.",
                "exito");
    }

    public void exportarReporteCaja() {
        mostrarModal("Reporte Exportado",
                "El resumen financiero de la jornada se generó correctamente.",
                "exito");
    }

    public boolean mostrarOperacionPos(String codigo, String cliente, String estado) {
        boolean coincideEstado = "TODAS".equalsIgnoreCase(filtroEstadoVentaAdmin)
                || estado.equalsIgnoreCase(filtroEstadoVentaAdmin);
        if (!coincideEstado) {
            return false;
        }
        if (criterioVentaAdmin == null || criterioVentaAdmin.trim().isEmpty()) {
            return true;
        }
        String q = criterioVentaAdmin.trim().toLowerCase();
        return codigo.toLowerCase().contains(q) || cliente.toLowerCase().contains(q);
    }

    public boolean coincideBusquedaModal(String codigo, String cliente) {
        if (criterioModalVenta == null || criterioModalVenta.trim().isEmpty()) {
            return true;
        }
        String q = criterioModalVenta.trim().toLowerCase();
        return codigo.toLowerCase().contains(q) || cliente.toLowerCase().contains(q);
    }

    private void mostrarModal(String titulo, String mensaje, String tipo) {
        this.modalTitulo = titulo;
        this.modalMensaje = mensaje;
        this.modalTipo = tipo;
        PrimeFaces.current().executeScript(
                "if (document.getElementById('view-pos') && document.getElementById('view-pos').classList.contains('active')) { " +
                        "  if (window.PF && PF('dlgMensajePosCajero')) { PF('dlgMensajePosCajero').show(); } " +
                        "  else if (window.PF && PF('dlgMensajePosAdmin')) { PF('dlgMensajePosAdmin').show(); } " +
                        "} " +
                        "else if (document.getElementById('view-cierre-caja') && document.getElementById('view-cierre-caja').classList.contains('active') && window.PF && PF('dlgMensajeCierre')) { PF('dlgMensajeCierre').show(); } " +
                        "else if (window.PF && PF('dlgMensajeCaja')) { PF('dlgMensajeCaja').show(); } " +
                        "else if (window.PF && PF('dlgMensajeCierre')) { PF('dlgMensajeCierre').show(); } " +
                        "else if (window.PF && PF('dlgMensajePosCajero')) { PF('dlgMensajePosCajero').show(); } " +
                        "else if (window.PF && PF('dlgMensajePosAdmin')) { PF('dlgMensajePosAdmin').show(); }"
        );
    }

    public void cambiarVista(String nuevaVista) {
        if (nuevaVista != null && !nuevaVista.trim().isEmpty()) {
            this.vistaActiva = nuevaVista.trim();
        }
    }

    public String getFechaAperturaDisplay() {
        if (isCajaAbierta() && cajaActual.getFechaApertura() != null) {
            return cajaActual.getFechaApertura();
        }
        return new SimpleDateFormat("dd/MM/yyyy HH:mm").format(new Date());
    }

    public double getVentasSistemaSimuladas() {
        return 1500.50;
    }

    public double getTotalEsperadoActual() {
        return isCajaAbierta() ? cajaActual.getMontoInicial() + 1500.50 : 0.0;
    }

    public List<Caja> getListaCajas() {
        return listaCajas;
    }

    public Caja getCajaActual() {
        return cajaActual;
    }

    public boolean isCajaAbierta() {
        return cajaActual != null && "ABIERTA".equalsIgnoreCase(cajaActual.getEstado());
    }

    public String getVistaActiva() {
        return vistaActiva;
    }

    public void setVistaActiva(String vistaActiva) {
        this.vistaActiva = vistaActiva;
    }

    public String getSede() {
        return sede;
    }

    public void setSede(String sede) {
        this.sede = sede;
    }

    public String getResponsable() {
        return responsable;
    }

    public void setResponsable(String responsable) {
        this.responsable = responsable;
    }

    public Double getMontoInicial() {
        return montoInicial;
    }

    public void setMontoInicial(Double montoInicial) {
        this.montoInicial = montoInicial;
    }

    public String getObservaciones() {
        return observaciones;
    }

    public void setObservaciones(String observaciones) {
        this.observaciones = observaciones;
    }

    public Double getMontoFisico() {
        return montoFisico;
    }

    public void setMontoFisico(Double montoFisico) {
        this.montoFisico = montoFisico;
    }

    public String getObservacionesCierre() {
        return observacionesCierre;
    }

    public void setObservacionesCierre(String observacionesCierre) {
        this.observacionesCierre = observacionesCierre;
    }

    public int getPedidosPendientesCajero() {
        return pedidosPendientesCajero;
    }

    public int getVentasCobradasCajero() {
        return ventasCobradasCajero;
    }

    public String getPedidoSeleccionadoCodigo() {
        return pedidoSeleccionadoCodigo;
    }

    public String getPedidoSeleccionadoCliente() {
        return pedidoSeleccionadoCliente;
    }

    public Double getPedidoSeleccionadoSubtotal() {
        return pedidoSeleccionadoSubtotal;
    }

    public Double getPedidoSeleccionadoTotal() {
        return pedidoSeleccionadoTotal;
    }

    public String getFiltroEstadoPosCajero() {
        return filtroEstadoPosCajero;
    }

    public void setFiltroEstadoPosCajero(String filtroEstadoPosCajero) {
        this.filtroEstadoPosCajero = filtroEstadoPosCajero;
    }

    public String getCriterioPosCajero() {
        return criterioPosCajero;
    }

    public void setCriterioPosCajero(String criterioPosCajero) {
        this.criterioPosCajero = criterioPosCajero;
    }

    public String getCriterioBuscarVentaCajero() {
        return criterioBuscarVentaCajero;
    }

    public void setCriterioBuscarVentaCajero(String criterioBuscarVentaCajero) {
        this.criterioBuscarVentaCajero = criterioBuscarVentaCajero;
    }

    public String getFiltroEstadoVentaAdmin() {
        return filtroEstadoVentaAdmin;
    }

    public void setFiltroEstadoVentaAdmin(String filtroEstadoVentaAdmin) {
        this.filtroEstadoVentaAdmin = filtroEstadoVentaAdmin;
    }

    public String getCriterioVentaAdmin() {
        return criterioVentaAdmin;
    }

    public void setCriterioVentaAdmin(String criterioVentaAdmin) {
        this.criterioVentaAdmin = criterioVentaAdmin;
    }

    public String getCriterioModalVenta() {
        return criterioModalVenta;
    }

    public void setCriterioModalVenta(String criterioModalVenta) {
        this.criterioModalVenta = criterioModalVenta;
    }

    public String getFechaHistorialInicio() {
        return fechaHistorialInicio;
    }

    public void setFechaHistorialInicio(String fechaHistorialInicio) {
        this.fechaHistorialInicio = fechaHistorialInicio;
    }

    public String getFechaHistorialFin() {
        return fechaHistorialFin;
    }

    public void setFechaHistorialFin(String fechaHistorialFin) {
        this.fechaHistorialFin = fechaHistorialFin;
    }

    public String getCajeroHistorialFiltro() {
        return cajeroHistorialFiltro;
    }

    public void setCajeroHistorialFiltro(String cajeroHistorialFiltro) {
        this.cajeroHistorialFiltro = cajeroHistorialFiltro;
    }

    public String getCajaGestionSeleccionada() {
        return cajaGestionSeleccionada;
    }

    public void setCajaGestionSeleccionada(String cajaGestionSeleccionada) {
        this.cajaGestionSeleccionada = cajaGestionSeleccionada;
    }

    public String getCajeroGestionSeleccionado() {
        return cajeroGestionSeleccionado;
    }

    public void setCajeroGestionSeleccionado(String cajeroGestionSeleccionado) {
        this.cajeroGestionSeleccionado = cajeroGestionSeleccionado;
    }

    public Double getFondoInicialGestion() {
        return fondoInicialGestion;
    }

    public void setFondoInicialGestion(Double fondoInicialGestion) {
        this.fondoInicialGestion = fondoInicialGestion;
    }

    public String getCajaDetalleNombre() {
        return cajaDetalleNombre;
    }

    public String getCajaDetalleCajero() {
        return cajaDetalleCajero;
    }

    public Double getCajaDetalleFondo() {
        return cajaDetalleFondo;
    }

    public Double getCajaDetalleVentas() {
        return cajaDetalleVentas;
    }

    public Double getCajaDetalleEfectivo() {
        return cajaDetalleEfectivo;
    }

    public String getVentaDetalleCodigo() {
        return ventaDetalleCodigo;
    }

    public String getVentaDetalleEstado() {
        return ventaDetalleEstado;
    }

    public String getVentaDetalleCliente() {
        return ventaDetalleCliente;
    }

    public String getVentaDetalleCajero() {
        return ventaDetalleCajero;
    }

    public String getVentaDetalleVendedor() {
        return ventaDetalleVendedor;
    }

    public String getVentaDetalleCaja() {
        return ventaDetalleCaja;
    }

    public String getVentaDetalleComprobante() {
        return ventaDetalleComprobante;
    }

    public Double getVentaDetalleTotal() {
        return ventaDetalleTotal;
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