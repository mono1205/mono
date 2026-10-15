package com.example.demo.controller;

import com.example.demo.dto.Result;
import com.example.demo.entity.RecognitionRecord;
import com.example.demo.entity.User;
import com.example.demo.repository.RecognitionRecordRepository;
import com.example.demo.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@CrossOrigin(origins = "*")
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final UserRepository userRepository;
    private final RecognitionRecordRepository recordRepository;

    @GetMapping("/stats")
    public Result<Map<String, Object>> getStats() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("userCount", userRepository.count());
        stats.put("recordCount", recordRepository.count());
        return Result.success(stats);
    }

    @GetMapping("/users")
    public Result<List<User>> getUsers() {
        return Result.success(userRepository.findAll());
    }

    @DeleteMapping("/users/{id}")
    public Result<String> deleteUser(@PathVariable Long id) {
        userRepository.deleteById(id);
        return Result.success("删除成功");
    }

    @GetMapping("/records")
    public Result<List<RecognitionRecord>> getRecords() {
        return Result.success(recordRepository.findAll());
    }

    @DeleteMapping("/records/{id}")
    public Result<String> deleteRecord(@PathVariable Long id) {
        recordRepository.deleteById(id);
        return Result.success("删除成功");
    }
}
