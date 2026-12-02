package com.fca.desarrollo.unitarias;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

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
import com.fca.desarrollo.unitarias.unitcrud.servicio.UsuarioServicio;

@ExtendWith(MockitoExtension.class)
public class UsuarioServicioTest {

    @Mock
    private IDAOUsuario dao;

    @InjectMocks
    private UsuarioServicio usuarioServicio;

    private Map<Integer, Usuario> baseDatos;
    private int secuenciaId;

    @BeforeEach
    void setUp() {
        baseDatos = new HashMap<>();
        secuenciaId = 1;
    }

    private Answer<Usuario> buscarPorEmailEnBD() {
        return invocation -> {
            String email = invocation.getArgument(0);
            if (email == null) {
                return null;
            }
            return baseDatos.values().stream()
                    .filter(u -> Objects.equals(email, u.getEmail()))
                    .findFirst()
                    .orElse(null);
        };
    }

    private Answer<Integer> guardarEnBD() {
        return invocation -> {
            Usuario usuario = invocation.getArgument(0);
            int idGenerado = secuenciaId++;
            Usuario almacenado = new Usuario(
                    usuario.getNombre(),
                    usuario.getEmail(),
                    usuario.getPassword());
            almacenado.setId(idGenerado);
            baseDatos.put(idGenerado, almacenado);
            return idGenerado;
        };
    }

    private Answer<Usuario> buscarPorIdEnBD() {
        return invocation -> {
            int id = invocation.getArgument(0);
            return baseDatos.get(id);
        };
    }

    private Answer<List<Usuario>> listarTodosEnBD() {
        return invocation -> new ArrayList<>(baseDatos.values());
    }

    private Answer<Usuario> actualizarEnBD() {
        return invocation -> {
            Usuario usuario = invocation.getArgument(0);
            Usuario copia = new Usuario(
                    usuario.getNombre(),
                    usuario.getEmail(),
                    usuario.getPassword());
            copia.setId(usuario.getId());
            baseDatos.put(usuario.getId(), copia);
            return copia;
        };
    }

    private Answer<Boolean> eliminarPorIdEnBD() {
        return invocation -> {
            int id = invocation.getArgument(0);
            return baseDatos.remove(id) != null;
        };
    }

    private Usuario insertarEnBD(String nombre, String email, String password) {
        int id = secuenciaId++;
        Usuario usuario = new Usuario(nombre, email, password);
        usuario.setId(id);
        baseDatos.put(id, usuario);
        return usuario;
    }

    // ==========================================
    // 1. PRUEBAS PARA createUser
    // ==========================================

    @Test
    @DisplayName("createUser - Camino feliz: crea el usuario, asigna el id y lo guarda en el HashMap")
    void testCreateUserCaminoFeliz() {
        // Arrange
        when(dao.findUserByEmail(anyString())).thenAnswer(buscarPorEmailEnBD());
        when(dao.save(any(Usuario.class))).thenAnswer(guardarEnBD());

        // Act
        Usuario creado = usuarioServicio.createUser("Ana López", "ana@correo.com", "clave1234");

        // Assert
        assertNotNull(creado);
        assertEquals(1, creado.getId());
        assertEquals("Ana López", creado.getNombre());
        assertEquals("ana@correo.com", creado.getEmail());
        assertEquals("clave1234", creado.getPassword());

        assertEquals(1, baseDatos.size());
        Usuario enBD = baseDatos.get(1);
        assertNotNull(enBD);
        assertEquals("ana@correo.com", enBD.getEmail());

        verify(dao, times(1)).findUserByEmail("ana@correo.com");
        verify(dao, times(1)).save(any(Usuario.class));
    }

    @Test
    @DisplayName("createUser - Variación: si el email ya está registrado retorna el existente sin duplicar")
    void testCreateUserEmailYaRegistradoNoDuplica() {
        // Arrange
        Usuario existente = insertarEnBD("Ana Original", "ana@correo.com", "clave1234");
        when(dao.findUserByEmail(anyString())).thenAnswer(buscarPorEmailEnBD());

        // Act
        Usuario resultado = usuarioServicio.createUser("Ana Nueva", "ana@correo.com", "otraClave1");

        // Assert
        assertSame(existente, resultado);
        assertEquals(1, baseDatos.size());
        verify(dao, times(1)).findUserByEmail("ana@correo.com");
        verify(dao, never()).save(any(Usuario.class));
    }

