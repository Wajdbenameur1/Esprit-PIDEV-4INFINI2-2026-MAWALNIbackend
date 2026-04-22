package tn.esprit.backendmawalni.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.multipart.MultipartFile;
import tn.esprit.backendmawalni.dto.CategoryListDTO;
import tn.esprit.backendmawalni.dto.RestockRequestDTO;
import tn.esprit.backendmawalni.dto.ServiceDTO;
import tn.esprit.backendmawalni.dto.StockResponseDTO;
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
                        ? (s.getPartnerEntreprise().getCompanyName() != null && !s.getPartnerEntreprise().getCompanyName().isBlank()
                            ? s.getPartnerEntreprise().getCompanyName()
                            : s.getPartnerEntreprise().getIdentification())
                        : null)
                .partnerSector(s.getPartnerEntreprise() != null
                        ? s.getPartnerEntreprise().getSector() : null)
                .companyName(s.getPartnerEntreprise() != null
                        ? s.getPartnerEntreprise().getCompanyName() : null)
                .hasImage(s.getImageData() != null && s.getImageData().length > 0)
                .stockInitial(s.getStockInitial() != null ? s.getStockInitial() : 0)
                .category(s.getCategory())
                .build();
    }

    private Service toEntity(ServiceDTO dto) {
        Service s = new Service();
        s.setNameService(dto.getNameService());
        s.setDescription(dto.getDescription());
        s.setPrice(dto.getPrice());
        if (dto.getCategory() != null) s.setCategory(dto.getCategory());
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
        // Mise à jour uniquement des champs texte — image_data non incluse dans le packet SQL
        serviceRepository.updateFieldsOnly(
                id,
                dto.getNameService() != null ? dto.getNameService() : existing.getNameService(),
                dto.getDescription() != null ? dto.getDescription() : existing.getDescription(),
                dto.getPrice()       != null ? dto.getPrice()       : existing.getPrice(),
                dto.getCategory()    != null ? dto.getCategory()    : existing.getCategory()
        );
        return toDTO(serviceRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Service not found: " + id)));
    }

    @Override
    public void deleteService(Long id) {
        Service service = serviceRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Service not found: " + id));

        // 1. Récupérer les commandes liées à ce service
        List<tn.esprit.backendmawalni.entities.Command> commands =
                commandRepository.findByServiceServiceId(id);

        // 2. Pour chaque commande : supprimer paiement + TOUTES ses lignes + la commande
        commands.forEach(command -> {
            paymentRepository.findByCommandId(command.getCommandId())
                    .ifPresent(paymentRepository::delete);
            // Supprimer toutes les LineOrder de la commande (pas seulement celles du service)
            lineOrderRepository.findByCommandCommandId(command.getCommandId())
                    .forEach(lineOrderRepository::delete);
            commandRepository.delete(command);
        });

        // 3. Supprimer les LineOrder orphelines liées à ce service (commandes déjà traitées)
        lineOrderRepository.findByServiceServiceId(id)
                .forEach(lineOrderRepository::delete);

        // 4. Supprimer le service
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

    // ── Stock ─────────────────────────────────────────────────────────────────

    private StockResponseDTO toStockDTO(Service s) {
        Integer consomme = lineOrderRepository.sumConsumedStockByServiceId(s.getServiceId());
        int restant = (s.getStockInitial() != null ? s.getStockInitial() : 0) - consomme;
        StockResponseDTO dto = new StockResponseDTO();
        dto.setServiceId(s.getServiceId());
        dto.setServiceName(s.getNameService());
        dto.setStockInitial(s.getStockInitial() != null ? s.getStockInitial() : 0);
        dto.setStockConsomme(consomme);
        dto.setStockRestant(restant);
        dto.setLowStock(restant <= 5);
        return dto;
    }

    @Override
    public StockResponseDTO getStock(Long serviceId) {
        Service s = serviceRepository.findById(serviceId)
                .orElseThrow(() -> new RuntimeException("Service not found: " + serviceId));
        return toStockDTO(s);
    }

    @Override
    public List<StockResponseDTO> getStockByPartner(Long partnerEntrepriseId) {
        return serviceRepository.findByPartnerEntrepriseId(partnerEntrepriseId)
                .stream().map(this::toStockDTO).collect(Collectors.toList());
    }

    @Override
    public ServiceDTO restockService(Long serviceId, RestockRequestDTO request) {
        Service s = serviceRepository.findById(serviceId)
                .orElseThrow(() -> new RuntimeException("Service not found: " + serviceId));
        s.setStockInitial((s.getStockInitial() != null ? s.getStockInitial() : 0) + request.getQuantity());
        log.info("Restock service {} : +{} → stockInitial={}", serviceId, request.getQuantity(), s.getStockInitial());
        return toDTO(serviceRepository.save(s));
    }

    // ── Catégorie ─────────────────────────────────────────────────────────────

    @Override
    public List<ServiceDTO> getServicesByCategory(String category) {
        if (category == null || category.isBlank()) {
            return serviceRepository.findAllWithPartner().stream().map(this::toDTO).collect(Collectors.toList());
        }
        return serviceRepository.findByCategory(category).stream().map(this::toDTO).collect(Collectors.toList());
    }

    @Override
    public CategoryListDTO getAllCategories() {
        return new CategoryListDTO(serviceRepository.findAllDistinctCategories());
    }
}
