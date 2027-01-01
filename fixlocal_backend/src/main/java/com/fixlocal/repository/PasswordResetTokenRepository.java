package com.fixlocal.repository;

import com.fixlocal.model.PasswordResetToken;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface PasswordResetTokenRepository extends MongoRepository<PasswordResetToken, String> {
    void deleteByUserId(String userId);
}