    @Test
    @DisplayName("createUser - Variación: retorna null cuando el nombre es nulo, vacío o solo espacios")
    void testCreateUserNombreInvalido() {
        assertNull(usuarioServicio.createUser(null, "ana@correo.com", "clave1234"));
        assertNull(usuarioServicio.createUser("", "ana@correo.com", "clave1234"));
        assertNull(usuarioServicio.createUser("   ", "ana@correo.com", "clave1234"));
        assertTrue(baseDatos.isEmpty());
        verifyNoInteractions(dao);
    }

    @Test
    @DisplayName("createUser - Variación: retorna null cuando el email es nulo o no contiene @")
    void testCreateUserEmailInvalido() {
        assertNull(usuarioServicio.createUser("Ana", null, "clave1234"));
        assertNull(usuarioServicio.createUser("Ana", "correo_invalido.com", "clave1234"));
        assertTrue(baseDatos.isEmpty());
        verifyNoInteractions(dao);
    }

    @Test
    @DisplayName("createUser - Variación: retorna null cuando la contraseña es nula o está fuera de 8 a 16 caracteres")
    void testCreateUserPasswordInvalida() {
        assertNull(usuarioServicio.createUser("Ana", "ana@correo.com", null));
        assertNull(usuarioServicio.createUser("Ana", "ana@correo.com", "1234567"));
        assertNull(usuarioServicio.createUser("Ana", "ana@correo.com", "12345678901234567"));
        assertTrue(baseDatos.isEmpty());
        verifyNoInteractions(dao);
    }

    @Test
    @DisplayName("createUser - Variación: acepta contraseñas en los límites exactos de 8 y 16 caracteres")
    void testCreateUserPasswordLimitesValidos() {
        // Arrange
        when(dao.findUserByEmail(anyString())).thenAnswer(buscarPorEmailEnBD());
        when(dao.save(any(Usuario.class))).thenAnswer(guardarEnBD());

        // Act
        Usuario min = usuarioServicio.createUser("User Min", "min@correo.com", "12345678");
        Usuario max = usuarioServicio.createUser("User Max", "max@correo.com", "1234567890123456");

        // Assert
        assertNotNull(min);
        assertNotNull(max);
        assertEquals(1, min.getId());
        assertEquals(2, max.getId());
        assertEquals(2, baseDatos.size());
    }

    // ==========================================
    // 2. PRUEBAS PARA findAllUsers
    // ==========================================

    @Test
    @DisplayName("findAllUsers - Camino feliz: recupera todos los usuarios almacenados en el HashMap")
    void testFindAllUsersCaminoFeliz() {
        // Arrange
        insertarEnBD("Ana", "ana@correo.com", "clave1234");
        insertarEnBD("Luis", "luis@correo.com", "clave5678");
        when(dao.findAll()).thenAnswer(listarTodosEnBD());

        // Act
        List<Usuario> resultado = usuarioServicio.findAllUsers();

        // Assert
        assertNotNull(resultado);
        assertEquals(2, resultado.size());
        verify(dao, times(1)).findAll();
    }

    @Test
    @DisplayName("findAllUsers - Variación: retorna lista vacía cuando no existen registros")
    void testFindAllUsersSinRegistros() {
        // Arrange
        when(dao.findAll()).thenAnswer(listarTodosEnBD());

        // Act
        List<Usuario> resultado = usuarioServicio.findAllUsers();

        // Assert
        assertNotNull(resultado);
        assertTrue(resultado.isEmpty());
        verify(dao, times(1)).findAll();
    }

    @Test
    @DisplayName("findAllUsers - Variación: retorna lista vacía cuando el DAO devuelve null")
    void testFindAllUsersDaoRetornaNull() {
        // Arrange
        when(dao.findAll()).thenAnswer(invocation -> null);

        // Act
        List<Usuario> resultado = usuarioServicio.findAllUsers();

        // Assert
        assertNotNull(resultado, "findAllUsers nunca debe retornar null");
        assertTrue(resultado.isEmpty());
        verify(dao, times(1)).findAll();
    }

