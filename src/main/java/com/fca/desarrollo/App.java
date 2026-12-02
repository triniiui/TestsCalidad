package com.fca.desarrollo;

import com.fca.desarrollo.unitarias.unitcrud.dao.DAOUsuarioMySQL;
import com.fca.desarrollo.unitarias.unitcrud.dao.IDAOUsuario;
import com.fca.desarrollo.unitarias.unitcrud.dao.modelo.Usuario;
import com.fca.desarrollo.unitarias.unitcrud.servicio.UsuarioServicio;

public class App {
    public static void main(String[] args) {
        IDAOUsuario dao = new DAOUsuarioMySQL();
        UsuarioServicio usuarioServicio = new UsuarioServicio(dao);

        Usuario usuario = usuarioServicio.createUser(
                "Trini Zaldivar",
                "trini@correo.com",
                "secreto123");

        if (usuario != null) {
            System.out.println("Usuario guardado/encontrado en BD con id: " + usuario.getId()
                    + " | nombre: " + usuario.getNombre()
                    + " | email: " + usuario.getEmail());
        } else {
            System.out.println("No se pudo crear el usuario: datos inválidos.");
        }
    }
}
