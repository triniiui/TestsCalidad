package com.fca.desarrollo.unitarias;

import java.io.InputStream;
import java.util.List;

import org.dbunit.Assertion;
import org.dbunit.DBTestCase;
import org.dbunit.PropertiesBasedJdbcDatabaseTester;
import org.dbunit.database.DatabaseConfig;
import org.dbunit.database.IDatabaseConnection;
import org.dbunit.dataset.IDataSet;
import org.dbunit.dataset.ITable;
import org.dbunit.dataset.xml.FlatXmlDataSetBuilder;
import org.dbunit.ext.mysql.MySqlDataTypeFactory;
import org.dbunit.ext.mysql.MySqlMetadataHandler;
import org.dbunit.operation.DatabaseOperation;

import com.fca.desarrollo.unitarias.unitcrud.dao.DAOUsuarioMySQL;
import com.fca.desarrollo.unitarias.unitcrud.dao.IDAOUsuario;
import com.fca.desarrollo.unitarias.unitcrud.dao.modelo.Usuario;
import com.fca.desarrollo.unitarias.unitcrud.servicio.UsuarioServicio;

public class UsuarioServicioIT extends DBTestCase {

    private static final String DATASET_INICIAL = "usuario_dataset.xml";

    private UsuarioServicio usuarioServicio;

    public UsuarioServicioIT(String name) {
        super(name);
        System.setProperty(
                PropertiesBasedJdbcDatabaseTester.DBUNIT_DRIVER_CLASS,
                "com.mysql.cj.jdbc.Driver");
        System.setProperty(
                PropertiesBasedJdbcDatabaseTester.DBUNIT_CONNECTION_URL,
                "jdbc:mysql://localhost:3307/calidad2026");
        System.setProperty(
                PropertiesBasedJdbcDatabaseTester.DBUNIT_USERNAME,
                "root");
        System.setProperty(
                PropertiesBasedJdbcDatabaseTester.DBUNIT_PASSWORD,
                "123456");
        System.setProperty(
                PropertiesBasedJdbcDatabaseTester.DBUNIT_SCHEMA,
                "calidad2026");
    }

    @Override
    protected void setUpDatabaseConfig(DatabaseConfig config) {
        config.setProperty(DatabaseConfig.PROPERTY_DATATYPE_FACTORY, new MySqlDataTypeFactory());
        config.setProperty(DatabaseConfig.PROPERTY_METADATA_HANDLER, new MySqlMetadataHandler());
    }

    @Override
    protected IDataSet getDataSet() throws Exception {
        return cargarDataSet(DATASET_INICIAL);
    }

    @Override
    protected DatabaseOperation getSetUpOperation() throws Exception {
        return DatabaseOperation.CLEAN_INSERT;
    }

    @Override
    protected DatabaseOperation getTearDownOperation() throws Exception {
        return DatabaseOperation.DELETE_ALL;
    }

    @Override
    protected void setUp() throws Exception {
        super.setUp();
        IDAOUsuario dao = new DAOUsuarioMySQL();
        usuarioServicio = new UsuarioServicio(dao);
    }

    private IDataSet cargarDataSet(String xmlResource) throws Exception {
        InputStream stream = getClass().getClassLoader().getResourceAsStream(xmlResource);
        if (stream == null) {
            throw new IllegalStateException("No se encontró el archivo XML: " + xmlResource);
        }
        return new FlatXmlDataSetBuilder().build(stream);
    }

    private ITable obtenerTablaRealUsuario() throws Exception {
        IDatabaseConnection conn = getConnection();
        try {
            return conn.createQueryTable(
                    "Usuario",
                    "SELECT id, nombre, email, password FROM Usuario ORDER BY id ASC");
        } finally {
            closeConnection(conn);
        }
    }

    private void verificarTablaBD(String xmlEsperado, boolean ignorarId) throws Exception {
        ITable tablaEsperada = cargarDataSet(xmlEsperado).getTable("Usuario");
        ITable tablaActual = obtenerTablaRealUsuario();
        if (ignorarId) {
            Assertion.assertEqualsIgnoreCols(tablaEsperada, tablaActual, new String[] { "id" });
        } else {
            Assertion.assertEquals(tablaEsperada, tablaActual);
        }
    }

