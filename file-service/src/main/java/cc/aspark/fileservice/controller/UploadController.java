package cc.aspark.fileservice.controller;

import cc.aspark.common.model.base.ApiResponse;
import cc.aspark.fileservice.service.UploadService;
import model.vo.FileVO;
import model.vo.ImageVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/upload")
public class UploadController {

    @Autowired
    private UploadService uploadService;

    @PostMapping("/image")
    public ApiResponse<ImageVO> uploadImage(@RequestParam("file") MultipartFile file) {
        return uploadService.uploadImage(file);
    }

    @PostMapping("/file")
    public ApiResponse<FileVO> uploadFile(@RequestParam("file") MultipartFile file) {
        return uploadService.uploadFile(file);
    }
}
