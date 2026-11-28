package pe.edu.ulima.is2.viajes.cajanegra;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import pe.edu.ulima.is2.viajes.modelo.CategoriaCliente;
import pe.edu.ulima.is2.viajes.modelo.Cliente;
import pe.edu.ulima.is2.viajes.modelo.TipoDocumento;
import pe.edu.ulima.is2.viajes.repositorio.ClienteRepositoryEnMemoria;
import pe.edu.ulima.is2.viajes.servicio.RegistroClienteService;
import pe.edu.ulima.is2.viajes.servicio.ValidacionException;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.*;

class RegistrarClienteTest {

    private ClienteRepositoryEnMemoria repo;
    private RegistroClienteService service;
    // Fecha fija: 2026-06-15 -> Mayor de edad nacido hasta 2008-06-15
    private static final Clock RELOJ_FIJO = Clock.fixed(
            Instant.parse("2026-06-15T10:00:00Z"), ZoneOffset.UTC
    );

    @BeforeEach
    void setUp() {
        repo = new ClienteRepositoryEnMemoria();
        service = new RegistroClienteService(repo, RELOJ_FIJO);
    }

    @Test
    @DisplayName("CN01: Registro válido con DNI y limpieza de espacios/mayúsculas")
    void cn01_registroValidoDni() {
        Cliente c = service.registrar(
                "dni", " 12345678 ", "  María José Ñuñez Ü  ",
                "  Maria.Nunez@Correo.COM ", "1995-05-10"
        );
        assertNotNull(c);
        assertEquals(TipoDocumento.DNI, c.getTipoDocumento());
        assertEquals("12345678", c.getNumeroDocumento());
        assertEquals("María José Ñuñez Ü", c.getNombres());
        assertEquals("maria.nunez@correo.com", c.getEmail());
        assertEquals(LocalDate.of(1995, 5, 10), c.getFechaNacimiento());
        assertEquals(CategoriaCliente.REGULAR, c.getCategoria());
    }

    @Test
    @DisplayName("CN02: Registro válido con Pasaporte límite inferior (6 chars) y edad límite (18 años hoy)")
    void cn02_registroValidoPasaporteLimiteInferior() {
        Cliente c = service.registrar(
                "PASAPORTE", "ab1234", "Al",
                "al@test.pe", "2008-06-15"
        );
        assertEquals(TipoDocumento.PASAPORTE, c.getTipoDocumento());
        assertEquals("AB1234", c.getNumeroDocumento());
        assertEquals("Al", c.getNombres());
    }

    @Test
    @DisplayName("CN03: Registro válido con Pasaporte límite superior (12 chars) y nombres límite (60 chars)")
    void cn03_registroValidoPasaporteLimiteSuperior() {
        String nombre60 = "A".repeat(60);
        Cliente c = service.registrar(
                "Pasaporte", "ABC123456789", nombre60,
                "user@sub.dominio.org", "1980-01-01"
        );
        assertEquals("ABC123456789", c.getNumeroDocumento());
        assertEquals(60, c.getNombres().length());
    }

