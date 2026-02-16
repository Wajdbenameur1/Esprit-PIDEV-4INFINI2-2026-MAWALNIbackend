package tn.esprit.backendmawalni.service;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import tn.esprit.backendmawalni.repository.UserRepository;
import tn.esprit.backendmawalni.dto.UserRequestDTO;
import tn.esprit.backendmawalni.dto.UserResponseDTO;
import tn.esprit.backendmawalni.entities.User;

import java.util.List;
import java.util.stream.Collectors;
@RequiredArgsConstructor
@Service
public class UserService {

    final private UserRepository userRepository;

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
    //               MAPPINGS
    // ────────────────────────────────────────────────

    protected User mapRequestToEntity(UserRequestDTO dto) {
        User user = new User();
        user.setName(dto.getName());
        user.setEmail(dto.getEmail());
        user.setPassword(dto.getPassword());        // → À hasher ici ou via listener
        user.setAddress(dto.getAddress());
        user.setNumTelephone(dto.getNumTelephone());
        user.setPhotoUrl(dto.getPhotoUrl());
        user.setRole(dto.getRole());
        user.setSalary(dto.getSalary());
        return user;
    }

    protected void updateEntityFromRequest(User user, UserRequestDTO dto) {
        if (dto.getName() != null)        user.setName(dto.getName());
        if (dto.getEmail() != null)       user.setEmail(dto.getEmail());
        if (dto.getPassword() != null && !dto.getPassword().isBlank()) {
            user.setPassword(dto.getPassword());    // → À hasher
        }
        if (dto.getAddress() != null)     user.setAddress(dto.getAddress());
        if (dto.getNumTelephone() != null) user.setNumTelephone(dto.getNumTelephone());
        if (dto.getPhotoUrl() != null)    user.setPhotoUrl(dto.getPhotoUrl());
        if (dto.getRole() != null)        user.setRole(dto.getRole());
        if (dto.getSalary() != null)      user.setSalary(dto.getSalary());
    }

    protected UserResponseDTO mapToResponseDto(User user) {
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
                .build();
    }
}