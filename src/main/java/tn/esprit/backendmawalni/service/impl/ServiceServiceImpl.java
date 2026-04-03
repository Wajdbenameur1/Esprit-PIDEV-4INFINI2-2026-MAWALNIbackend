package tn.esprit.backendmawalni.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.multipart.MultipartFile;
import tn.esprit.backendmawalni.dto.ServiceDTO;
import tn.esprit.backendmawalni.entities.PartnerEntreprise;
import tn.esprit.backendmawalni.entities.Service;
import tn.esprit.backendmawalni.repository.*;
import tn.esprit.backendmawalni.service.IServiceService;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@org.springframework.stereotype.Service
@RequiredArgsConstructor
@Slf4j
public class ServiceServiceImpl implements IServiceService {

    private final ServiceRepository           serviceRepository;
    private final PartnerEntrepriseRepository partnerEntrepriseRepository;
    private final CommandRepository           commandRepository;
    private final LineOrderRepository         lineOrderRepository;
    private final PaymentRepository           paymentRepository;

    // ─── Mapping Entity → DTO ────────────────────────────────────────────────
    private ServiceDTO toDTO(Service s) {
        return ServiceDTO.builder()
                .serviceId(s.getServiceId())
                .nameService(s.getNameService())
                .description(s.getDescription())
                .price(s.getPrice())
                .createdAt(s.getCreatedAt())
                .partnerEntrepriseId(s.getPartnerEntreprise() != null
                        ? s.getPartnerEntreprise().getPartnerEntrepriseId() : null)
                .partnerName(s.getPartnerEntreprise() != null
                        ? s.getPartnerEntreprise().getIdentification() : null)
                .partnerSector(s.getPartnerEntreprise() != null
                        ? s.getPartnerEntreprise().getSector() : null)
                .hasImage(s.getImageData() != null && s.getImageData().length > 0)
                .build();
    }

    private Service toEntity(ServiceDTO dto) {
        Service s = new Service();
        s.setNameService(dto.getNameService());
        s.setDescription(dto.getDescription());
        s.setPrice(dto.getPrice());
        return s;
    }

    @Override
    public ServiceDTO createService(ServiceDTO dto, Long partnerEntrepriseId) {
        log.info("Création service '{}' pour partenaire ID={}", dto.getNameService(), partnerEntrepriseId);
        PartnerEntreprise partner = partnerEntrepriseRepository.findById(partnerEntrepriseId)
                .orElseThrow(() -> new RuntimeException("PartnerEntreprise not found: " + partnerEntrepriseId));
        Service entity = toEntity(dto);
        entity.setPartnerEntreprise(partner);
        entity.setCreatedAt(LocalDateTime.now());
        Service saved = serviceRepository.save(entity);
        log.info("Service créé ID={}", saved.getServiceId());
        return toDTO(saved);
    }

    @Override
    public ServiceDTO getServiceById(Long id) {
        return toDTO(serviceRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Service not found: " + id)));
    }

    @Override
    public List<ServiceDTO> getAllServices() {
        // findAllWithPartner — une seule requête SQL au lieu de N+1
        return serviceRepository.findAllWithPartner()
                .stream().map(this::toDTO).collect(Collectors.toList());
    }

    @Override
    public List<ServiceDTO> getServicesByPartnerEntrepriseId(Long partnerEntrepriseId) {
        return serviceRepository.findByPartnerEntrepriseId(partnerEntrepriseId)
                .stream().map(this::toDTO).collect(Collectors.toList());
    }

    @Override
    public List<ServiceDTO> searchServicesByName(String name) {
        return serviceRepository.findByNameServiceContainingIgnoreCase(name)
                .stream().map(this::toDTO).collect(Collectors.toList());
    }

    @Override
    public ServiceDTO updateService(Long id, ServiceDTO dto) {
        Service existing = serviceRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Service not found: " + id));
        if (dto.getNameService() != null) existing.setNameService(dto.getNameService());
        if (dto.getDescription() != null) existing.setDescription(dto.getDescription());
        if (dto.getPrice()       != null) existing.setPrice(dto.getPrice());
        return toDTO(serviceRepository.save(existing));
    }

    @Override
    public void deleteService(Long id) {
        Service service = serviceRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Service not found: " + id));
        lineOrderRepository.findByServiceServiceId(id).forEach(lineOrderRepository::delete);
        commandRepository.findByServiceServiceId(id).forEach(command -> {
            paymentRepository.findByCommandId(command.getCommandId()).ifPresent(paymentRepository::delete);
            commandRepository.delete(command);
        });
        serviceRepository.delete(service);
        log.info("Service supprimé ID={}", id);
    }

    // ── Image ─────────────────────────────────────────────────────────────────
    @Override
    public ServiceDTO uploadImage(Long id, MultipartFile file) throws IOException {
        Service service = serviceRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Service not found: " + id));
        service.setImageData(file.getBytes());
        service.setImageType(file.getContentType());
        Service saved = serviceRepository.save(service);
        log.info("Image uploadée pour service ID={}, type={}, taille={} bytes",
                id, file.getContentType(), file.getSize());
        return toDTO(saved);
    }

    @Override
    public byte[] getImage(Long id) {
        Service service = serviceRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Service not found: " + id));
        return service.getImageData();
    }

    @Override
    public String getImageType(Long id) {
        Service service = serviceRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Service not found: " + id));
        return service.getImageType();
    }
}