package com.booklog.domain.user.controller;

import com.booklog.domain.user.dto.UserDto;
import com.booklog.domain.user.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@Tag(name = "User API", description = "회원 관리 API")
@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @Operation(summary = "아이디 중복 확인", description = "사용 가능하면 200, 중복이면 409 반환")
    @GetMapping("/check-id")
    public ResponseEntity<Void> checkUserId(@RequestParam String userId) {
        if (userService.isUserIdTaken(userId)) {
            return ResponseEntity.status(409).build();
        }
        return ResponseEntity.ok().build();
    }

    @Operation(summary = "닉네임 중복 확인",
               description = "사용 가능하면 200, 중복이면 409. excludeUserId 전달 시 해당 유저 제외(프로필 수정용)")
    @GetMapping("/check-nickname")
    public ResponseEntity<Void> checkNickname(
            @RequestParam String nickname,
            @RequestParam(required = false) String excludeUserId) {
        if (userService.isNicknameTaken(nickname, excludeUserId)) {
            return ResponseEntity.status(409).build();
        }
        return ResponseEntity.ok().build();
    }

    @Operation(summary = "이메일 중복 확인",
               description = "사용 가능하면 200, 중복이면 409. excludeUserId 전달 시 해당 유저 제외(프로필 수정용)")
    @GetMapping("/check-email")
    public ResponseEntity<Void> checkEmail(
            @RequestParam String email,
            @RequestParam(required = false) String excludeUserId) {
        if (userService.isEmailTaken(email, excludeUserId)) {
            return ResponseEntity.status(409).build();
        }
        return ResponseEntity.ok().build();
    }

    @Operation(summary = "내 정보 조회")
    @GetMapping("/me")
    public ResponseEntity<UserDto.Response> getMyInfo(@AuthenticationPrincipal String currentUserId) {
        return ResponseEntity.ok(userService.getMyInfo(currentUserId));
    }

    @Operation(summary = "내 정보 수정")
    @PutMapping("/me")
    public ResponseEntity<UserDto.Response> updateMyInfo(
            @AuthenticationPrincipal String currentUserId,
            @Valid @RequestBody UserDto.UpdateRequest request) {
        return ResponseEntity.ok(userService.updateMyInfo(currentUserId, request));
    }

    @Operation(summary = "회원 탈퇴")
    @DeleteMapping("/me")
    public ResponseEntity<String> withdrawUser(
            @AuthenticationPrincipal String currentUserId,
            @Valid @RequestBody UserDto.WithdrawRequest request) {
        userService.withdrawUser(currentUserId, request.getPassword());
        return ResponseEntity.ok("회원 탈퇴가 정상적으로 처리되었습니다.");
    }

    @Operation(summary = "프로필 이미지 업로드")
    @PostMapping("/me/profile-image")
    public ResponseEntity<java.util.Map<String, String>> uploadProfileImage(
            @AuthenticationPrincipal String currentUserId,
            @RequestParam("file") MultipartFile file) {
        String imageUrl = userService.uploadProfileImage(currentUserId, file);
        return ResponseEntity.ok(java.util.Map.of("profileImageUrl", imageUrl));
    }
}
