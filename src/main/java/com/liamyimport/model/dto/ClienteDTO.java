package com.liamyimport.model.dto;

import com.liamyimport.util.enums.State;
import com.liamyimport.util.enums.TypeIdentityDocument;

import java.time.LocalDate;

public class ClienteDTO {
    private int id_cliente;
    private String nombre;
    private String apellido;
    private TypeIdentityDocument tipoDocumento;
    private String numeroDocumento;
    private String telefono;
    private String direccion;
    private LocalDate fechaNacimiento;
    private String email;
    private String tipoCliente;
    private State estado;
    private int numeroCompras;
    private double totalComprado;
    private LocalDate ultimaCompra;

    public ClienteDTO() {
    }

    public ClienteDTO(String nombre, String apellido, TypeIdentityDocument tipoDocumento, String numeroDocumento,
                      String telefono, String direccion, LocalDate fechaNacimiento, int id_cliente, String email, String tipoCliente,
                      State estado, int numeroCompras, double totalComprado, LocalDate ultimaCompra) {
        this.nombre = nombre;
        this.apellido = apellido;
        this.tipoDocumento = tipoDocumento;
        this.numeroDocumento = numeroDocumento;
        this.telefono = telefono;
        this.direccion = direccion;
        this.fechaNacimiento = fechaNacimiento;
        this.id_cliente = id_cliente;
        this.email = email;
        this.tipoCliente = tipoCliente;
        this.estado = estado;
        this.numeroCompras = numeroCompras;
        this.totalComprado = totalComprado;
        this.ultimaCompra = ultimaCompra;
    }

    public int getId_cliente() {
        return id_cliente;
    }

    public void setId_cliente(int id_cliente) {
        this.id_cliente = id_cliente;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getApellido() {
        return apellido;
    }

    public void setApellido(String apellido) {
        this.apellido = apellido;
    }

    public TypeIdentityDocument getTipoDocumento() {
        return tipoDocumento;
    }

    public void setTipoDocumento(TypeIdentityDocument tipoDocumento) {
        this.tipoDocumento = tipoDocumento;
    }

    public String getNumeroDocumento() {
        return numeroDocumento;
    }

    public void setNumeroDocumento(String numeroDocumento) {
        this.numeroDocumento = numeroDocumento;
    }

    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(String telefono) {
        this.telefono = telefono;
    }

    public String getDireccion() {
        return direccion;
    }

    public void setDireccion(String direccion) {
        this.direccion = direccion;
    }

    public LocalDate getFechaNacimiento() {
        return fechaNacimiento;
    }

    public void setFechaNacimiento(LocalDate fechaNacimiento) {
        this.fechaNacimiento = fechaNacimiento;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getTipoCliente() {
        return tipoCliente;
    }

    public void setTipoCliente(String tipoCliente) {
        this.tipoCliente = tipoCliente;
    }

    public State getEstado() {
        return estado;
    }

    public void setEstado(State estado) {
        this.estado = estado;
    }

    public int getNumeroCompras() {
        return numeroCompras;
    }

    public void setNumeroCompras(int numeroCompras) {
        this.numeroCompras = numeroCompras;
    }

    public double getTotalComprado() {
        return totalComprado;
    }

    public void setTotalComprado(double totalComprado) {
        this.totalComprado = totalComprado;
    }

    public LocalDate getUltimaCompra() {
        return ultimaCompra;
    }

    public void setUltimaCompra(LocalDate ultimaCompra) {
        this.ultimaCompra = ultimaCompra;
    }
}