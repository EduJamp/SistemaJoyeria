-- CREACIÓN DE TABLAS MAESTRAS

CREATE TABLE Sede (
    id_sede SERIAL PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL,
    direccion VARCHAR(255),
    ciudad VARCHAR(100),
    telefono VARCHAR(20),
    es_principal BOOLEAN DEFAULT FALSE,
    estado VARCHAR(20) DEFAULT 'ACTIVO'
);

CREATE TABLE Cliente (
    id_cliente SERIAL PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL,
    apellido VARCHAR(100),
    tipo_documento VARCHAR(20),
    numero_documento VARCHAR(50),
    telefono VARCHAR(20),
    direccion VARCHAR(255),
    fecha_nacimiento DATE,
    email VARCHAR(100),
    tipo_cliente VARCHAR(50)
);
ALTER TABLE Cliente ADD COLUMN estado VARCHAR(20) DEFAULT 'ACTIVO';

select * from cliente

CREATE TABLE Categoria (
    id_categoria SERIAL PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL,
    descripcion TEXT
);

select * from categoria

CREATE TABLE MetodoPago (
    id_metodo_pago SERIAL PRIMARY KEY,
    nombre VARCHAR(50) NOT NULL,
    estado VARCHAR(20) DEFAULT 'ACTIVO'
);

select * from metodopago

-- TABLAS CON DEPENDENCIAS SIMPLES

CREATE TABLE Promocion (
    id_promocion SERIAL PRIMARY KEY,
    nombre VARCHAR(150) NOT NULL,
    estado VARCHAR(20) DEFAULT 'ACTIVO',
    descripcion TEXT,
    fecha_inicio DATE,
    fecha_fin DATE,
    porcentaje_descuento NUMERIC(5,2),
    color_fondo VARCHAR(20),
    id_sede INT REFERENCES Sede(id_sede) ON DELETE SET NULL
);

ALTER TABLE Promocion
ALTER COLUMN color_fondo TYPE VARCHAR(120);


CREATE TABLE Producto (
    id_producto SERIAL PRIMARY KEY,
    codigo_barras VARCHAR(100) UNIQUE,
    imagen VARCHAR(255),
    nombre VARCHAR(150) NOT NULL,
    descripcion TEXT,
    precio_unidad NUMERIC(10,2) NOT NULL,
    precio_3 NUMERIC(10,2),
    precio_6 NUMERIC(10,2),
    precio_12 NUMERIC(10,2),
    precio_paquete NUMERIC(10,2),
    estado VARCHAR(20) DEFAULT 'ACTIVO',
    id_categoria INT REFERENCES Categoria(id_categoria) ON DELETE SET NULL
);

CREATE TABLE Empleado (
    id_empleado SERIAL PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL,
    apellido VARCHAR(100) NOT NULL,
    tipo_documento VARCHAR(20),
    numero_documento VARCHAR(50),
    telefono VARCHAR(20),
    direccion VARCHAR(255),
    fecha_nacimiento DATE,
    salario NUMERIC(10,2),
    fecha_inicio DATE,
    fecha_fin DATE,
    id_sede INT REFERENCES Sede(id_sede) ON DELETE SET NULL
);

-- TABLAS CON DEPENDENCIAS DE SEGUNDO NIVEL

CREATE TABLE Usuario (
    id_usuario SERIAL PRIMARY KEY,
    nombre_usuario VARCHAR(50) UNIQUE NOT NULL,
    password VARCHAR(255) NOT NULL,
    rol VARCHAR(50) NOT NULL,
    id_empleado INT REFERENCES Empleado(id_empleado) ON DELETE CASCADE
);

CREATE TABLE StockSede (
    id_producto INT REFERENCES Producto(id_producto) ON DELETE CASCADE,
    id_sede INT REFERENCES Sede(id_sede) ON DELETE CASCADE,
    cantidad_actual INT DEFAULT 0,
    PRIMARY KEY (id_producto, id_sede)
);

CREATE TABLE Caja (
    id_caja SERIAL PRIMARY KEY,
    monto_inicial NUMERIC(10,2) NOT NULL,
    monto_final_fisico NUMERIC(10,2),
    monto_final_sistema NUMERIC(10,2),
    fecha_apertura TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    observaciones_apertura TEXT,
    fecha_cierre TIMESTAMP,
    diferencia NUMERIC(10,2),
    observaciones_cierre TEXT,
    estado VARCHAR(20) DEFAULT 'ABIERTA',
    id_empleado INT REFERENCES Empleado(id_empleado) ON DELETE SET NULL,
    id_sede INT REFERENCES Sede(id_sede) ON DELETE SET NULL
);

CREATE TABLE Inventario (
    id_inventario SERIAL PRIMARY KEY,
    stock_sistema INT NOT NULL,
    stock_fisico INT NOT NULL,
    faltantes INT,
    sobrantes INT,
    impacto NUMERIC(10,2),
    estado VARCHAR(20),
    fecha_conteo TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    id_sede INT REFERENCES Sede(id_sede) ON DELETE SET NULL,
    id_empleado INT REFERENCES Empleado(id_empleado) ON DELETE SET NULL,
    id_producto INT REFERENCES Producto(id_producto) ON DELETE CASCADE
);

-- TABLA DE VENTAS Y SUS DETALLES

CREATE TABLE Venta (
    id_venta SERIAL PRIMARY KEY,
    tipo_comprobante VARCHAR(50),
    subtotal NUMERIC(10,2) NOT NULL,
    total NUMERIC(10,2) NOT NULL,
    ahorro NUMERIC(10,2) DEFAULT 0.00,
    fecha_venta DATE DEFAULT CURRENT_DATE,
    hora_venta TIME DEFAULT CURRENT_TIME,
    id_promocion INT REFERENCES Promocion(id_promocion) ON DELETE SET NULL,
    id_sede INT REFERENCES Sede(id_sede) ON DELETE SET NULL,
    id_empleado INT REFERENCES Empleado(id_empleado) ON DELETE SET NULL,
    id_cliente INT REFERENCES Cliente(id_cliente) ON DELETE SET NULL
);

CREATE TABLE Venta_MetodoPago (
    id_venta INT REFERENCES Venta(id_venta) ON DELETE CASCADE,
    id_metodo_pago INT REFERENCES MetodoPago(id_metodo_pago) ON DELETE CASCADE,
    monto NUMERIC(10,2) NOT NULL,
    PRIMARY KEY (id_venta, id_metodo_pago)
);

CREATE TABLE DetalleVenta (
    id_detalle_venta SERIAL PRIMARY KEY,
    cantidad INT NOT NULL,
    precio_unitario NUMERIC(10,2) NOT NULL,
    total_producto NUMERIC(10,2) NOT NULL,
    id_producto INT REFERENCES Producto(id_producto) ON DELETE SET NULL,
    id_venta INT REFERENCES Venta(id_venta) ON DELETE CASCADE
);