    // =========================================================
    // 1. TODOS LOS CAMINOS FELICES (create, find, update, delete)
    // =========================================================

    public void testCreateUserCaminoFeliz() throws Exception {
        Usuario creado = usuarioServicio.createUser("Carlos Ruiz", "carlos@correo.com", "claveNueva1");

        assertNotNull("El usuario creado no debe ser null", creado);
        assertTrue("El id asignado por MySQL debe ser mayor a 0", creado.getId() > 0);
        assertEquals("Carlos Ruiz", creado.getNombre());
        assertEquals("carlos@correo.com", creado.getEmail());
        assertEquals("claveNueva1", creado.getPassword());

        verificarTablaBD("usuario_expected_create.xml", true);
    }

    public void testFindAllUsersCaminoFeliz() throws Exception {
        List<Usuario> usuarios = usuarioServicio.findAllUsers();

        assertNotNull(usuarios);
        assertEquals(2, usuarios.size());

        verificarTablaBD(DATASET_INICIAL, false);
    }

    public void testFindUserByEmailCaminoFeliz() throws Exception {
        Usuario encontrado = usuarioServicio.findUserByEmail("luis@correo.com");

        assertNotNull(encontrado);
        assertEquals(2, encontrado.getId());
        assertEquals("Luis Perez", encontrado.getNombre());
        assertEquals("luis@correo.com", encontrado.getEmail());

        verificarTablaBD(DATASET_INICIAL, false);
    }

    public void testFindUserByIdCaminoFeliz() throws Exception {
        Usuario encontrado = usuarioServicio.findUserById(1);

        assertNotNull(encontrado);
        assertEquals(1, encontrado.getId());
        assertEquals("Ana Lopez", encontrado.getNombre());
        assertEquals("ana@correo.com", encontrado.getEmail());

        verificarTablaBD(DATASET_INICIAL, false);
    }

    public void testUpdateUserCaminoFeliz() throws Exception {
        Usuario cambios = new Usuario("Ana Actualizada", "otro@correo.com", "nuevaClave8");
        cambios.setId(1);

        Usuario actualizado = usuarioServicio.updateUser(cambios);

        assertNotNull(actualizado);
        assertEquals("Ana Actualizada", actualizado.getNombre());
        assertEquals("nuevaClave8", actualizado.getPassword());
        assertEquals("ana@correo.com", actualizado.getEmail());

        verificarTablaBD("usuario_expected_update.xml", false);
    }

    public void testDeleteUserCaminoFeliz() throws Exception {
        boolean eliminado = usuarioServicio.deleteUser(2);

        assertTrue(eliminado);

        verificarTablaBD("usuario_expected_delete.xml", false);
    }

    // =========================================================
    // 2. VARIACIONES Y VALIDACIONES DE createUser
    // =========================================================

    public void testCreateUserEmailDuplicadoNoDuplica() throws Exception {
        Usuario resultado = usuarioServicio.createUser("Otro Nombre", "ana@correo.com", "otraClave1");

        assertNotNull(resultado);
        assertEquals(1, resultado.getId());
        assertEquals("Ana Lopez", resultado.getNombre());
        assertEquals("ana@correo.com", resultado.getEmail());

        verificarTablaBD(DATASET_INICIAL, false);
    }

    public void testCreateUserNombreNulo() throws Exception {
        Usuario resultado = usuarioServicio.createUser(null, "nuevo@correo.com", "clave1234");

        assertNull(resultado);
        verificarTablaBD(DATASET_INICIAL, false);
    }

    public void testCreateUserNombreVacio() throws Exception {
        Usuario resultado = usuarioServicio.createUser("", "nuevo@correo.com", "clave1234");

        assertNull(resultado);
        verificarTablaBD(DATASET_INICIAL, false);
    }

    public void testCreateUserNombreSoloEspacios() throws Exception {
        Usuario resultado = usuarioServicio.createUser("   ", "nuevo@correo.com", "clave1234");

        assertNull(resultado);
        verificarTablaBD(DATASET_INICIAL, false);
    }

