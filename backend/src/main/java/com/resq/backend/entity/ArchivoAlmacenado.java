package com.resq.backend.entity;

import jakarta.persistence.Basic;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.LocalDateTime;

/**
 * ST-02: un archivo subido por los usuarios (foto de reporte, logo, foto del chat
 * del caso o adjunto de un mensaje) guardado en la base de datos.
 *
 * Render borra el disco del servidor cada vez que reemplaza la instancia, asi que
 * los archivos viven aqui y no en el filesystem. El {@code nombre} es el mismo
 * UUID que ya forma parte de las URLs ({@code /api/reportes/fotos/{nombre}},
 * {@code /api/conversaciones/adjuntos/{nombre}}), por eso las referencias que ya
 * estan guardadas en reportes y mensajes siguen funcionando.
 */
@Entity
@Table(name = "archivo_almacenado",
        uniqueConstraints = @UniqueConstraint(name = "uk_archivo_espacio_nombre", columnNames = {"espacio", "nombre"}))
public class ArchivoAlmacenado {

    /** Tamano maximo de la columna: 16 MB (MEDIUMBLOB en MySQL). Las subidas se limitan a 5 MB. */
    public static final int MAX_BYTES_COLUMNA = 16 * 1024 * 1024 - 1;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_archivo")
    private Long idArchivo;

    /** Grupo del archivo: {@code reportes} o {@code mensajes}. */
    @Column(name = "espacio", nullable = false, length = 20)
    private String espacio;

    @Column(name = "nombre", nullable = false, length = 64)
    private String nombre;

    @Column(name = "content_type", nullable = false, length = 100)
    private String contentType;

    @Column(name = "tamano", nullable = false)
    private long tamano;

    @Lob
    @Basic(fetch = FetchType.LAZY)
    @Column(name = "datos", nullable = false, length = MAX_BYTES_COLUMNA)
    private byte[] datos;

    @Column(name = "fecha_creacion", nullable = false)
    private LocalDateTime fechaCreacion;

    protected ArchivoAlmacenado() {
    }

    public ArchivoAlmacenado(String espacio, String nombre, String contentType, byte[] datos) {
        this.espacio = espacio;
        this.nombre = nombre;
        this.contentType = contentType;
        this.datos = datos;
        this.tamano = datos.length;
    }

    @PrePersist
    void alCrear() {
        if (fechaCreacion == null) {
            fechaCreacion = LocalDateTime.now();
        }
    }

    public Long getIdArchivo() {
        return idArchivo;
    }

    public String getEspacio() {
        return espacio;
    }

    public String getNombre() {
        return nombre;
    }

    public String getContentType() {
        return contentType;
    }

    public long getTamano() {
        return tamano;
    }

    public byte[] getDatos() {
        return datos;
    }

    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }
}
