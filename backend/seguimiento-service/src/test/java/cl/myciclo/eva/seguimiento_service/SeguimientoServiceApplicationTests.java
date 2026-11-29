package cl.myciclo.eva.seguimiento_service;

import cl.myciclo.eva.seguimiento_service.config.JwtTokenService;
import cl.myciclo.eva.seguimiento_service.config.SecurityConfig;
import jakarta.servlet.Filter;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.test.context.TestPropertySource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

@SpringBootTest
@TestPropertySource(properties = {
        "SEGUIMIENTO_DB_URL=jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1;MODE=PostgreSQL",
        "SEGUIMIENTO_DB_USER=sa",
        "SEGUIMIENTO_DB_PASSWORD=",
        "SEGUIMIENTO_DB_DRIVER=org.h2.Driver",
        "JWT_SECRET=MiClaveSuperSecretaDeAlMenos32CaracteresMyCiclo2026!",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false"
})
class SeguimientoServiceApplicationTests {

    @Autowired
    private SecurityFilterChain securityFilterChain;

    @Autowired
    private JwtTokenService jwtTokenService;

    @AfterEach
    void limpiarAutenticacion() {
        SecurityContextHolder.clearContext();
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"Basic credenciales-de-prueba", "Bearer token-invalido"})
    void filtroContinuaSinAutenticarCuandoNoHayBearerValido(String encabezado) throws Exception {
        ejecutarFiltro(encabezado, () ->
                assertNull(SecurityContextHolder.getContext().getAuthentication()));
    }

    @Test
    void filtroAutenticaConUnBearerValido() throws Exception {
        ejecutarFiltro(encabezadoValido(), () ->
                assertEquals(42L, SecurityContextHolder.getContext().getAuthentication().getPrincipal()));
    }

    @Test
    void filtroConservaLaAutenticacionExistente() throws Exception {
        Authentication existente = new UsernamePasswordAuthenticationToken(7L, null);
        SecurityContextHolder.getContext().setAuthentication(existente);

        ejecutarFiltro(encabezadoValido(), () ->
                assertSame(existente, SecurityContextHolder.getContext().getAuthentication()));
    }

    private String encabezadoValido() {
        return "Bearer " + jwtTokenService.generarTokenPrueba(42L, "prueba@example.com");
    }

    private void ejecutarFiltro(String encabezado, Runnable verificarAutenticacion) throws Exception {
        Filter filtro = securityFilterChain.getFilters().stream()
                .filter(filter -> filter.getClass().getEnclosingClass() == SecurityConfig.class)
                .findFirst()
                .orElseThrow();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/seguimiento/bitacoras");
        if (encabezado != null) {
            request.addHeader("Authorization", encabezado);
        }
        MockFilterChain chain = new MockFilterChain();
        filtro.doFilter(request, new MockHttpServletResponse(), chain);
        assertSame(request, chain.getRequest());
        verificarAutenticacion.run();
    }

}
