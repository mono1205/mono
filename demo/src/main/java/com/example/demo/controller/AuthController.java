package com.example.demo.controller;

import com.example.demo.dto.Result;
import com.example.demo.entity.User;
import com.example.demo.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@CrossOrigin(origins = "*")
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UserRepository userRepository;
    private final JavaMailSender mailSender;

    // ==================== 登录 ====================
    @PostMapping("/login")
    public Result<Map<String, Object>> login(@RequestBody User loginUser) {
        Optional<User> userOpt = userRepository.findByUsername(loginUser.getUsername());

        if (userOpt.isEmpty()) {
            return Result.error(401, "用户不存在");
        }

        User user = userOpt.get();
        if (!user.getPassword().equals(loginUser.getPassword())) {
            return Result.error(401, "密码错误");
        }

        Map<String, Object> data = new HashMap<>();
        data.put("userId", user.getId());
        data.put("username", user.getUsername());
        data.put("role", user.getRole() != null ? user.getRole() : "USER");
        data.put("email", user.getEmail());

        return Result.success(data);
    }

    // ==================== 注册 ====================
    @PostMapping("/register")
    public Result<Map<String, Object>> register(@RequestBody User newUser) {
        Optional<User> existing = userRepository.findByUsername(newUser.getUsername());

        if (existing.isPresent()) {
            return Result.error(400, "用户名已存在");
        }

        if (newUser.getEmail() != null && !newUser.getEmail().isEmpty()) {
            Optional<User> emailExists = userRepository.findByEmail(newUser.getEmail());
            if (emailExists.isPresent()) {
                return Result.error(400, "邮箱已被绑定");
            }
        }

        newUser.setRole("USER");
        userRepository.save(newUser);

        Map<String, Object> data = new HashMap<>();
        data.put("userId", newUser.getId());
        data.put("username", newUser.getUsername());
        data.put("role", "USER");
        data.put("email", newUser.getEmail());

        return Result.success(data);
    }

    // ==================== 修改密码 ====================
    @PostMapping("/change-password")
    public Result<String> changePassword(@RequestBody Map<String, String> params) {
        String username = params.get("username");
        String oldPassword = params.get("oldPassword");
        String newPassword = params.get("newPassword");

        if (username == null || oldPassword == null || newPassword == null) {
            return Result.error(400, "请填写完整信息");
        }

        if (newPassword.length() < 3) {
            return Result.error(400, "新密码长度不能少于3位");
        }

        Optional<User> userOpt = userRepository.findByUsername(username);
        if (userOpt.isEmpty()) {
            return Result.error(404, "用户不存在");
        }

        User user = userOpt.get();
        if (!user.getPassword().equals(oldPassword)) {
            return Result.error(401, "原密码错误");
        }

        user.setPassword(newPassword);
        userRepository.save(user);

        return Result.success("密码修改成功");
    }

    // ==================== 绑定邮箱 ====================
    @PostMapping("/bind-email")
    public Result<String> bindEmail(@RequestBody Map<String, String> params) {
        String username = params.get("username");
        String email = params.get("email");

        if (username == null || email == null || email.isEmpty()) {
            return Result.error(400, "请填写邮箱");
        }

        Optional<User> userOpt = userRepository.findByUsername(username);
        if (userOpt.isEmpty()) {
            return Result.error(404, "用户不存在");
        }

        Optional<User> emailExists = userRepository.findByEmail(email);
        if (emailExists.isPresent() && !emailExists.get().getUsername().equals(username)) {
            return Result.error(400, "邮箱已被其他用户绑定");
        }

        User user = userOpt.get();
        user.setEmail(email);
        userRepository.save(user);

        return Result.success("邮箱绑定成功");
    }

    // ==================== 发送重置验证码 ====================
    @PostMapping("/send-reset")
    public Result<String> sendResetCode(@RequestBody Map<String, String> params) {
        String email = params.get("email");

        if (email == null || email.isEmpty()) {
            return Result.error(400, "请填写邮箱");
        }

        Optional<User> userOpt = userRepository.findByEmail(email);
        if (userOpt.isEmpty()) {
            return Result.error(404, "该邮箱未绑定账号");
        }

        User user = userOpt.get();
        String token = UUID.randomUUID().toString().substring(0, 8);
        user.setResetToken(token);
        user.setTokenExpire(LocalDateTime.now().plusMinutes(30));
        userRepository.save(user);

        // 发送邮件
        try {
            SimpleMailMessage message = new SimpleMailMessage();
	    message.setFrom("3290832279@qq.com");
            message.setTo(email);
            message.setSubject("垃圾分类助手 - 密码重置验证码");
            message.setText("尊敬的" + user.getUsername() + "：\n\n您的验证码是：" + token + "\n\n请于30分钟内使用。\n\n如果非本人操作，请忽略此邮件。");
            mailSender.send(message);

            Map<String, Object> data = new HashMap<>();
            data.put("token", token);
            return Result.success("验证码已发送到您的邮箱");
        } catch (Exception e) {
            return Result.error("邮件发送失败: " + e.getMessage());
        }
    }

    // ==================== 重置密码 ====================
    @PostMapping("/reset-password")
    public Result<String> resetPassword(@RequestBody Map<String, String> params) {
        String email = params.get("email");
        String token = params.get("token");
        String newPassword = params.get("newPassword");

        if (email == null || token == null || newPassword == null) {
            return Result.error(400, "请填写完整信息");
        }

        if (newPassword.length() < 3) {
            return Result.error(400, "新密码长度不能少于3位");
        }

        Optional<User> userOpt = userRepository.findByEmail(email);
        if (userOpt.isEmpty()) {
            return Result.error(404, "该邮箱未绑定账号");
        }

        User user = userOpt.get();
        if (user.getResetToken() == null || !user.getResetToken().equals(token)) {
            return Result.error(401, "验证码错误");
        }

        if (user.getTokenExpire() == null || user.getTokenExpire().isBefore(LocalDateTime.now())) {
            return Result.error(401, "验证码已过期");
        }

        user.setPassword(newPassword);
        user.setResetToken(null);
        user.setTokenExpire(null);
        userRepository.save(user);

        return Result.success("密码重置成功");
    }
}
