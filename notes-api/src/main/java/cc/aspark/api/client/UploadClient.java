package cc.aspark.api.client;

import cc.aspark.api.config.FeignMultipartConfig;
import cc.aspark.api.dto.upload.FIleDTO;
import cc.aspark.api.dto.upload.ImageDTO;
import cc.aspark.api.fallback.UploadClientFallback;
import cc.aspark.common.model.base.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.multipart.MultipartFile;

@FeignClient(
        value = "file-service",
        path = "/upload",
        fallback = UploadClientFallback.class,
        configuration = FeignMultipartConfig.class
)
public interface UploadClient {

    @PostMapping(value = "/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    ApiResponse<ImageDTO> uploadImage(@RequestPart("file") MultipartFile file);

    @PostMapping(value = "/file", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    ApiResponse<FIleDTO> uploadFile(@RequestPart("file") MultipartFile file);
}