    public void testCreateUserEmailNulo() throws Exception {
        Usuario resultado = usuarioServicio.createUser("Nuevo", null, "clave1234");

        assertNull(resultado);
        verificarTablaBD(DATASET_INICIAL, false);
    }

    public void testCreateUserEmailSinArroba() throws Exception {
        Usuario resultado = usuarioServicio.createUser("Nuevo", "sin_arroba.com", "clave1234");

        assertNull(resultado);
        verificarTablaBD(DATASET_INICIAL, false);
    }

    public void testCreateUserPasswordNula() throws Exception {
        Usuario resultado = usuarioServicio.createUser("Nuevo", "nuevo@correo.com", null);

        assertNull(resultado);
        verificarTablaBD(DATASET_INICIAL, false);
    }

    public void testCreateUserPasswordMenorA8() throws Exception {
        Usuario resultado = usuarioServicio.createUser("Nuevo", "nuevo@correo.com", "1234567");

        assertNull(resultado);
        verificarTablaBD(DATASET_INICIAL, false);
    }

    public void testCreateUserPasswordMayorA16() throws Exception {
        Usuario resultado = usuarioServicio.createUser("Nuevo", "nuevo@correo.com", "12345678901234567");

        assertNull(resultado);
        verificarTablaBD(DATASET_INICIAL, false);
    }

    public void testCreateUserPasswordLimiteMinimo8() throws Exception {
        Usuario creado = usuarioServicio.createUser("User Min", "min@correo.com", "12345678");

        assertNotNull(creado);
        assertTrue(creado.getId() > 0);
        verificarTablaBD("usuario_expected_create_min.xml", true);
    }

    public void testCreateUserPasswordLimiteMaximo16() throws Exception {
        Usuario creado = usuarioServicio.createUser("User Max", "max@correo.com", "1234567890123456");

        assertNotNull(creado);
        assertTrue(creado.getId() > 0);
        verificarTablaBD("usuario_expected_create_max.xml", true);
    }

    // =========================================================
    // 3. VARIACIONES DE findAllUsers, findUserByEmail y findUserById
    // =========================================================

    public void testFindAllUsersTablaVacia() throws Exception {
        IDatabaseConnection conn = getConnection();
        try {
            DatabaseOperation.DELETE_ALL.execute(conn, getDataSet());
        } finally {
            closeConnection(conn);
        }

        List<Usuario> usuarios = usuarioServicio.findAllUsers();

        assertNotNull(usuarios);
        assertTrue(usuarios.isEmpty());

        ITable tablaActual = obtenerTablaRealUsuario();
        assertEquals(0, tablaActual.getRowCount());
    }

    public void testFindUserByEmailInexistente() throws Exception {
        Usuario resultado = usuarioServicio.findUserByEmail("noexiste@correo.com");

        assertNull(resultado);
        verificarTablaBD(DATASET_INICIAL, false);
    }

    public void testFindUserByEmailNulo() throws Exception {
        Usuario resultado = usuarioServicio.findUserByEmail(null);

        assertNull(resultado);
        verificarTablaBD(DATASET_INICIAL, false);
    }

    public void testFindUserByEmailVacio() throws Exception {
        Usuario resultado = usuarioServicio.findUserByEmail("");

        assertNull(resultado);
        verificarTablaBD(DATASET_INICIAL, false);
    }

    public void testFindUserByIdInexistente() throws Exception {
        Usuario resultado = usuarioServicio.findUserById(999);

        assertNull(resultado);
        verificarTablaBD(DATASET_INICIAL, false);
    }

    public void testFindUserByIdCero() throws Exception {
        Usuario resultado = usuarioServicio.findUserById(0);

        assertNull(resultado);
        verificarTablaBD(DATASET_INICIAL, false);
    }

    public void testFindUserByIdNegativo() throws Exception {
        Usuario resultado = usuarioServicio.findUserById(-1);

        assertNull(resultado);
        verificarTablaBD(DATASET_INICIAL, false);
    }

    // =========================================================
    // 4. VARIACIONES Y VALIDACIONES DE updateUser
    // =========================================================

