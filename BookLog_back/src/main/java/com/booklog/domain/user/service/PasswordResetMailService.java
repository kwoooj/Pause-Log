package com.booklog.domain.user.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import jakarta.mail.internet.MimeMessage;

@Slf4j
@Service
@RequiredArgsConstructor
public class PasswordResetMailService {

    private final JavaMailSender mailSender;

    @Value("${app.reset-password.base-url}")
    private String baseUrl;

    @Value("${spring.mail.username}")
    private String fromAddress;

    public void sendResetLink(String toEmail, String token) {
        String resetLink = baseUrl + "/reset-password?token=" + token;
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, false, "UTF-8");
            helper.setFrom(fromAddress);
            helper.setTo(toEmail);
            helper.setSubject("[PauseLog] 비밀번호 재설정 안내");
            helper.setText(
                "안녕하세요, PauseLog입니다.\n\n" +
                "아래 링크를 클릭하여 30분 이내에 비밀번호를 재설정해주세요.\n\n" +
                resetLink + "\n\n" +
                "본인이 요청하지 않은 경우 이 이메일을 무시해주세요.\n" +
                "— PauseLog 팀"
            );
            mailSender.send(message);
            log.info("[비밀번호 재설정] 메일 발송 완료 → {}", toEmail);
        } catch (Exception e) {
            log.error("[비밀번호 재설정] 메일 발송 실패 → {} | {}", toEmail, e.getMessage());
            throw new RuntimeException("메일 발송에 실패했습니다. 잠시 후 다시 시도해주세요.");
        }
    }
}
