package tn.esprit.backendmawalni.service;

import org.springframework.web.multipart.MultipartFile;
import tn.esprit.backendmawalni.dto.ServiceDTO;

import java.io.IOException;
import java.util.List;

public interface IServiceService {

    ServiceDTO createService(ServiceDTO dto, Long partnerEntrepriseId);
    ServiceDTO getServiceById(Long id);
    List<ServiceDTO> getAllServices();
    List<ServiceDTO> getServicesByPartnerEntrepriseId(Long partnerEntrepriseId);
    List<ServiceDTO> searchServicesByName(String name);
    ServiceDTO updateService(Long id, ServiceDTO dto);
    void deleteService(Long id);

    // ── Image ────────────────────────────────────────────────────────────────
    ServiceDTO uploadImage(Long id, MultipartFile file) throws IOException;
    byte[]     getImage(Long id);
    String     getImageType(Long id);
}