    public void testUpdateUserSoloNombre() throws Exception {
        Usuario cambios = new Usuario("Ana Solo Nombre", "ana@correo.com", null);
        cambios.setId(1);

        Usuario actualizado = usuarioServicio.updateUser(cambios);

        assertNotNull(actualizado);
        assertEquals("Ana Solo Nombre", actualizado.getNombre());
        assertEquals("clave1234", actualizado.getPassword());

        verificarTablaBD("usuario_expected_update_solo_nombre.xml", false);
    }

    public void testUpdateUserSoloPassword() throws Exception {
        Usuario cambios = new Usuario(null, "ana@correo.com", "claveNueva16");
        cambios.setId(1);

        Usuario actualizado = usuarioServicio.updateUser(cambios);

        assertNotNull(actualizado);
        assertEquals("Ana Lopez", actualizado.getNombre());
        assertEquals("claveNueva16", actualizado.getPassword());

        verificarTablaBD("usuario_expected_update_solo_password.xml", false);
    }

    public void testUpdateUserNombreVacioYPasswordCorta() throws Exception {
        Usuario cambios = new Usuario("", "ana@correo.com", "1234567");
        cambios.setId(1);

        Usuario actualizado = usuarioServicio.updateUser(cambios);

        assertNotNull(actualizado);
        assertEquals("Ana Lopez", actualizado.getNombre());
        assertEquals("clave1234", actualizado.getPassword());

        verificarTablaBD(DATASET_INICIAL, false);
    }

    public void testUpdateUserNombreEspaciosYPasswordLarga() throws Exception {
        Usuario cambios = new Usuario("   ", "ana@correo.com", "12345678901234567");
        cambios.setId(1);

        Usuario actualizado = usuarioServicio.updateUser(cambios);

        assertNotNull(actualizado);
        assertEquals("Ana Lopez", actualizado.getNombre());
        assertEquals("clave1234", actualizado.getPassword());

        verificarTablaBD(DATASET_INICIAL, false);
    }

    public void testUpdateUserSinModificarDatos() throws Exception {
        Usuario sinCambios = new Usuario("Ana Lopez", "ana@correo.com", "clave1234");
        sinCambios.setId(1);

        Usuario actualizado = usuarioServicio.updateUser(sinCambios);

        assertNotNull(actualizado);
        assertEquals("Ana Lopez", actualizado.getNombre());
        assertEquals("clave1234", actualizado.getPassword());

        verificarTablaBD(DATASET_INICIAL, false);
    }

    public void testUpdateUserNoExisteLanzaExcepcion() throws Exception {
        Usuario inexistente = new Usuario("Fantasma", "x@correo.com", "clave1234");
        inexistente.setId(999);

        try {
            usuarioServicio.updateUser(inexistente);
            fail("Debió lanzar IllegalArgumentException cuando el id no existe");
        } catch (IllegalArgumentException e) {
            assertTrue(e.getMessage().contains("999"));
        }

        verificarTablaBD(DATASET_INICIAL, false);
    }

    public void testUpdateUserObjetoNuloLanzaNullPointerException() throws Exception {
        try {
            usuarioServicio.updateUser(null);
            fail("Debió lanzar NullPointerException cuando el objeto Usuario es null");
        } catch (NullPointerException e) {
            assertNotNull(e);
        }

        verificarTablaBD(DATASET_INICIAL, false);
    }

    // =========================================================
    // 5. VARIACIONES Y VALIDACIONES DE deleteUser
    // =========================================================

    public void testDeleteUserIdInexistente() throws Exception {
        boolean eliminado = usuarioServicio.deleteUser(999);

        assertFalse(eliminado);
        verificarTablaBD(DATASET_INICIAL, false);
    }

    public void testDeleteUserIdCero() throws Exception {
        boolean eliminado = usuarioServicio.deleteUser(0);

        assertFalse(eliminado);
        verificarTablaBD(DATASET_INICIAL, false);
    }

    public void testDeleteUserIdNegativo() throws Exception {
        boolean eliminado = usuarioServicio.deleteUser(-5);

        assertFalse(eliminado);
        verificarTablaBD(DATASET_INICIAL, false);
    }
}
