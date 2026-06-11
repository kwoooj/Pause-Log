package com.booklog.domain.user.model;

import lombok.*;
import java.time.LocalDateTime;

@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RefreshToken {
    private Long id;
    private String userId;
    private String tokenHash;
    private LocalDateTime expiresAt;
    private boolean isRevoked;
    private LocalDateTime createdAt;
}
