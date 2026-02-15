package tn.esprit.backendmawalni.services.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import tn.esprit.backendmawalni.entities.Service;
import tn.esprit.backendmawalni.repositories.ServiceRepository;
import tn.esprit.backendmawalni.services.IServiceService;

import java.time.LocalDateTime;
import java.util.List;

@org.springframework.stereotype.Service
@RequiredArgsConstructor
@Slf4j
public class ServiceServiceImpl implements IServiceService {

    private final ServiceRepository serviceRepository;

    @Override
    public Service createService(Service service) {
        log.info("Création d'un nouveau service: {}", service.getNameService());
        service.setCreatedAt(LocalDateTime.now());
        Service savedService = serviceRepository.save(service);
        log.info("Service créé avec succès, ID: {}", savedService.getServiceId());
        return savedService;
    }

    @Override
    public Service getServiceById(Long id) {
        log.info("Récupération du service avec ID: {}", id);
        return serviceRepository.findById(id)
                .orElseThrow(() -> {
                    log.error("Service non trouvé avec l'ID: {}", id);
                    return new RuntimeException("Service not found with id: " + id);
                });
    }

    @Override
    public List<Service> getAllServices() {
        log.info("Récupération de tous les services");
        List<Service> services = serviceRepository.findAll();
        log.info("Nombre de services trouvés: {}", services.size());
        return services;
    }

    @Override
    public List<Service> getServicesByPartnerEntrepriseId(Long partnerEntrepriseId) {
        log.info("Récupération des services pour le partenaire ID: {}", partnerEntrepriseId);
        List<Service> services = serviceRepository.findByPartnerEntrepriseId(partnerEntrepriseId);
        log.info("Nombre de services trouvés: {}", services.size());
        return services;
    }

    @Override
    public List<Service> searchServicesByName(String name) {
        log.info("Recherche des services contenant: {}", name);
        List<Service> services = serviceRepository.findByNameServiceContainingIgnoreCase(name);
        log.info("Nombre de services trouvés: {}", services.size());
        return services;
    }

    @Override
    public Service updateService(Long id, Service service) {
        log.info("Mise à jour du service avec ID: {}", id);
        Service existingService = getServiceById(id);

        if (service.getNameService() != null) {
            existingService.setNameService(service.getNameService());
        }
        if (service.getDescription() != null) {
            existingService.setDescription(service.getDescription());
        }
        if (service.getPrice() != null) {
            existingService.setPrice(service.getPrice());
        }

        Service updatedService = serviceRepository.save(existingService);
        log.info("Service mis à jour avec succès, ID: {}", updatedService.getServiceId());
        return updatedService;
    }

    @Override
    public void deleteService(Long id) {
        log.info("Suppression du service avec ID: {}", id);
        Service service = getServiceById(id);
        serviceRepository.delete(service);
        log.info("Service supprimé avec succès, ID: {}", id);
    }
}