    // ==========================================
    // 3. PRUEBAS PARA findUserByEmail
    // ==========================================

    @Test
    @DisplayName("findUserByEmail - Camino feliz: retorna el usuario correcto cuando el correo existe")
    void testFindUserByEmailCaminoFeliz() {
        // Arrange
        insertarEnBD("Ana", "ana@correo.com", "clave1234");
        insertarEnBD("Luis", "luis@correo.com", "clave5678");
        when(dao.findUserByEmail(nullable(String.class))).thenAnswer(buscarPorEmailEnBD());

        // Act
        Usuario encontrado = usuarioServicio.findUserByEmail("ana@correo.com");

        // Assert
        assertNotNull(encontrado);
        assertEquals(1, encontrado.getId());
        assertEquals("Ana", encontrado.getNombre());
        assertEquals("ana@correo.com", encontrado.getEmail());
        verify(dao, times(1)).findUserByEmail("ana@correo.com");
    }

    @Test
    @DisplayName("findUserByEmail - Variación: retorna null cuando el usuario no existe")
    void testFindUserByEmailInexistente() {
        // Arrange
        insertarEnBD("Ana", "ana@correo.com", "clave1234");
        when(dao.findUserByEmail(nullable(String.class))).thenAnswer(buscarPorEmailEnBD());

        // Act
        Usuario resultado = usuarioServicio.findUserByEmail("nadie@correo.com");

        // Assert
        assertNull(resultado);
        verify(dao, times(1)).findUserByEmail("nadie@correo.com");
    }

    @Test
    @DisplayName("findUserByEmail - Variación: datos no válidos (null, vacío o sin @) delegan al DAO y retornan null")
    void testFindUserByEmailDatosNoValidos() {
        // Arrange
        when(dao.findUserByEmail(nullable(String.class))).thenAnswer(buscarPorEmailEnBD());

        // Act & Assert
        assertNull(usuarioServicio.findUserByEmail(null));
        assertNull(usuarioServicio.findUserByEmail(""));
        assertNull(usuarioServicio.findUserByEmail("sin_arroba"));
        verify(dao, times(3)).findUserByEmail(nullable(String.class));
    }

    // ==========================================
    // 4. PRUEBAS PARA findUserById
    // ==========================================

    @Test
    @DisplayName("findUserById - Camino feliz: retorna el usuario correcto cuando el id existe")
    void testFindUserByIdCaminoFeliz() {
        // Arrange
        Usuario guardado = insertarEnBD("Luis", "luis@correo.com", "clave1234");
        when(dao.findById(anyInt())).thenAnswer(buscarPorIdEnBD());

        // Act
        Usuario encontrado = usuarioServicio.findUserById(guardado.getId());

        // Assert
        assertNotNull(encontrado);
        assertEquals(guardado.getId(), encontrado.getId());
        assertEquals("Luis", encontrado.getNombre());
        assertEquals("luis@correo.com", encontrado.getEmail());
        verify(dao, times(1)).findById(guardado.getId());
    }

    @Test
    @DisplayName("findUserById - Variación: retorna null cuando el id no existe en la BD")
    void testFindUserByIdInexistente() {
        // Arrange
        insertarEnBD("Luis", "luis@correo.com", "clave1234");
        when(dao.findById(anyInt())).thenAnswer(buscarPorIdEnBD());

        // Act
        Usuario resultado = usuarioServicio.findUserById(999);

        // Assert
        assertNull(resultado);
        verify(dao, times(1)).findById(999);
    }

    @Test
    @DisplayName("findUserById - Variación: ids no válidos (0 y negativo) delegan al DAO y retornan null")
    void testFindUserByIdNoValidos() {
        // Arrange
        when(dao.findById(anyInt())).thenAnswer(buscarPorIdEnBD());

        // Act & Assert
        assertNull(usuarioServicio.findUserById(0));
        assertNull(usuarioServicio.findUserById(-5));
        verify(dao, times(2)).findById(anyInt());
    }

    // ==========================================
    // 5. PRUEBAS PARA updateUser
    // ==========================================

