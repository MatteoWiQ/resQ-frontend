package com.resq.backend.repository;

import com.resq.backend.entity.EstadoRevision;
import com.resq.backend.entity.Reporte;
import org.springframework.data.jpa.domain.Specification;

import java.util.Collection;
import java.util.Locale;

/**
 * ST-01: filtros de los listados de reportes expresados como criterios JPA.
 *
 * Con ellos los listados paginados filtran en la base de datos (y no en memoria
 * despues de traer todo), asi el total de elementos y las paginas salen bien.
 * Cada filtro replica la regla que ya usaba el listado sin paginar.
 */
public final class ReporteSpecs {

    private ReporteSpecs() {
    }

    /** Oculta los reportes rechazados; los que no tienen revision (null) se ven. */
    public static Specification<Reporte> visibles() {
        return (r, q, cb) -> cb.or(
                cb.isNull(r.get("estadoRevision")),
                cb.notEqual(r.get("estadoRevision"), EstadoRevision.RECHAZADO));
    }

    /** Estado del caso dentro de la lista dada. */
    public static Specification<Reporte> estadoEn(Collection<String> estados) {
        return (r, q, cb) -> r.get("estado").in(estados);
    }

    /** Mismo criterio que HU-24: el texto en la descripcion o en el tipo de caso. */
    public static Specification<Reporte> contieneTexto(String texto) {
        String patron = "%" + texto.toLowerCase(Locale.ROOT) + "%";
        return (r, q, cb) -> cb.or(
                cb.like(cb.lower(r.get("descripcion")), patron),
                cb.like(cb.lower(r.get("tipoCaso")), patron));
    }

    /** Reportes cuyo id esta en la lista (por ejemplo, los que buscan una necesidad). */
    public static Specification<Reporte> idEn(Collection<Long> ids) {
        return (r, q, cb) -> ids.isEmpty() ? cb.disjunction() : r.get("idReporte").in(ids);
    }

    public static Specification<Reporte> deOrganizacion(Long idOrganizacion) {
        return (r, q, cb) -> cb.equal(r.get("idOrganizacion"), idOrganizacion);
    }

    public static Specification<Reporte> sinOrganizacion() {
        return (r, q, cb) -> cb.isNull(r.get("idOrganizacion"));
    }

    public static Specification<Reporte> deUsuario(Long idUsuario) {
        return (r, q, cb) -> cb.equal(r.get("idUsuario"), idUsuario);
    }
}
