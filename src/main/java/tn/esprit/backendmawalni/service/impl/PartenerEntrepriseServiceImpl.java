package tn.esprit.backendmawalni.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import tn.esprit.backendmawalni.entities.PartnerEntreprise;
import tn.esprit.backendmawalni.entities.User;
import tn.esprit.backendmawalni.repository.CommandRepository;
import tn.esprit.backendmawalni.repository.LineOrderRepository;
import tn.esprit.backendmawalni.repository.PartnerEntrepriseRepository;
import tn.esprit.backendmawalni.repository.PaymentRepository;
import tn.esprit.backendmawalni.repository.ServiceRepository;
import tn.esprit.backendmawalni.repository.UserRepository;
import tn.esprit.backendmawalni.service.IPartenerEntrepriseService;

import java.util.List;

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

    @Override
    public PartnerEntreprise createPartnerEntreprise(PartnerEntreprise partnerEntreprise,
                                                     String userEmail) {
        log.info("Création d'un partenaire entreprise pour : {}", userEmail);
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new RuntimeException(
                        "Utilisateur non trouvé pour l'email : " + userEmail));
        partnerEntreprise.setUser(user);
        PartnerEntreprise saved = partnerEntrepriseRepository.save(partnerEntreprise);
        log.info("Partenaire créé avec succès, ID: {}", saved.getPartnerEntrepriseId());
        return saved;
    }

    /**
     * ✅ Retourne tous les PartnerEntreprise liés au user connecté (via email JWT).
     * Utilisé pour peupler le dropdown dans le formulaire de création de service.
     */
    @Override
    public List<PartnerEntreprise> getMyPartnerEntreprises(String userEmail) {
        log.info("Récupération des partenaires pour l'utilisateur : {}", userEmail);
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new RuntimeException(
                        "Utilisateur non trouvé pour l'email : " + userEmail));
        return partnerEntrepriseRepository.findByUserId(user.getUserId());
    }

    @Override
    public PartnerEntreprise getPartnerEntrepriseById(Long id) {
        return partnerEntrepriseRepository.findById(id)
                .orElseThrow(() -> new RuntimeException(
                        "PartnerEntreprise not found with id: " + id));
    }

    @Override
    public List<PartnerEntreprise> getAllPartnerEntreprises() {
        return partnerEntrepriseRepository.findAll();
    }

    @Override
    public List<PartnerEntreprise> getPartnerEntreprisesByUserId(Long userId) {
        return partnerEntrepriseRepository.findByUserId(userId);
    }

    @Override
    public List<PartnerEntreprise> getPartnerEntreprisesBySector(String sector) {
        return partnerEntrepriseRepository.findBySector(sector);
    }

    @Override
    public PartnerEntreprise updatePartnerEntreprise(Long id, PartnerEntreprise partnerEntreprise) {
        PartnerEntreprise existing = getPartnerEntrepriseById(id);
        if (partnerEntreprise.getAdresse()        != null) existing.setAdresse(partnerEntreprise.getAdresse());
        if (partnerEntreprise.getIdentification() != null) existing.setIdentification(partnerEntreprise.getIdentification());
        if (partnerEntreprise.getPatentePhoto()   != null) existing.setPatentePhoto(partnerEntreprise.getPatentePhoto());
        if (partnerEntreprise.getRnePhoto()       != null) existing.setRnePhoto(partnerEntreprise.getRnePhoto());
        if (partnerEntreprise.getSector()         != null) existing.setSector(partnerEntreprise.getSector());
        if (partnerEntreprise.getRib()            != null) existing.setRib(partnerEntreprise.getRib());
        return partnerEntrepriseRepository.save(existing);
    }

    @Override
    public void deletePartnerEntreprise(Long id) {
        PartnerEntreprise partner = getPartnerEntrepriseById(id);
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
        log.info("Partenaire entreprise supprimé, ID: {}", id);
    }
}