    @Test
    @DisplayName("updateUser - Camino feliz: actualiza nombre y contraseña válidos juntos manteniendo el email original")
    void testUpdateUserCaminoFeliz() {
        // Arrange
        Usuario original = insertarEnBD("Nombre Viejo", "ana@correo.com", "claveVieja");
        when(dao.findById(anyInt())).thenAnswer(buscarPorIdEnBD());
        when(dao.update(any(Usuario.class))).thenAnswer(actualizarEnBD());

        Usuario cambios = new Usuario("Nombre Nuevo", "otro@correo.com", "nuevaClave12");
        cambios.setId(original.getId());

        // Act
        Usuario actualizado = usuarioServicio.updateUser(cambios);

        // Assert
        assertNotNull(actualizado);
        assertEquals("Nombre Nuevo", actualizado.getNombre());
        assertEquals("nuevaClave12", actualizado.getPassword());
        assertEquals("ana@correo.com", actualizado.getEmail(),
                "La implementación no modifica el email al actualizar");
        assertEquals("Nombre Nuevo", baseDatos.get(original.getId()).getNombre());
        assertEquals("nuevaClave12", baseDatos.get(original.getId()).getPassword());
        verify(dao, times(1)).findById(original.getId());
        verify(dao, times(1)).update(any(Usuario.class));
    }

    @Test
    @DisplayName("updateUser - Variación: actualiza solo el nombre cuando la contraseña no es válida o es null")
    void testUpdateUserSoloNombre() {
        // Arrange
        Usuario original = insertarEnBD("Nombre Viejo", "ana@correo.com", "claveOriginal");
        when(dao.findById(anyInt())).thenAnswer(buscarPorIdEnBD());
        when(dao.update(any(Usuario.class))).thenAnswer(actualizarEnBD());

        Usuario cambios = new Usuario("Nombre Nuevo", "ana@correo.com", null);
        cambios.setId(original.getId());

        // Act
        Usuario actualizado = usuarioServicio.updateUser(cambios);

        // Assert
        assertEquals("Nombre Nuevo", actualizado.getNombre());
        assertEquals("claveOriginal", actualizado.getPassword());
        verify(dao, times(1)).update(any(Usuario.class));
    }

    @Test
    @DisplayName("updateUser - Variación: actualiza solo la contraseña cuando el nombre es null o vacío")
    void testUpdateUserSoloPassword() {
        // Arrange
        Usuario original = insertarEnBD("Nombre Original", "ana@correo.com", "claveVieja");
        when(dao.findById(anyInt())).thenAnswer(buscarPorIdEnBD());
        when(dao.update(any(Usuario.class))).thenAnswer(actualizarEnBD());

        Usuario cambios = new Usuario(null, "ana@correo.com", "claveNueva123");
        cambios.setId(original.getId());

        // Act
        Usuario actualizado = usuarioServicio.updateUser(cambios);

        // Assert
        assertEquals("Nombre Original", actualizado.getNombre());
        assertEquals("claveNueva123", actualizado.getPassword());
        verify(dao, times(1)).update(any(Usuario.class));
    }

    @Test
    @DisplayName("updateUser - Variación: ignora nombre vacío/espacios y contraseña fuera de 8 a 16 caracteres")
    void testUpdateUserValoresInvalidosSeIgnoran() {
        // Arrange
        Usuario original = insertarEnBD("Nombre Original", "ana@correo.com", "claveOriginal");
        when(dao.findById(anyInt())).thenAnswer(buscarPorIdEnBD());
        when(dao.update(any(Usuario.class))).thenAnswer(actualizarEnBD());

        Usuario corta = new Usuario("", "ana@correo.com", "1234567");
        corta.setId(original.getId());
        Usuario larga = new Usuario("   ", "ana@correo.com", "12345678901234567");
        larga.setId(original.getId());

        // Act
        Usuario res1 = usuarioServicio.updateUser(corta);
        Usuario res2 = usuarioServicio.updateUser(larga);

        // Assert
        assertEquals("Nombre Original", res1.getNombre());
        assertEquals("claveOriginal", res1.getPassword());
        assertEquals("Nombre Original", res2.getNombre());
        assertEquals("claveOriginal", res2.getPassword());
        verify(dao, times(2)).update(any(Usuario.class));
    }

