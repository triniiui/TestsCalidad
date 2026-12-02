package com.fca.desarrollo.unitarias.unitcrud.dao;

import java.util.List;
import com.fca.desarrollo.unitarias.unitcrud.dao.modelo.Usuario;

public interface IDAOUsuario {

    Usuario findUserEmail(String email);

    Usuario findUserByEmail(String email);

    Usuario findByUserName(String name);

    int save(Usuario u);

    List<Usuario> findAll();

    Usuario findById(int id);

    Usuario update(Usuario u);

    boolean delateById(int id);

    boolean deleteById(int id);

}

