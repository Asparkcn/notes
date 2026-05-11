package cc.aspark.fileservice.service;


import cc.aspark.common.model.base.ApiResponse;
import model.vo.FileVO;
import model.vo.ImageVO;
import org.springframework.web.multipart.MultipartFile;

public interface UploadService {
    /**
     * 上传图片
     */
    ApiResponse<ImageVO> uploadImage(MultipartFile file);

    ApiResponse<FileVO> uploadFile(MultipartFile file);
}