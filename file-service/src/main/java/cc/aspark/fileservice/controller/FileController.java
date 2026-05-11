package cc.aspark.fileservice.controller;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletResponse;
import java.io.*;

@Slf4j
@RestController
@RequestMapping("/file")
public class FileController {

    @Value("${upload.path}")
    private String uploadBasePath;

    @GetMapping("/{fileName}")
    public void getFile(@PathVariable String fileName, HttpServletResponse response) {
        try {
            // 1. 构建文件路径
            File file = new File(uploadBasePath, fileName);

            // 2. 检查文件是否存在
            if (!file.exists() || !file.isFile()) {
                response.setStatus(HttpStatus.NOT_FOUND.value());
                return;
            }

            // 3. 安全检查：防止路径遍历攻击
            String canonicalPath = file.getCanonicalPath();
            String canonicalBasePath = new File(uploadBasePath).getCanonicalPath();
            if (!canonicalPath.startsWith(canonicalBasePath)) {
                response.setStatus(HttpStatus.FORBIDDEN.value());
                return;
            }

            // 4. 设置响应头
            response.setContentType(getContentType(fileName));
            response.setContentLengthLong(file.length());

            // 5. 支持文件下载
            // response.setHeader("Content-Disposition", "attachment; filename=\"" + fileName + "\"");

            // 6. 写入文件到响应流
            try (FileInputStream fis = new FileInputStream(file);
                 BufferedOutputStream bos = new BufferedOutputStream(response.getOutputStream())) {

                byte[] buffer = new byte[8192];
                int bytesRead;
                while ((bytesRead = fis.read(buffer)) != -1) {
                    bos.write(buffer, 0, bytesRead);
                }
                bos.flush();
            }

        } catch (IOException e) {
            log.error("读取文件失败: {}", fileName, e);
            response.setStatus(HttpStatus.INTERNAL_SERVER_ERROR.value());
        }
    }

    /**
     * 根据文件扩展名获取Content-Type
     */
    private String getContentType(String fileName) {
        String extension = fileName.substring(fileName.lastIndexOf('.') + 1).toLowerCase();
        return switch (extension) {
            case "jpg", "jpeg" -> "image/jpeg";
            case "png" -> "image/png";
            case "gif" -> "image/gif";
            case "pdf" -> "application/pdf";
            case "txt" -> "text/plain";
            case "json" -> "application/json";
            case "xml" -> "application/xml";
            case "mp4" -> "video/mp4";
            case "mp3" -> "audio/mpeg";
            default -> "application/octet-stream";
        };
    }
}