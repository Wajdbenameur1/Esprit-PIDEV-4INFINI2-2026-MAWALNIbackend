package tn.esprit.backendmawalni.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import tn.esprit.backendmawalni.dto.UserRequestDTO;
import tn.esprit.backendmawalni.dto.UserResponseDTO;
import tn.esprit.backendmawalni.entities.User;
import tn.esprit.backendmawalni.entities.enums.UserStatus;
import tn.esprit.backendmawalni.repository.UserRepository;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;   // ← INJECTION OBLIGATOIRE

    // ────────────────────────────────────────────────
    //               CRUD OPERATIONS
    // ────────────────────────────────────────────────

    public UserResponseDTO createUser(UserRequestDTO dto) {
        User user = mapRequestToEntity(dto);
        User saved = userRepository.save(user);
        return mapToResponseDto(saved);
    }

    public List<UserResponseDTO> getAllUsers() {
        return userRepository.findAll()
                .stream()
                .map(this::mapToResponseDto)
                .collect(Collectors.toList());
    }

    public UserResponseDTO getUserById(Long id) {
        return userRepository.findById(id)
                .map(this::mapToResponseDto)
                .orElse(null);
    }

    public UserResponseDTO updateUser(Long id, UserRequestDTO dto) {
        return userRepository.findById(id)
                .map(user -> {
                    updateEntityFromRequest(user, dto);
                    User saved = userRepository.save(user);
                    return mapToResponseDto(saved);
                })
                .orElse(null);
    }

    public boolean deleteUser(Long id) {
        if (!userRepository.existsById(id)) {
            return false;
        }
        userRepository.deleteById(id);
        return true;
    }

    // ────────────────────────────────────────────────
    //               MAPPINGS + HASHAGE PASSWORD
    // ────────────────────────────────────────────────

    public User mapRequestToEntity(UserRequestDTO dto) {
        User user = new User();
        user.setName(dto.getName());
        user.setEmail(dto.getEmail().trim().toLowerCase());

        // ─── HASHAGE DU MOT DE PASSE ───
        if (dto.getPassword() != null && !dto.getPassword().isBlank()) {
            user.setPassword(passwordEncoder.encode(dto.getPassword()));
        } else {
            // Option : tu peux throw une exception si tu veux forcer le mot de passe
            // throw new IllegalArgumentException("Le mot de passe est obligatoire pour la création");
        }

        user.setAddress(dto.getAddress());
        user.setNumTelephone(dto.getNumTelephone());
        user.setPhotoUrl(dto.getPhotoUrl());
        user.setRole(dto.getRole());
        user.setSalary(dto.getSalary());
        user.setStatus(UserStatus.ACTIVE);
        return user;
    }

    public void updateEntityFromRequest(User user, UserRequestDTO dto) {
        if (dto.getName() != null) {
            user.setName(dto.getName());
        }
        if (dto.getEmail() != null) {
            user.setEmail(dto.getEmail().trim().toLowerCase());
        }

        // ─── HASHAGE SEULEMENT SI NOUVEAU MOT DE PASSE FOURNI ───
        if (dto.getPassword() != null && !dto.getPassword().isBlank()) {
            user.setPassword(passwordEncoder.encode(dto.getPassword()));
        }

        if (dto.getAddress() != null) {
            user.setAddress(dto.getAddress());
        }
        if (dto.getNumTelephone() != null) {
            user.setNumTelephone(dto.getNumTelephone());
        }
        if (dto.getPhotoUrl() != null) {
            user.setPhotoUrl(dto.getPhotoUrl());
        }
        if (dto.getRole() != null) {
            user.setRole(dto.getRole());
        }
        if (dto.getSalary() != null) {
            user.setSalary(dto.getSalary());
        }
        if(dto.getStatus() != null) {
            user.setStatus(dto.getStatus());
        }

    }

    public UserResponseDTO mapToResponseDto(User user) {
        if (user == null) return null;
        return UserResponseDTO.builder()
                .userId(user.getUserId())
                .name(user.getName())
                .email(user.getEmail())
                .address(user.getAddress())
                .numTelephone(user.getNumTelephone())
                .photoUrl(user.getPhotoUrl())
                .role(user.getRole())
                .salary(user.getSalary())
                .status(user.getStatus())
                .build();
    }
    public UserResponseDTO toggleUserStatus(Long id) {
        return userRepository.findById(id)
                .map(user -> {
                    // Toggle entre ACTIVE et BLOCKED (adapte si tu as plus de statuts)
                    if (user.getStatus() == UserStatus.ACTIVE) {
                        user.setStatus(UserStatus.BLOCKED);
                    } else if (user.getStatus() == UserStatus.BLOCKED) {
                        user.setStatus(UserStatus.ACTIVE);
                    } else {
                        // Option : reset à ACTIVE si autre statut
                        user.setStatus(UserStatus.ACTIVE);
                    }
                    User saved = userRepository.save(user);
                    return mapToResponseDto(saved);
                })
                .orElse(null);
    }
}