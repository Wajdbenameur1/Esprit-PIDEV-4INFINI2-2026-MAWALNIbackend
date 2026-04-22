// src/main/java/tn/esprit/backendmawalni/service/UserService.java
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

    private final UserRepository  userRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService    emailService;

    public UserResponseDTO createUser(UserRequestDTO dto) {
        String plainPassword = dto.getPassword();
        User user  = mapRequestToEntity(dto);
        User saved = userRepository.save(user);
        emailService.sendWelcomeCredentialsEmail(
                saved.getEmail(), saved.getName(),
                plainPassword,
                saved.getRole() != null ? saved.getRole().name() : "");
        return mapToResponseDto(saved);
    }

    public List<UserResponseDTO> getAllUsers() {
        return userRepository.findAll().stream()
                .map(this::mapToResponseDto).collect(Collectors.toList());
    }

    public UserResponseDTO getUserById(Long id) {
        return userRepository.findById(id).map(this::mapToResponseDto).orElse(null);
    }

    public UserResponseDTO updateUser(Long id, UserRequestDTO dto) {
        return userRepository.findById(id).map(user -> {
            String  userName         = user.getName();
            String  plainNewPassword = dto.getPassword();
            boolean passwordChanged  = plainNewPassword != null && !plainNewPassword.isBlank();
            updateEntityFromRequest(user, dto);
            User saved = userRepository.save(user);
            if (passwordChanged)
                emailService.sendPasswordChangedByAdminEmail(
                        saved.getEmail(),
                        saved.getName() != null ? saved.getName() : userName,
                        plainNewPassword);
            return mapToResponseDto(saved);
        }).orElse(null);
    }

    public boolean deleteUser(Long id) {
        if (!userRepository.existsById(id)) return false;
        userRepository.deleteById(id);
        return true;
    }

    public UserResponseDTO toggleUserStatus(Long id) {
        return userRepository.findById(id).map(user -> {
            user.setStatus(user.getStatus() == UserStatus.ACTIVE
                    ? UserStatus.BLOCKED : UserStatus.ACTIVE);
            return mapToResponseDto(userRepository.save(user));
        }).orElse(null);
    }

    // ── Mappings ──────────────────────────────────────────────────────────────
    public User mapRequestToEntity(UserRequestDTO dto) {
        User user = new User();
        user.setName(dto.getName());
        user.setEmail(dto.getEmail().trim().toLowerCase());
        if (dto.getPassword() != null && !dto.getPassword().isBlank())
            user.setPassword(passwordEncoder.encode(dto.getPassword()));
        user.setAddress(dto.getAddress());
        user.setNumTelephone(dto.getNumTelephone());
        user.setPhotoUrl(dto.getPhotoUrl());
        user.setRole(dto.getRole());
        user.setSalary(dto.getSalary());
        user.setStatus(UserStatus.ACTIVE);
        user.setEmailVerified(true);
        // Situation personnelle
        user.setMaritalStatus(dto.getMaritalStatus());
        user.setNumberOfChildren(dto.getNumberOfChildren() != null ? dto.getNumberOfChildren() : 0);
        user.setHousingStatus(dto.getHousingStatus());
        // New KYC fields
        user.setSignatureUrl(dto.getSignatureUrl());
        user.setIdCardFrontUrl(dto.getIdCardFrontUrl());
        user.setIdCardBackUrl(dto.getIdCardBackUrl());
        user.setBankIdentifier(dto.getBankIdentifier());
        return user;
    }

    public void updateEntityFromRequest(User user, UserRequestDTO dto) {
        if (dto.getName()             != null) user.setName(dto.getName());
        if (dto.getEmail()            != null) user.setEmail(dto.getEmail().trim().toLowerCase());
        if (dto.getPassword()         != null && !dto.getPassword().isBlank())
            user.setPassword(passwordEncoder.encode(dto.getPassword()));
        if (dto.getAddress()          != null) user.setAddress(dto.getAddress());
        if (dto.getNumTelephone()     != null) user.setNumTelephone(dto.getNumTelephone());
        if (dto.getPhotoUrl()         != null) user.setPhotoUrl(dto.getPhotoUrl());
        if (dto.getRole()             != null) user.setRole(dto.getRole());
        if (dto.getSalary()           != null) user.setSalary(dto.getSalary());
        if (dto.getStatus()           != null) user.setStatus(dto.getStatus());
        // Situation personnelle
        if (dto.getMaritalStatus()    != null) user.setMaritalStatus(dto.getMaritalStatus());
        if (dto.getNumberOfChildren() != null) user.setNumberOfChildren(dto.getNumberOfChildren());
        if (dto.getHousingStatus()    != null) user.setHousingStatus(dto.getHousingStatus());
        // New KYC fields
        if (dto.getSignatureUrl()     != null) user.setSignatureUrl(dto.getSignatureUrl());
        if (dto.getIdCardFrontUrl()   != null) user.setIdCardFrontUrl(dto.getIdCardFrontUrl());
        if (dto.getIdCardBackUrl()    != null) user.setIdCardBackUrl(dto.getIdCardBackUrl());
        if (dto.getBankIdentifier()   != null) user.setBankIdentifier(dto.getBankIdentifier());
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
                .idCardPhotoUrl(user.getIdCardPhotoUrl())
                .payslipPhotoUrl(user.getPayslipPhotoUrl())
                .role(user.getRole())
                .salary(user.getSalary())
                .status(user.getStatus())
                .maritalStatus(user.getMaritalStatus())
                .numberOfChildren(user.getNumberOfChildren())
                .housingStatus(user.getHousingStatus())
                // New KYC fields
                .signatureUrl(user.getSignatureUrl())
                .idCardFrontUrl(user.getIdCardFrontUrl())
                .idCardBackUrl(user.getIdCardBackUrl())
                .bankIdentifier(user.getBankIdentifier())
                .idVerificationStatus(user.getIdVerificationStatus())
                .idVerificationDetails(user.getIdVerificationDetails())
                .bankVerificationStatus(user.getBankVerificationStatus())
                .bankVerificationDetails(user.getBankVerificationDetails())
                .build();
    }
}