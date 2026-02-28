package tn.esprit.backendmawalni.services.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import tn.esprit.backendmawalni.entities.PartnerEntreprise;
import tn.esprit.backendmawalni.repositories.CommandRepository;
import tn.esprit.backendmawalni.repositories.LineOrderRepository;
import tn.esprit.backendmawalni.repositories.PartnerEntrepriseRepository;
import tn.esprit.backendmawalni.repositories.PaymentRepository;
import tn.esprit.backendmawalni.repositories.ServiceRepository;
import tn.esprit.backendmawalni.services.IPartenerEntrepriseService;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class PartenerEntrepriseServiceImpl implements IPartenerEntrepriseService {

    private final PartnerEntrepriseRepository partnerEntrepriseRepository;
    private final ServiceRepository serviceRepository;
    private final CommandRepository commandRepository;
    private final LineOrderRepository lineOrderRepository;
    private final PaymentRepository paymentRepository;  // ← AJOUTÉ

    @Override
    public PartnerEntreprise createPartnerEntreprise(PartnerEntreprise partnerEntreprise) {
        log.info("Création d'un nouveau partenaire entreprise");
        PartnerEntreprise savedPartner = partnerEntrepriseRepository.save(partnerEntreprise);
        log.info("Partenaire entreprise créé avec succès, ID: {}", savedPartner.getPartnerEntrepriseId());
        return savedPartner;
    }

    @Override
    public PartnerEntreprise getPartnerEntrepriseById(Long id) {
        log.info("Récupération du partenaire entreprise avec ID: {}", id);
        return partnerEntrepriseRepository.findById(id)
                .orElseThrow(() -> {
                    log.error("Partenaire entreprise non trouvé avec l'ID: {}", id);
                    return new RuntimeException("PartnerEntreprise not found with id: " + id);
                });
    }

    @Override
    public List<PartnerEntreprise> getAllPartnerEntreprises() {
        log.info("Récupération de tous les partenaires entreprises");
        List<PartnerEntreprise> partners = partnerEntrepriseRepository.findAll();
        log.info("Nombre de partenaires entreprises trouvés: {}", partners.size());
        return partners;
    }

    @Override
    public List<PartnerEntreprise> getPartnerEntreprisesByUserId(Long userId) {
        log.info("Récupération des partenaires entreprises pour l'utilisateur ID: {}", userId);
        List<PartnerEntreprise> partners = partnerEntrepriseRepository.findByUserId(userId);
        log.info("Nombre de partenaires entreprises trouvés: {}", partners.size());
        return partners;
    }

    @Override
    public List<PartnerEntreprise> getPartnerEntreprisesBySector(String sector) {
        log.info("Récupération des partenaires entreprises du secteur: {}", sector);
        List<PartnerEntreprise> partners = partnerEntrepriseRepository.findBySector(sector);
        log.info("Nombre de partenaires entreprises trouvés: {}", partners.size());
        return partners;
    }

    @Override
    public PartnerEntreprise updatePartnerEntreprise(Long id, PartnerEntreprise partnerEntreprise) {
        log.info("Mise à jour du partenaire entreprise avec ID: {}", id);
        PartnerEntreprise existingPartner = getPartnerEntrepriseById(id);

        if (partnerEntreprise.getAdresse() != null) existingPartner.setAdresse(partnerEntreprise.getAdresse());
        if (partnerEntreprise.getIdentification() != null) existingPartner.setIdentification(partnerEntreprise.getIdentification());
        if (partnerEntreprise.getPatentePhoto() != null) existingPartner.setPatentePhoto(partnerEntreprise.getPatentePhoto());
        if (partnerEntreprise.getRnePhoto() != null) existingPartner.setRnePhoto(partnerEntreprise.getRnePhoto());
        if (partnerEntreprise.getSector() != null) existingPartner.setSector(partnerEntreprise.getSector());
        if (partnerEntreprise.getRib() != null) existingPartner.setRib(partnerEntreprise.getRib());

        PartnerEntreprise updatedPartner = partnerEntrepriseRepository.save(existingPartner);
        log.info("Partenaire entreprise mis à jour avec succès, ID: {}", updatedPartner.getPartnerEntrepriseId());
        return updatedPartner;
    }

    @Override
    public void deletePartnerEntreprise(Long id) {
        log.info("Suppression du partenaire entreprise avec ID: {}", id);
        PartnerEntreprise partner = getPartnerEntrepriseById(id);

        // Ordre strict de suppression pour respecter les FK :
        // Payment → LineOrder → Command → Service → PartnerEntreprise

        serviceRepository.findByPartnerEntrepriseId(id).forEach(service -> {
            Long serviceId = service.getServiceId();

            // 1. Supprimer les LineOrders liées à ce service
            lineOrderRepository.findByServiceServiceId(serviceId)
                    .forEach(lineOrderRepository::delete);
            log.info("LineOrders du service {} supprimées", serviceId);

            // 2. Pour chaque Command liée à ce service
            commandRepository.findByServiceServiceId(serviceId).forEach(command -> {
                Long commandId = command.getCommandId();

                // 2a. ⚠️ Supprimer le Payment AVANT la Command (FK payment→command)
                paymentRepository.findByCommandId(commandId).ifPresent(payment -> {
                    paymentRepository.delete(payment);
                    log.info("Payment lié à la command {} supprimé", commandId);
                });

                // 2b. Supprimer la Command
                commandRepository.delete(command);
                log.info("Command {} supprimée", commandId);
            });

            // 3. Supprimer le Service
            serviceRepository.delete(service);
            log.info("Service {} supprimé", serviceId);
        });

        // 4. Supprimer le PartnerEntreprise
        partnerEntrepriseRepository.delete(partner);
        log.info("Partenaire entreprise supprimé avec succès, ID: {}", id);
    }
}