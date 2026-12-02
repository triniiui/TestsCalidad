package com.fca.desarrollo.unitarias;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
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
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.stubbing.Answer;

import com.fca.desarrollo.unitarias.unitcrud.dao.IDAOUsuario;
import com.fca.desarrollo.unitarias.unitcrud.dao.modelo.Usuario;

@ExtendWith(MockitoExtension.class)
public class IDAOUsuarioTest {

    @Mock
    private IDAOUsuario dao;

    private Map<Integer, Usuario> baseDatos;
    private int secuenciaId;

    @BeforeEach
    void setUp() {
        baseDatos = new HashMap<>();
        secuenciaId = 1;
    }

    private Answer<Integer> guardarEnBD() {
        return invocation -> {
            Usuario u = invocation.getArgument(0);
            if (u == null) {
                return -1;
            }
            int idGenerado = secuenciaId++;
            Usuario copia = new Usuario(u.getNombre(), u.getEmail(), u.getPassword());
            copia.setId(idGenerado);
            baseDatos.put(idGenerado, copia);
            return idGenerado;
        };
    }

    private Answer<Usuario> buscarPorIdEnBD() {
        return invocation -> {
            int id = invocation.getArgument(0);
            return baseDatos.get(id);
        };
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

    private Answer<List<Usuario>> listarTodosEnBD() {
        return invocation -> new ArrayList<>(baseDatos.values());
    }

    private Answer<Usuario> actualizarEnBD() {
        return invocation -> {
            Usuario u = invocation.getArgument(0);
            if (u == null || !baseDatos.containsKey(u.getId())) {
                return null;
            }
            Usuario actualizado = new Usuario(u.getNombre(), u.getEmail(), u.getPassword());
            actualizado.setId(u.getId());
            baseDatos.put(u.getId(), actualizado);
            return actualizado;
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
        Usuario u = new Usuario(nombre, email, password);
        u.setId(id);
        baseDatos.put(id, u);
        return u;
    }

    // ==========================================
    // CAMINO FELIZ GENERAL Y save
    // ==========================================

    @Test
    @DisplayName("Camino feliz save: guarda un usuario en el HashMap y retorna el id generado")
    void testSaveCaminoFeliz() {
        // Arrange
        when(dao.save(any(Usuario.class))).thenAnswer(guardarEnBD());
        Usuario nuevo = new Usuario("Ana López", "ana@correo.com", "secreto123");

        // Act
        int idGenerado = dao.save(nuevo);

        // Assert
        assertEquals(1, idGenerado);
        assertEquals(1, baseDatos.size());
        Usuario guardado = baseDatos.get(idGenerado);
        assertNotNull(guardado);
        assertEquals("Ana López", guardado.getNombre());
        assertEquals("ana@correo.com", guardado.getEmail());
        assertEquals("secreto123", guardado.getPassword());
        verify(dao, times(1)).save(nuevo);
    }

    @Test
    @DisplayName("Variación save: múltiples inserciones generan ids autoincrementales en el HashMap")
    void testSaveMultiplesUsuariosIdsSecuenciales() {
        // Arrange
        when(dao.save(any(Usuario.class))).thenAnswer(guardarEnBD());

        // Act
        int id1 = dao.save(new Usuario("Uno", "uno@correo.com", "clave1234"));
        int id2 = dao.save(new Usuario("Dos", "dos@correo.com", "clave5678"));
        int id3 = dao.save(new Usuario("Tres", "tres@correo.com", "clave9012"));

        // Assert
        assertEquals(1, id1);
        assertEquals(2, id2);
        assertEquals(3, id3);
        assertEquals(3, baseDatos.size());
        verify(dao, times(3)).save(any(Usuario.class));
    }

    @Test
    @DisplayName("Variación save: usuario nulo retorna -1 y no modifica el HashMap")
    void testSaveUsuarioNulo() {
        // Arrange
        when(dao.save(nullable(Usuario.class))).thenAnswer(guardarEnBD());

        // Act
        int resultado = dao.save(null);

        // Assert
        assertEquals(-1, resultado);
        assertTrue(baseDatos.isEmpty());
        verify(dao, times(1)).save(null);
    }

    // ==========================================
    // findById
    // ==========================================

    @Test
    @DisplayName("Camino feliz findById: retorna el usuario correspondiente cuando existe en el HashMap")
    void testFindByIdCaminoFeliz() {
        // Arrange
        Usuario esperado = insertarEnBD("Juan Pérez", "juan@correo.com", "secreto123");
        when(dao.findById(anyInt())).thenAnswer(buscarPorIdEnBD());

        // Act
        Usuario encontrado = dao.findById(esperado.getId());

        // Assert
        assertNotNull(encontrado);
        assertEquals(esperado.getId(), encontrado.getId());
        assertEquals("juan@correo.com", encontrado.getEmail());
        verify(dao, times(1)).findById(esperado.getId());
    }

    @Test
    @DisplayName("Variación findById: retorna null cuando el id no existe o es inválido")
    void testFindByIdNoExiste() {
        // Arrange
        insertarEnBD("Juan Pérez", "juan@correo.com", "secreto123");
        when(dao.findById(anyInt())).thenAnswer(buscarPorIdEnBD());

        // Act & Assert
        assertNull(dao.findById(999));
        assertNull(dao.findById(0));
        assertNull(dao.findById(-1));
        verify(dao, times(3)).findById(anyInt());
    }

    // ==========================================
    // findUserByEmail
    // ==========================================

    @Test
    @DisplayName("Camino feliz findUserByEmail: retorna el usuario cuyo email existe en el HashMap")
    void testFindUserByEmailCaminoFeliz() {
        // Arrange
        insertarEnBD("Ana López", "ana@correo.com", "clave1234");
        insertarEnBD("Luis Ruiz", "luis@correo.com", "clave5678");
        when(dao.findUserByEmail(nullable(String.class))).thenAnswer(buscarPorEmailEnBD());

        // Act
        Usuario encontrado = dao.findUserByEmail("luis@correo.com");

        // Assert
        assertNotNull(encontrado);
        assertEquals("Luis Ruiz", encontrado.getNombre());
        assertEquals(2, encontrado.getId());
        verify(dao, times(1)).findUserByEmail("luis@correo.com");
    }

    @Test
    @DisplayName("Variación findUserByEmail: retorna null cuando el email no existe, es vacío o es nulo")
    void testFindUserByEmailNoExisteONulo() {
        // Arrange
        insertarEnBD("Ana López", "ana@correo.com", "clave1234");
        when(dao.findUserByEmail(nullable(String.class))).thenAnswer(buscarPorEmailEnBD());

        // Act & Assert
        assertNull(dao.findUserByEmail("desconocido@correo.com"));
        assertNull(dao.findUserByEmail(""));
        assertNull(dao.findUserByEmail(null));
        verify(dao, times(3)).findUserByEmail(nullable(String.class));
    }

    // ==========================================
    // findAll
    // ==========================================

    @Test
    @DisplayName("Camino feliz findAll: retorna todos los usuarios almacenados en el HashMap")
    void testFindAllCaminoFeliz() {
        // Arrange
        insertarEnBD("Ana", "ana@correo.com", "clave1234");
        insertarEnBD("Luis", "luis@correo.com", "clave5678");
        when(dao.findAll()).thenAnswer(listarTodosEnBD());

        // Act
        List<Usuario> lista = dao.findAll();

        // Assert
        assertNotNull(lista);
        assertEquals(2, lista.size());
        verify(dao, times(1)).findAll();
    }

    @Test
    @DisplayName("Variación findAll: retorna lista vacía cuando el HashMap no tiene registros")
    void testFindAllBaseDatosVacia() {
        // Arrange
        when(dao.findAll()).thenAnswer(listarTodosEnBD());

        // Act
        List<Usuario> lista = dao.findAll();

        // Assert
        assertNotNull(lista);
        assertTrue(lista.isEmpty());
        verify(dao, times(1)).findAll();
    }

    // ==========================================
    // update
    // ==========================================

    @Test
    @DisplayName("Camino feliz update: actualiza un usuario existente en el HashMap y lo retorna")
    void testUpdateCaminoFeliz() {
        // Arrange
        Usuario original = insertarEnBD("Nombre Viejo", "ana@correo.com", "claveVieja");
        when(dao.update(nullable(Usuario.class))).thenAnswer(actualizarEnBD());

        Usuario modificado = new Usuario("Nombre Nuevo", "ana@correo.com", "claveNueva");
        modificado.setId(original.getId());

        // Act
        Usuario resultado = dao.update(modificado);

        // Assert
        assertNotNull(resultado);
        assertEquals("Nombre Nuevo", resultado.getNombre());
        assertEquals("claveNueva", resultado.getPassword());
        assertEquals("Nombre Nuevo", baseDatos.get(original.getId()).getNombre());
        verify(dao, times(1)).update(modificado);
    }

    @Test
    @DisplayName("Variación update: retorna null cuando el usuario no existe o es nulo")
    void testUpdateUsuarioNoExisteONulo() {
        // Arrange
        when(dao.update(nullable(Usuario.class))).thenAnswer(actualizarEnBD());
        Usuario inexistente = new Usuario("Fantasma", "x@correo.com", "clave1234");
        inexistente.setId(404);

        // Act & Assert
        assertNull(dao.update(inexistente));
        assertNull(dao.update(null));
        assertTrue(baseDatos.isEmpty());
        verify(dao, times(2)).update(nullable(Usuario.class));
    }

    // ==========================================
    // deleteById
    // ==========================================

    @Test
    @DisplayName("Camino feliz deleteById: elimina un usuario existente del HashMap y retorna true")
    void testDeleteByIdCaminoFeliz() {
        // Arrange
        Usuario guardado = insertarEnBD("Ana", "ana@correo.com", "clave1234");
        when(dao.deleteById(anyInt())).thenAnswer(eliminarPorIdEnBD());

        // Act
        boolean eliminado = dao.deleteById(guardado.getId());

        // Assert
        assertTrue(eliminado);
        assertFalse(baseDatos.containsKey(guardado.getId()));
        assertTrue(baseDatos.isEmpty());
        verify(dao, times(1)).deleteById(guardado.getId());
    }

    @Test
    @DisplayName("Variación deleteById: retorna false si el id no existe o ya fue eliminado")
    void testDeleteByIdNoExisteOYaEliminado() {
        // Arrange
        Usuario guardado = insertarEnBD("Ana", "ana@correo.com", "clave1234");
        when(dao.deleteById(anyInt())).thenAnswer(eliminarPorIdEnBD());

        // Act
        boolean primerBorrado = dao.deleteById(guardado.getId());
        boolean segundoBorrado = dao.deleteById(guardado.getId());
        boolean inexistente = dao.deleteById(999);

        // Assert
        assertTrue(primerBorrado);
        assertFalse(segundoBorrado, "Un segundo delete del mismo id debe retornar false");
        assertFalse(inexistente, "Un id inexistente debe retornar false");
        verify(dao, times(3)).deleteById(anyInt());
    }
}
