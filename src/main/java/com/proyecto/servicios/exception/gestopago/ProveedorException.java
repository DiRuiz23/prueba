package com.proyecto.servicios.exception.gestopago;

import com.proyecto.servicios.entity.banco.TransaccionServicio;
import com.proyecto.servicios.exception.NegocioException;

public class ProveedorException extends NegocioException {

    private final String codigoRespuesta;
    private final TransaccionServicio transaccion;
    private final String nombreProducto;
    private final String leyenda;

    public ProveedorException(String mensaje, String codigoRespuesta) {
        this(mensaje, codigoRespuesta, null, null, null);
    }

    public ProveedorException(String mensaje, String codigoRespuesta, TransaccionServicio transaccion) {
        this(mensaje, codigoRespuesta, transaccion, null, null);
    }

    public ProveedorException(
            String mensaje,
            String codigoRespuesta,
            TransaccionServicio transaccion,
            String nombreProducto,
            String leyenda
    ) {
        super(mensaje);
        this.codigoRespuesta = codigoRespuesta;
        this.transaccion = transaccion;
        this.nombreProducto = nombreProducto;
        this.leyenda = leyenda;
    }

    public String getCodigoRespuesta() {
        return codigoRespuesta;
    }

    public TransaccionServicio getTransaccion() {
        return transaccion;
    }

    public String getNombreProducto() {
        return nombreProducto;
    }

    public String getLeyenda() {
        return leyenda;
    }
}

