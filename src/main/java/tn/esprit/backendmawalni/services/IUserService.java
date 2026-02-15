package tn.esprit.backendmawalni.services;

import tn.esprit.backendmawalni.entities.User;
import java.util.List;

public interface IUserService {

    // CREATE
    User createUser(User user);

    // READ
    User getUserById(Long id);
    User getUserByEmail(String email);
    List<User> getAllUsers();

    // UPDATE
    User updateUser(Long id, User user);

    // DELETE
    void deleteUser(Long id);
}