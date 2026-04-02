package tn.esprit.backendmawalni.service;

import tn.esprit.backendmawalni.dto.ServiceDTO;
import java.util.List;

public interface IServiceService {

    ServiceDTO createService(ServiceDTO dto, Long partnerEntrepriseId);
    ServiceDTO getServiceById(Long id);
    List<ServiceDTO> getAllServices();
    List<ServiceDTO> getServicesByPartnerEntrepriseId(Long partnerEntrepriseId);
    List<ServiceDTO> searchServicesByName(String name);
    ServiceDTO updateService(Long id, ServiceDTO dto);
    void deleteService(Long id);
}