    @ParameterizedTest(name = "CN-INV [{index}]: campo esperado = {5}")
    @CsvSource(nullValues = "NULL", value = {
            "NULL, 12345678, Juan Perez, juan@mail.com, 2000-01-01, tipoDocumento",
            "'   ', 12345678, Juan Perez, juan@mail.com, 2000-01-01, tipoDocumento",
            "RUC, 12345678, Juan Perez, juan@mail.com, 2000-01-01, tipoDocumento",
            "DNI, NULL, Juan Perez, juan@mail.com, 2000-01-01, numeroDocumento",
            "DNI, 1234567, Juan Perez, juan@mail.com, 2000-01-01, numeroDocumento",
            "DNI, 123456789, Juan Perez, juan@mail.com, 2000-01-01, numeroDocumento",
            "DNI, 1234567A, Juan Perez, juan@mail.com, 2000-01-01, numeroDocumento",
            "PASAPORTE, AB123, Juan Perez, juan@mail.com, 2000-01-01, numeroDocumento",
            "PASAPORTE, ABC1234567890, Juan Perez, juan@mail.com, 2000-01-01, numeroDocumento",
            "PASAPORTE, AB-1234, Juan Perez, juan@mail.com, 2000-01-01, numeroDocumento",
            "PASAPORTE, ABÑ1234, Juan Perez, juan@mail.com, 2000-01-01, numeroDocumento",
            "DNI, 12345678, NULL, juan@mail.com, 2000-01-01, nombres",
            "DNI, 12345678, A, juan@mail.com, 2000-01-01, nombres",
            "DNI, 12345678, Juan2, juan@mail.com, 2000-01-01, nombres",
            "DNI, 12345678, Juan Perez, NULL, 2000-01-01, email",
            "DNI, 12345678, Juan Perez, juanmail.com, 2000-01-01, email",
            "DNI, 12345678, Juan Perez, juan@mail, 2000-01-01, email",
            "DNI, 12345678, Juan Perez, juan@mail.com, NULL, fechaNacimiento",
            "DNI, 12345678, Juan Perez, juan@mail.com, 15-05-2000, fechaNacimiento",
            "DNI, 12345678, Juan Perez, juan@mail.com, 2000-02-30, fechaNacimiento",
            "DNI, 12345678, Juan Perez, juan@mail.com, 2008-06-16, fechaNacimiento"
    })
    @DisplayName("CN04–CN24: Entradas inválidas por partición equivalente y límites")
    void cn_entradasInvalidas(String tipo, String num, String nombres, String email, String fecha, String campoEsperado) {
        ValidacionException ex = assertThrows(ValidacionException.class, () ->
                service.registrar(tipo, num, nombres, email, fecha)
        );
        assertEquals(campoEsperado, ex.getCampo());
        assertTrue(repo.listar().isEmpty(), "No debe persistirse un registro inválido");
    }

    @Test
    @DisplayName("CN25: Nombre con 61 caracteres (límite superior + 1) lanza ValidacionException")
    void cn25_nombreExcedeMaximo() {
        String nombre61 = "A".repeat(61);
        ValidacionException ex = assertThrows(ValidacionException.class, () ->
                service.registrar("DNI", "12345678", nombre61, "juan@mail.com", "2000-01-01")
        );
        assertEquals("nombres", ex.getCampo());
        assertTrue(repo.listar().isEmpty(), "No debe persistirse un nombre inválido");
    }

    @Test
    @DisplayName("CN26: DNI duplicado lanza ValidacionException")
    void cn26_dniDuplicado() {
        service.registrar("DNI", "87654321", "Carlos Ruiz", "carlos@mail.com", "1990-01-01");
        ValidacionException ex = assertThrows(ValidacionException.class, () ->
                service.registrar("DNI", "87654321", "Otro Nombre", "otro@mail.com", "1992-01-01")
        );
        assertEquals("numeroDocumento", ex.getCampo());
        assertEquals(1, repo.listar().size(), "El registro original debe mantenerse intacto");
        assertEquals("Carlos Ruiz", repo.listar().get(0).getNombres());
    }

    @Test
    @Tag("defecto")
    @DisplayName("DEF-01 (CN27): Pasaporte duplicado ignorando mayúsculas/minúsculas")
    void cn27_pasaporteDuplicadoCaseInsensitive() {
        service.registrar("PASAPORTE", "XY987654", "Carlos Ruiz", "carlos@mail.com", "1990-01-01");
        ValidacionException ex = assertThrows(ValidacionException.class, () ->
                service.registrar("PASAPORTE", "xy987654", "Otro Nombre", "otro@mail.com", "1992-01-01")
        );
        assertEquals("numeroDocumento", ex.getCampo());
        assertEquals(1, repo.listar().size(), "El registro original debe mantenerse intacto");
        assertEquals("Carlos Ruiz", repo.listar().get(0).getNombres());
    }
}
