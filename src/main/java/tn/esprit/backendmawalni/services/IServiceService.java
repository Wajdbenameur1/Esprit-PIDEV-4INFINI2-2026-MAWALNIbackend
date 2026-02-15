package tn.esprit.backendmawalni.services;

import tn.esprit.backendmawalni.entities.Service;
import java.util.List;

public interface IServiceService {

    // CREATE
    Service createService(Service service);

    // READ
    Service getServiceById(Long id);
    List<Service> getAllServices();
    List<Service> getServicesByPartnerEntrepriseId(Long partnerEntrepriseId);
    List<Service> searchServicesByName(String name);

    // UPDATE
    Service updateService(Long id, Service service);

    // DELETE
    void deleteService(Long id);
}