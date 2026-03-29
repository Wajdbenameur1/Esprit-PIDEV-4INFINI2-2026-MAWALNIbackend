package tn.esprit.backendmawalni.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import tn.esprit.backendmawalni.entities.PartnerEntreprise;
import tn.esprit.backendmawalni.entities.Service;
import tn.esprit.backendmawalni.repository.CommandRepository;
import tn.esprit.backendmawalni.repository.LineOrderRepository;
import tn.esprit.backendmawalni.repository.PartnerEntrepriseRepository;
import tn.esprit.backendmawalni.repository.PaymentRepository;
import tn.esprit.backendmawalni.repository.ServiceRepository;
import tn.esprit.backendmawalni.service.IServiceService;

import java.time.LocalDateTime;
import java.util.List;

@org.springframework.stereotype.Service
@RequiredArgsConstructor
@Slf4j
public class ServiceServiceImpl implements IServiceService {

    private final ServiceRepository           serviceRepository;
    private final PartnerEntrepriseRepository partnerEntrepriseRepository;
    private final CommandRepository           commandRepository;
    private final LineOrderRepository         lineOrderRepository;
    private final PaymentRepository           paymentRepository;

    @Override
    public Service createService(Service service, Long partnerEntrepriseId) {
        log.info("Création du service '{}' pour le partenaire ID: {}",
                service.getNameService(), partnerEntrepriseId);

        PartnerEntreprise partner = partnerEntrepriseRepository.findById(partnerEntrepriseId)
                .orElseThrow(() -> new RuntimeException(
                        "PartnerEntreprise not found with id: " + partnerEntrepriseId));

        service.setPartnerEntreprise(partner);
        service.setCreatedAt(LocalDateTime.now());

        Service saved = serviceRepository.save(service);
        log.info("Service créé avec succès, ID: {}", saved.getServiceId());
        return saved;
    }

    @Override
    public Service getServiceById(Long id) {
        return serviceRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Service not found with id: " + id));
    }

    @Override
    public List<Service> getAllServices() {
        return serviceRepository.findAll();
    }

    @Override
    public List<Service> getServicesByPartnerEntrepriseId(Long partnerEntrepriseId) {
        return serviceRepository.findByPartnerEntrepriseId(partnerEntrepriseId);
    }

    @Override
    public List<Service> searchServicesByName(String name) {
        return serviceRepository.findByNameServiceContainingIgnoreCase(name);
    }

    @Override
    public Service updateService(Long id, Service service) {
        Service existing = getServiceById(id);
        if (service.getNameService() != null) existing.setNameService(service.getNameService());
        if (service.getDescription() != null) existing.setDescription(service.getDescription());
        if (service.getPrice()       != null) existing.setPrice(service.getPrice());
        return serviceRepository.save(existing);
    }

    @Override
    public void deleteService(Long id) {
        Service service = getServiceById(id);
        lineOrderRepository.findByServiceServiceId(id)
                .forEach(lineOrderRepository::delete);
        commandRepository.findByServiceServiceId(id).forEach(command -> {
            paymentRepository.findByCommandId(command.getCommandId())
                    .ifPresent(paymentRepository::delete);
            commandRepository.delete(command);
        });
        serviceRepository.delete(service);
        log.info("Service supprimé avec succès, ID: {}", id);
    }
}