package tn.esprit.backendmawalni.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import tn.esprit.backendmawalni.dto.PartnerEntrepriseDTO;
import tn.esprit.backendmawalni.dto.ServiceDTO;
import tn.esprit.backendmawalni.entities.PartnerEntreprise;
import tn.esprit.backendmawalni.entities.User;
import tn.esprit.backendmawalni.repository.*;
import tn.esprit.backendmawalni.service.IPartenerEntrepriseService;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class PartenerEntrepriseServiceImpl implements IPartenerEntrepriseService {

    private final PartnerEntrepriseRepository partnerEntrepriseRepository;
    private final ServiceRepository           serviceRepository;
    private final CommandRepository           commandRepository;
    private final LineOrderRepository         lineOrderRepository;
    private final PaymentRepository           paymentRepository;
    private final UserRepository              userRepository;

    // ─── Mapping Entity → DTO ────────────────────────────────────────────────
    private PartnerEntrepriseDTO toDTO(PartnerEntreprise p) {
        return PartnerEntrepriseDTO.builder()
                .partnerEntrepriseId(p.getPartnerEntrepriseId())
                .adresse(p.getAdresse())
                .identification(p.getIdentification())
                .companyName(p.getCompanyName())
                .patentePhoto(p.getPatentePhoto())
                .rnePhoto(p.getRnePhoto())
                .sector(p.getSector())
                .rib(p.getRib())
                .userId(p.getUser() != null ? p.getUser().getUserId() : null)
                .userName(p.getUser() != null ? p.getUser().getName() : null)
                .services(p.getServices() != null
                        ? p.getServices().stream().map(s -> ServiceDTO.builder()
                        .serviceId(s.getServiceId())
                        .nameService(s.getNameService())
                        .description(s.getDescription())
                        .price(s.getPrice())
                        .createdAt(s.getCreatedAt())
                        .partnerEntrepriseId(p.getPartnerEntrepriseId())
                        .build()).collect(Collectors.toList())
                        : null)
                .build();
    }

    // ─── Mapping DTO → Entity ────────────────────────────────────────────────
    private PartnerEntreprise toEntity(PartnerEntrepriseDTO dto) {
        return PartnerEntreprise.builder()
                .adresse(dto.getAdresse())
                .identification(dto.getIdentification())
                .companyName(dto.getCompanyName())
                .patentePhoto(dto.getPatentePhoto())
                .rnePhoto(dto.getRnePhoto())
                .sector(dto.getSector())
                .rib(dto.getRib())
                .build();
    }

    @Override
    public PartnerEntrepriseDTO createPartnerEntreprise(PartnerEntrepriseDTO dto, String userEmail) {
        log.info("Création d'un partenaire entreprise pour : {}", userEmail);
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new RuntimeException("Utilisateur non trouvé : " + userEmail));

        PartnerEntreprise entity = toEntity(dto);
        entity.setUser(user);

        PartnerEntreprise saved = partnerEntrepriseRepository.save(entity);
        log.info("Partenaire créé, ID: {}", saved.getPartnerEntrepriseId());
        return toDTO(saved);
    }

    @Override
    public List<PartnerEntrepriseDTO> getMyPartnerEntreprises(String userEmail) {
        log.info("Récupération des partenaires pour : {}", userEmail);
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new RuntimeException("Utilisateur non trouvé : " + userEmail));
        return partnerEntrepriseRepository.findByUserId(user.getUserId())
                .stream().map(this::toDTO).collect(Collectors.toList());
    }

    @Override
    public PartnerEntrepriseDTO getPartnerEntrepriseById(Long id) {
        return toDTO(partnerEntrepriseRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("PartnerEntreprise not found: " + id)));
    }

    @Override
    public List<PartnerEntrepriseDTO> getAllPartnerEntreprises() {
        return partnerEntrepriseRepository.findAll()
                .stream().map(this::toDTO).collect(Collectors.toList());
    }

    @Override
    public List<PartnerEntrepriseDTO> getPartnerEntreprisesByUserId(Long userId) {
        return partnerEntrepriseRepository.findByUserId(userId)
                .stream().map(this::toDTO).collect(Collectors.toList());
    }

    @Override
    public List<PartnerEntrepriseDTO> getPartnerEntreprisesBySector(String sector) {
        return partnerEntrepriseRepository.findBySector(sector)
                .stream().map(this::toDTO).collect(Collectors.toList());
    }

    @Override
    public PartnerEntrepriseDTO updatePartnerEntreprise(Long id, PartnerEntrepriseDTO dto) {
        PartnerEntreprise existing = partnerEntrepriseRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("PartnerEntreprise not found: " + id));

        if (dto.getAdresse()        != null) existing.setAdresse(dto.getAdresse());
        if (dto.getIdentification() != null) existing.setIdentification(dto.getIdentification());
        if (dto.getCompanyName()    != null) existing.setCompanyName(dto.getCompanyName());
        if (dto.getPatentePhoto()   != null) existing.setPatentePhoto(dto.getPatentePhoto());
        if (dto.getRnePhoto()       != null) existing.setRnePhoto(dto.getRnePhoto());
        if (dto.getSector()         != null) existing.setSector(dto.getSector());
        if (dto.getRib()            != null) existing.setRib(dto.getRib());

        return toDTO(partnerEntrepriseRepository.save(existing));
    }

    @Override
    public void deletePartnerEntreprise(Long id) {
        PartnerEntreprise partner = partnerEntrepriseRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("PartnerEntreprise not found: " + id));

        serviceRepository.findByPartnerEntrepriseId(id).forEach(service -> {
            Long serviceId = service.getServiceId();
            lineOrderRepository.findByServiceServiceId(serviceId)
                    .forEach(lineOrderRepository::delete);
            commandRepository.findByServiceServiceId(serviceId).forEach(command -> {
                paymentRepository.findByCommandId(command.getCommandId())
                        .ifPresent(paymentRepository::delete);
                commandRepository.delete(command);
            });
            serviceRepository.delete(service);
        });
        partnerEntrepriseRepository.delete(partner);
        log.info("Partenaire supprimé, ID: {}", id);
    }
}