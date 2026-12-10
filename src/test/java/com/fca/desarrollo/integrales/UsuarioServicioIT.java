package com.fca.desarrollo.integrales;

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


    public void testDeleteUserCaminoFeliz() throws Exception {
        boolean eliminado = usuarioServicio.deleteUser(2);

        assertTrue(eliminado);

        verificarTablaBD("usuario_expected_delete.xml", false);
    }

    // =========================================================
    // 4. VARIACIONES Y VALIDACIONES DE updateUser
    // =========================================================

    public void testUpdateUserSoloPassword() throws Exception {
        Usuario cambios = new Usuario(null, "ana@correo.com", "claveNueva16");
        cambios.setId(1);

        Usuario actualizado = usuarioServicio.updateUser(cambios);

        assertNotNull(actualizado);
        assertEquals("Ana Lopez", actualizado.getNombre());
        assertEquals("claveNueva16", actualizado.getPassword());

        verificarTablaBD("usuario_expected_update_solo_password.xml", false);
    }

}
