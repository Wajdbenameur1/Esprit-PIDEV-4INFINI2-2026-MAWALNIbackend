package tn.esprit.backendmawalni.service;

import org.springframework.web.multipart.MultipartFile;

public interface ICloudinaryService {
    String uploadPhoto(MultipartFile file, String folder) throws Exception;
    String uploadBase64(String base64Data, String folder) throws Exception;
    void deletePhoto(String publicId) throws Exception;
}