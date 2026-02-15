package tn.esprit.backendmawalni.services.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import tn.esprit.backendmawalni.entities.User;
import tn.esprit.backendmawalni.repositories.UserRepository;
import tn.esprit.backendmawalni.services.IUserService;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserServiceImpl implements IUserService {

    private final UserRepository userRepository;

    @Override
    public User createUser(User user) {
        log.info("Création d'un nouveau utilisateur: {}", user.getEmail());

        if (userRepository.existsByEmail(user.getEmail())) {
            log.error("Email déjà utilisé: {}", user.getEmail());
            throw new RuntimeException("Un utilisateur avec cet email existe déjà");
        }

        User savedUser = userRepository.save(user);
        log.info("Utilisateur créé avec succès, ID: {}", savedUser.getUserId());
        return savedUser;
    }

    @Override
    public User getUserById(Long id) {
        log.info("Récupération de l'utilisateur avec ID: {}", id);
        return userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found with id: " + id));
    }

    @Override
    public User getUserByEmail(String email) {
        log.info("Récupération de l'utilisateur avec email: {}", email);
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found with email: " + email));
    }

    @Override
    public List<User> getAllUsers() {
        log.info("Récupération de tous les utilisateurs");
        return userRepository.findAll();
    }

    @Override
    public User updateUser(Long id, User user) {
        log.info("Mise à jour de l'utilisateur avec ID: {}", id);
        User existingUser = getUserById(id);

        if (user.getName() != null) {
            existingUser.setName(user.getName());
        }
        if (user.getEmail() != null) {
            if (!existingUser.getEmail().equals(user.getEmail()) &&
                    userRepository.existsByEmail(user.getEmail())) {
                throw new RuntimeException("Cet email est déjà utilisé");
            }
            existingUser.setEmail(user.getEmail());
        }
        if (user.getAddress() != null) {
            existingUser.setAddress(user.getAddress());
        }
        if (user.getNumTelephone() != null) {
            existingUser.setNumTelephone(user.getNumTelephone());
        }
        if (user.getRole() != null) {
            existingUser.setRole(user.getRole());
        }
        if (user.getPhotoUrl() != null) {
            existingUser.setPhotoUrl(user.getPhotoUrl());
        }
        if (user.getSalary() != null) {
            existingUser.setSalary(user.getSalary());
        }

        return userRepository.save(existingUser);
    }

    @Override
    public void deleteUser(Long id) {
        log.info("Suppression de l'utilisateur avec ID: {}", id);
        User user = getUserById(id);
        userRepository.delete(user);
    }
}