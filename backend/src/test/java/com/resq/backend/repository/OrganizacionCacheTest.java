package com.resq.backend.repository;

import com.resq.backend.config.CacheConfig;
import com.resq.backend.dto.OrganizacionRequestDTO;
import com.resq.backend.entity.EstadoVerificacion;
import com.resq.backend.entity.Organizacion;
import com.resq.backend.entity.Usuario;
import com.resq.backend.service.EmailService;
import com.resq.backend.service.FotoStorageService;
import com.resq.backend.service.OrganizacionService;
import jakarta.validation.Validator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.cache.CacheManager;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * ST-03: el directorio de organizaciones verificadas sale de la cache y se
 * actualiza al registrar o editar una organizacion. Corre contra H2.
 */
@DataJpaTest
@Import({CacheConfig.class, OrganizacionService.class})
@TestPropertySource(properties = {
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@DisplayName("Cache del directorio de organizaciones (ST-03)")
class OrganizacionCacheTest {

    @MockBean FotoStorageService fotoStorage;
    @MockBean EmailService emailService;
    @MockBean Validator validator; // sin configurar devuelve "sin errores"

    @Autowired OrganizacionRepository organizaciones;
    @Autowired UsuarioRepository usuarios;
    @Autowired OrganizacionService servicio;
    @Autowired TestEntityManager em;
    @Autowired CacheManager cacheManager;

    private Usuario usuario(String email) {
        Usuario u = new Usuario();
        u.setNombre("Representante");
        u.setEmail(email);
        u.setPasswordHash("hash");
        u.setRol("USUARIO");
        return usuarios.save(u);
    }

    private Organizacion verificada(String nombre, String email) {
        Organizacion o = new Organizacion();
        o.setIdRepresentante(usuario("rep-" + email).getIdUsuario());
        o.setNombre(nombre);
        o.setTipo("REFUGIO");
        o.setDireccion("Calle 1");
        o.setTelefono("70000000");
        o.setEmail(email);
        o.setEstadoVerificacion(EstadoVerificacion.VERIFICADA);
        return organizaciones.save(o);
    }

    private OrganizacionRequestDTO datos(Long idRepresentante, String nombre, String email) {
        return new OrganizacionRequestDTO(idRepresentante, nombre, "REFUGIO", "Calle 1",
                "70000000", email, null, null, null);
    }

    /** Sin esto la cache y el test compartirian el mismo objeto en memoria. */
    private void limpiarContextoJpa() {
        em.flush();
        em.clear();
    }

    @Test
    @DisplayName("la segunda consulta sale de la cache y no ve cambios hechos por fuera")
    void segundaConsultaSaleDeLaCache() {
        verificada("Refugio Alfa", "alfa@resq.com");
        assertThat(servicio.consultarDirectorio(null, null)).hasSize(1);

        verificada("Refugio Beta", "beta@resq.com"); // directo al repositorio: no invalida
        limpiarContextoJpa();

        assertThat(servicio.consultarDirectorio(null, null)).hasSize(1);
    }

    @Test
    @DisplayName("editar una organizacion actualiza el directorio")
    void editarActualizaElDirectorio() {
        Organizacion alfa = verificada("Refugio Alfa", "alfa@resq.com");
        assertThat(servicio.consultarDirectorio(null, null))
                .extracting(Organizacion::getNombre).containsExactly("Refugio Alfa");
        limpiarContextoJpa();

        servicio.actualizar(alfa.getIdOrganizacion(),
                datos(alfa.getIdRepresentante(), "Refugio Alfa Renovado", "alfa@resq.com"), null, false);
        limpiarContextoJpa();

        assertThat(servicio.consultarDirectorio(null, null))
                .extracting(Organizacion::getNombre).containsExactly("Refugio Alfa Renovado");
    }

    @Test
    @DisplayName("registrar una organizacion invalida la cache")
    void registrarInvalidaLaCache() {
        verificada("Refugio Alfa", "alfa@resq.com");
        assertThat(servicio.consultarDirectorio(null, null)).hasSize(1);

        verificada("Refugio Beta", "beta@resq.com");
        limpiarContextoJpa();

        Usuario nuevo = usuario("nuevo@resq.com");
        servicio.registrar(datos(nuevo.getIdUsuario(), "Refugio Gamma", "gamma@resq.com"), null);
        limpiarContextoJpa();

        // Gamma queda PENDIENTE (no sale), pero la cache se vacio y ahora se ve Beta.
        assertThat(servicio.consultarDirectorio(null, null))
                .extracting(Organizacion::getNombre)
                .containsExactlyInAnyOrder("Refugio Alfa", "Refugio Beta");
    }
        /** Cada prueba empieza con la cache vacia: la base se reinicia, la cache no. */
    @BeforeEach
    void vaciarCache() {
        cacheManager.getCacheNames().forEach(nombre -> cacheManager.getCache(nombre).clear());
    }
}