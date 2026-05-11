package cc.aspark.fileservice.service.impl;

import cc.aspark.common.model.base.ApiResponse;
import cc.aspark.common.utils.ApiResponseUtil;
import cc.aspark.fileservice.service.FileService;
import cc.aspark.fileservice.service.UploadService;
import model.vo.FileVO;
import model.vo.ImageVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class UploadServiceImpl implements UploadService {

    @Autowired
    FileService fileService;

    @Override
    public ApiResponse<ImageVO> uploadImage(MultipartFile file) {
        String url = fileService.uploadImage(file);
        ImageVO imageVO = new ImageVO();
        imageVO.setUrl(url);
        return ApiResponseUtil.success("上传成功", imageVO);
    }

    @Override
    public ApiResponse<FileVO> uploadFile(MultipartFile file) {
        String url = fileService.uploadFile(file);
        FileVO fileVO = new FileVO();
        fileVO.setUrl(url);
        return ApiResponseUtil.success("上传成功",  fileVO);
    }
}