    @Test
    @DisplayName("updateUser - Variación: intenta actualizar enviando los mismos datos sin modificar nada")
    void testUpdateUserSinModificarDatos() {
        // Arrange
        Usuario original = insertarEnBD("Ana López", "ana@correo.com", "clave1234");
        when(dao.findById(anyInt())).thenAnswer(buscarPorIdEnBD());
        when(dao.update(any(Usuario.class))).thenAnswer(actualizarEnBD());

        Usuario sinCambios = new Usuario("Ana López", "ana@correo.com", "clave1234");
        sinCambios.setId(original.getId());

        // Act
        Usuario actualizado = usuarioServicio.updateUser(sinCambios);

        // Assert
        assertEquals("Ana López", actualizado.getNombre());
        assertEquals("clave1234", actualizado.getPassword());
        assertEquals("ana@correo.com", actualizado.getEmail());
        verify(dao, times(1)).findById(original.getId());
        verify(dao, times(1)).update(any(Usuario.class));
    }

    @Test
    @DisplayName("updateUser - Variación: lanza IllegalArgumentException cuando el usuario no existe")
    void testUpdateUserNoExiste() {
        // Arrange
        when(dao.findById(anyInt())).thenAnswer(buscarPorIdEnBD());
        Usuario inexistente = new Usuario("Fantasma", "x@correo.com", "clave1234");
        inexistente.setId(404);

        // Act & Assert
        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> usuarioServicio.updateUser(inexistente));
        assertTrue(ex.getMessage().contains("404"));
        verify(dao, times(1)).findById(404);
        verify(dao, never()).update(any(Usuario.class));
    }

    @Test
    @DisplayName("updateUser - Variación: lanza NullPointerException si el objeto Usuario recibido es null")
    void testUpdateUserObjetoNulo() {
        assertThrows(NullPointerException.class, () -> usuarioServicio.updateUser(null));
        verifyNoInteractions(dao);
    }

    // ==========================================
    // 6. PRUEBAS PARA deleteUser
    // ==========================================

    @Test
    @DisplayName("deleteUser - Camino feliz: elimina el usuario existente del HashMap y retorna true")
    void testDeleteUserCaminoFeliz() {
        // Arrange
        Usuario guardado = insertarEnBD("Ana", "ana@correo.com", "clave1234");
        when(dao.findById(anyInt())).thenAnswer(buscarPorIdEnBD());
        when(dao.deleteById(anyInt())).thenAnswer(eliminarPorIdEnBD());

        // Act
        boolean eliminado = usuarioServicio.deleteUser(guardado.getId());

        // Assert
        assertTrue(eliminado);
        assertFalse(baseDatos.containsKey(guardado.getId()));
        verify(dao, times(1)).findById(guardado.getId());
        verify(dao, times(1)).deleteById(guardado.getId());
    }

    @Test
    @DisplayName("deleteUser - Variación: retorna false sin llamar a deleteById cuando el id no existe")
    void testDeleteUserIdInexistente() {
        // Arrange
        insertarEnBD("Ana", "ana@correo.com", "clave1234");
        when(dao.findById(anyInt())).thenAnswer(buscarPorIdEnBD());

        // Act
        boolean eliminado = usuarioServicio.deleteUser(999);

        // Assert
        assertFalse(eliminado);
        assertEquals(1, baseDatos.size());
        verify(dao, times(1)).findById(999);
        verify(dao, never()).deleteById(anyInt());
    }

    @Test
    @DisplayName("deleteUser - Variación: ids no válidos (0 y negativo) retornan false sin intentar eliminar")
    void testDeleteUserIdNoValido() {
        // Arrange
        when(dao.findById(anyInt())).thenAnswer(buscarPorIdEnBD());

        // Act & Assert
        assertFalse(usuarioServicio.deleteUser(0));
        assertFalse(usuarioServicio.deleteUser(-1));
        verify(dao, times(1)).findById(0);
        verify(dao, times(1)).findById(-1);
        verify(dao, never()).deleteById(anyInt());
    }
}
