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


    // ==========================================
    // 5. PRUEBAS PARA updateUser
    // ==========================================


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

}
