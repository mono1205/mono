package com.example.demo.service;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.example.demo.dto.ClassifyResponse;
import com.example.demo.entity.RecognitionRecord;
import com.example.demo.repository.RecognitionRecordRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Base64;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class GarbageService {

    private final BaiduApiService baiduApiService;
    private final RecognitionRecordRepository recordRepository;
    
    private static final java.util.Map<String, String> CATEGORY_MAP = new java.util.HashMap<>();
    
    static {
        String[] recyclable = {"纸", "报纸", "纸箱", "塑料瓶", "易拉罐", "玻璃瓶", "金属", "衣服", "矿泉水瓶", "饮料瓶"};
        String[] kitchen = {"香蕉", "苹果", "橙子", "蔬菜", "米饭", "面包", "鸡蛋", "果皮", "水果"};
        String[] hazardous = {"电池", "灯管", "药品", "温度计", "杀虫剂", "油漆"};
        String[] other = {"纸巾", "卫生纸", "一次性餐具", "塑料袋", "尘土", "烟蒂"};
        
        for (String item : recyclable) CATEGORY_MAP.put(item, "可回收物");
        for (String item : kitchen) CATEGORY_MAP.put(item, "厨余垃圾");
        for (String item : hazardous) CATEGORY_MAP.put(item, "有害垃圾");
        for (String item : other) CATEGORY_MAP.put(item, "其他垃圾");
    }
    
    private String getCategory(String keyword) {
        for (java.util.Map.Entry<String, String> entry : CATEGORY_MAP.entrySet()) {
            if (keyword.contains(entry.getKey())) {
                return entry.getValue();
            }
        }
        return "其他垃圾";
    }
    
    private String imageToBase64(MultipartFile file) throws IOException {
        BufferedImage originalImage = ImageIO.read(file.getInputStream());
        if (originalImage == null) {
            throw new RuntimeException("无法解析图片");
        }

        int width = originalImage.getWidth();
        int maxWidth = 800;
        BufferedImage processedImage = originalImage;

        if (width > maxWidth) {
            int newWidth = maxWidth;
            int newHeight = (int) ((double) maxWidth / width * originalImage.getHeight());
            processedImage = new BufferedImage(newWidth, newHeight, BufferedImage.TYPE_INT_RGB);
            Graphics2D g2d = processedImage.createGraphics();
            g2d.drawImage(originalImage, 0, 0, newWidth, newHeight, null);
            g2d.dispose();
        }

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(processedImage, "jpg", baos);
        byte[] imageBytes = baos.toByteArray();
        String base64 = Base64.getEncoder().encodeToString(imageBytes);
        // 百度API要求直接传base64，不需要data:image前缀
        return base64;
    }

    public ClassifyResponse classifyImage(MultipartFile file, Long userId) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new RuntimeException("请选择要识别的图片");
        }
        
        log.info("处理图片: {}, 大小: {} bytes, userId: {}", file.getOriginalFilename(), file.getSize(), userId);
        
        String imageBase64 = imageToBase64(file);
        log.info("Base64长度: {} 字符", imageBase64.length());
        
        try {
            JSONObject response = baiduApiService.classifyGarbage(imageBase64);
            
            if (response.containsKey("result")) {
                JSONArray results = response.getJSONArray("result");
                if (results != null && !results.isEmpty()) {
                    JSONObject firstResult = results.getJSONObject(0);
                    String itemName = firstResult.getString("keyword");
                    Double confidence = firstResult.getDouble("score");
                    String category = getCategory(itemName);
                    
                    log.info("识别成功: {} -> {}, userId: {}", itemName, category, userId);
                    
                    RecognitionRecord record = new RecognitionRecord();
                    record.setItemName(itemName);
                    record.setCategory(category);
                    record.setConfidence(confidence);
                    record.setUserId(userId);
                    recordRepository.save(record);
                    
                    return ClassifyResponse.builder()
                            .itemName(itemName)
                            .category(category)
                            .confidence(confidence)
                            .build();
                }
            }
            
            if (response.containsKey("error_msg")) {
                throw new RuntimeException("百度API错误: " + response.getString("error_msg"));
            }
            
            throw new RuntimeException("未能识别出物体");
        } catch (Exception e) {
            log.error("识别异常", e);
            throw new RuntimeException("识别失败: " + e.getMessage());
        }
    }
    
    public List<RecognitionRecord> getHistory(Long userId) {
        if (userId == null) {
            return recordRepository.findAllByOrderByCreatedAtDesc();
        }
        return recordRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }
}
