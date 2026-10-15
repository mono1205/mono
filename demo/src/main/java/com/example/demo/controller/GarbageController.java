package com.example.demo.controller;

import com.example.demo.dto.ClassifyResponse;
import com.example.demo.dto.Result;
import com.example.demo.entity.RecognitionRecord;
import com.example.demo.service.GarbageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletRequest;
import java.util.List;

@Slf4j
@CrossOrigin(origins = "*")
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class GarbageController {

    private final GarbageService garbageService;

    @GetMapping("/health")
    public Result<String> health() {
        log.info("健康检查");
        return Result.success("服务运行正常");
    }

    @PostMapping("/classify")
    public Result<ClassifyResponse> classify(
            @RequestParam(value = "file", required = false) MultipartFile file,
            @RequestParam(value = "image", required = false) MultipartFile image,
            @RequestParam(value = "photo", required = false) MultipartFile photo,
            @RequestParam(value = "img", required = false) MultipartFile img,
            @RequestParam(value = "userId", required = false) Long userId,
            HttpServletRequest request) {
        
        // 打印请求信息
        log.info("========== 识别请求 ==========");
        log.info("Content-Type: {}", request.getContentType());
        log.info("userId: {}", userId);
        
        // 自动识别图片参数
        MultipartFile imageFile = null;
        if (file != null) {
            imageFile = file;
            log.info("收到 file 参数，文件名: {}, 大小: {} bytes", file.getOriginalFilename(), file.getSize());
        } else if (image != null) {
            imageFile = image;
            log.info("收到 image 参数，文件名: {}, 大小: {} bytes", image.getOriginalFilename(), image.getSize());
        } else if (photo != null) {
            imageFile = photo;
            log.info("收到 photo 参数，文件名: {}, 大小: {} bytes", photo.getOriginalFilename(), photo.getSize());
        } else if (img != null) {
            imageFile = img;
            log.info("收到 img 参数，文件名: {}, 大小: {} bytes", img.getOriginalFilename(), img.getSize());
        } else {
            log.error("未收到任何图片参数");
            return Result.error(400, "请上传图片文件（字段名支持: file, image, photo, img）");
        }
        
        if (imageFile == null || imageFile.isEmpty()) {
            log.error("图片文件为空");
            return Result.error(400, "图片文件为空");
        }
        
        try {
            if (userId == null) {
                userId = 1L;
            }
            ClassifyResponse response = garbageService.classifyImage(imageFile, userId);
            log.info("识别成功: {} -> {}", response.getItemName(), response.getCategory());
            return Result.success(response);
        } catch (Exception e) {
            log.error("识别失败: {}", e.getMessage());
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/history")
    public Result<List<RecognitionRecord>> history(@RequestParam("userId") Long userId) {
        log.info("获取历史记录, userId: {}", userId);
        try {
            List<RecognitionRecord> records = garbageService.getHistory(userId);
            return Result.success(records);
        } catch (Exception e) {
            log.error("获取历史失败: {}", e.getMessage());
            return Result.error(e.getMessage());
        }
    }
}
