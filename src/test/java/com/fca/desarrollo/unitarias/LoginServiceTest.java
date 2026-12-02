package com.fca.desarrollo.unitarias;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.*;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.stubbing.Answer;

import com.fca.desarrollo.unitarias.unitcrud.dao.IDAOUsuario;
import com.fca.desarrollo.unitarias.unitcrud.dao.modelo.Usuario;
import com.fca.desarrollo.unitarias.unitcrud.servicio.LoginService;

@ExtendWith(MockitoExtension.class)
public class LoginServiceTest {

    @Mock
    private IDAOUsuario dao;

    @InjectMocks
    private LoginService loginService;

    private Map<String, Usuario> baseDatos;

    @BeforeEach
    void setUp() {
        baseDatos = new HashMap<>();

        Usuario juan = new Usuario("Juan Pérez", "juan@correo.com", "secreto123");
        juan.setId(1);
        baseDatos.put(juan.getEmail(), juan);
    }

    private Answer<Usuario> buscarUsuarioEnBD() {
        return invocation -> {
            String email = invocation.getArgument(0);
            if (email == null) {
                return null;
            }
            return baseDatos.get(email);
        };
    }

    @Test
    @DisplayName("Camino feliz: login exitoso cuando el usuario existe en el HashMap y la contraseña coincide")
    void testLoginCaminoFeliz() {
        // Arrange
        when(dao.findByUserName(nullable(String.class))).thenAnswer(buscarUsuarioEnBD());

        // Act
        boolean resultado = loginService.login("juan@correo.com", "secreto123");

        // Assert
        assertTrue(resultado, "El login debería retornar true cuando las credenciales son válidas");
        verify(dao, times(1)).findByUserName("juan@correo.com");
        verifyNoMoreInteractions(dao);
    }

    @Test
    @DisplayName("Variación: login exitoso con distinta instancia de String en contraseña (equals)")
    void testLoginPasswordDistintaInstanciaString() {
        // Arrange
        when(dao.findByUserName(nullable(String.class))).thenAnswer(buscarUsuarioEnBD());
        String passwordNuevaInstancia = new String("secreto123");

        // Act
        boolean resultado = loginService.login("juan@correo.com", passwordNuevaInstancia);

        // Assert
        assertTrue(resultado, "Debe aceptar contraseñas iguales por contenido aunque no compartan referencia");
        verify(dao, times(1)).findByUserName("juan@correo.com");
    }

    @Test
    @DisplayName("Variación: login fallido cuando la contraseña es incorrecta")
    void testLoginPasswordIncorrecto() {
        // Arrange
        when(dao.findByUserName(nullable(String.class))).thenAnswer(buscarUsuarioEnBD());

        // Act
        boolean resultado = loginService.login("juan@correo.com", "passwordInvalido");

        // Assert
        assertFalse(resultado, "El login debería retornar false cuando la contraseña no coincide");
        verify(dao, times(1)).findByUserName("juan@correo.com");
    }

    @Test
    @DisplayName("Variación: login fallido cuando el usuario no existe en el HashMap")
    void testLoginUsuarioNoExiste() {
        // Arrange
        when(dao.findByUserName(nullable(String.class))).thenAnswer(buscarUsuarioEnBD());

        // Act
        boolean resultado = loginService.login("noexiste@correo.com", "secreto123");

        // Assert
        assertFalse(resultado, "El login debería retornar false cuando el usuario no existe");
        verify(dao, times(1)).findByUserName("noexiste@correo.com");
    }

    @Test
    @DisplayName("Variación: login fallido cuando la contraseña ingresada es nula o vacía")
    void testLoginPasswordIngresadoNuloOVacio() {
        // Arrange
        when(dao.findByUserName(nullable(String.class))).thenAnswer(buscarUsuarioEnBD());

        // Act
        boolean resultadoNull = loginService.login("juan@correo.com", null);
        boolean resultadoVacio = loginService.login("juan@correo.com", "");

        // Assert
        assertFalse(resultadoNull, "El login debería retornar false si el password es null");
        assertFalse(resultadoVacio, "El login debería retornar false si el password está vacío");
        verify(dao, times(2)).findByUserName("juan@correo.com");
    }

    @Test
    @DisplayName("Variación: login fallido cuando el usuario en BD tiene contraseña nula")
    void testLoginUsuarioConPasswordNulaEnBD() {
        // Arrange
        Usuario sinPassword = new Usuario("Sin Pass", "sinpass@correo.com", null);
        sinPassword.setId(2);
        baseDatos.put(sinPassword.getEmail(), sinPassword);
        when(dao.findByUserName(nullable(String.class))).thenAnswer(buscarUsuarioEnBD());

        // Act
        boolean conTexto = loginService.login("sinpass@correo.com", "cualquiera");
        boolean conNull = loginService.login("sinpass@correo.com", null);

        // Assert
        assertFalse(conTexto, "Debe retornar false si la contraseña almacenada es null");
        assertFalse(conNull, "Debe retornar false aunque ambos passwords sean null");
        verify(dao, times(2)).findByUserName("sinpass@correo.com");
    }

    @Test
    @DisplayName("Variación: login fallido cuando el email es nulo o vacío")
    void testLoginEmailNuloOVacio() {
        // Arrange
        when(dao.findByUserName(nullable(String.class))).thenAnswer(buscarUsuarioEnBD());

        // Act
        boolean resultadoNull = loginService.login(null, "secreto123");
        boolean resultadoVacio = loginService.login("", "secreto123");

        // Assert
        assertFalse(resultadoNull, "Debe retornar false cuando el email es null");
        assertFalse(resultadoVacio, "Debe retornar false cuando el email está vacío");
        verify(dao, times(1)).findByUserName(null);
        verify(dao, times(1)).findByUserName("");
    }

    @Test
    @DisplayName("Variación: múltiples usuarios en el HashMap rechaza credenciales cruzadas")
    void testLoginMultiplesUsuariosCredencialesCruzadas() {
        // Arrange
        Usuario ana = new Usuario("Ana López", "ana@correo.com", "claveAna99");
        ana.setId(2);
        baseDatos.put(ana.getEmail(), ana);
        when(dao.findByUserName(nullable(String.class))).thenAnswer(buscarUsuarioEnBD());

        // Act & Assert
        assertFalse(loginService.login("juan@correo.com", "claveAna99"),
                "No debe autenticar con contraseña de otro usuario");
        assertTrue(loginService.login("ana@correo.com", "claveAna99"),
                "Debe autenticar cuando corresponde el usuario y su propia contraseña");
        verify(dao, times(1)).findByUserName("juan@correo.com");
        verify(dao, times(1)).findByUserName("ana@correo.com");
    }
}
