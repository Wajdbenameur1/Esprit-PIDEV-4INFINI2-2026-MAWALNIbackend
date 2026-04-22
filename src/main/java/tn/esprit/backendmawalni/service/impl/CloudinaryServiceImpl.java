package tn.esprit.backendmawalni.service.impl;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import tn.esprit.backendmawalni.service.ICloudinaryService;

import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class CloudinaryServiceImpl implements ICloudinaryService {

    private final Cloudinary cloudinary;

    @Override
    public String uploadPhoto(MultipartFile file, String folder) throws Exception {
        Map<?, ?> result = cloudinary.uploader().upload(
                file.getBytes(),
                ObjectUtils.asMap(
                        "folder", folder,
                        "resource_type", "image",
                        "quality", "auto",
                        "fetch_format", "auto"
                )
        );
        String url = (String) result.get("secure_url");
        log.info("Photo uploadée sur Cloudinary : {}", url);
        return url;
    }

    @Override
    public String uploadBase64(String base64Data, String folder) throws Exception {
        // base64Data format : "data:image/jpeg;base64,/9j/4AAQ..."
        Map<?, ?> result = cloudinary.uploader().upload(
                base64Data,
                ObjectUtils.asMap(
                        "folder", folder,
                        "resource_type", "image",
                        "quality", "auto",
                        "fetch_format", "auto"
                )
        );
        String url = (String) result.get("secure_url");
        log.info("Photo base64 uploadée sur Cloudinary : {}", url);
        return url;
    }

    @Override
    public void deletePhoto(String publicId) throws Exception {
        cloudinary.uploader().destroy(publicId, ObjectUtils.emptyMap());
        log.info("Photo supprimée de Cloudinary : {}", publicId);
    }
}