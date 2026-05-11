package cc.aspark.api.fallback;

import cc.aspark.api.client.UploadClient;
import cc.aspark.api.dto.upload.FIleDTO;
import cc.aspark.api.dto.upload.ImageDTO;
import cc.aspark.common.model.base.ApiResponse;
import cc.aspark.common.utils.ApiResponseUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.web.multipart.MultipartFile;

@Slf4j
public class UploadClientFallback implements FallbackFactory<UploadClient> {
    @Override
    public UploadClient create(Throwable cause) {
        return new UploadClient() {

            @Override
            public ApiResponse<ImageDTO> uploadImage(MultipartFile file) {
                log.debug("文件服务异常: {}", cause.toString());
                return ApiResponseUtil.error("服务器繁忙");
            }

            @Override
            public ApiResponse<FIleDTO> uploadFile(MultipartFile file) {
                log.debug("文件服务异常: {}", cause.toString());
                return ApiResponseUtil.error("服务器繁忙");
            }
        };
    }
}
