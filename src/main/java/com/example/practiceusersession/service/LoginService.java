package com.example.practiceusersession.service;

import com.example.practiceusersession.dto.LoginRequestDto;
import com.example.practiceusersession.dto.LoginResponseDto;
import com.example.practiceusersession.exception.LoginWrongCredentialsException;
import com.example.practiceusersession.model.User;
import com.example.practiceusersession.model.VerifyOtp;
import com.example.practiceusersession.model.enums.OtpType;
import com.example.practiceusersession.respository.UserRepository;
import com.example.practiceusersession.respository.VerifyOtpRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.concurrent.ThreadLocalRandom;
import java.util.Optional;
import java.util.Random;
import java.util.UUID;

@Service
public class LoginService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private VerifyOtpRepository verifyOtpRepository; // inject repository

    public LoginResponseDto doLogin(LoginRequestDto loginRequest) throws LoginWrongCredentialsException {
        Optional<User> optionalUser = userRepository.findByEmailAndPassword(
                loginRequest.getEmail(), loginRequest.getPassword());

        if (optionalUser.isPresent()) {
            User user = optionalUser.get();

            // Generate OTP using Random
            Random random = new Random();
            String otp = String.valueOf(ThreadLocalRandom.current().nextInt(1000, 10000));
            Long expireIn = System.currentTimeMillis() + (5 * 60 * 1000); // 5 minutes
            UUID tempSessionId = UUID.randomUUID();

            VerifyOtp otpRecord = VerifyOtp.builder()
                    .email(user.getEmail())
                    .otpSessionId(tempSessionId.toString())
                    .otp(otp)
                    .expireIn(expireIn)
                    .type(OtpType.OTP_TYPE_2FA)
                    .isExpired(false)
                    .isUsed(false)
                    .build();

            verifyOtpRepository.save(otpRecord);

            // TODO: send OTP to email if needed

            return LoginResponseDto.builder()
                    .tempSessionId(tempSessionId)
                    .expireIn(expireIn)
                    .type(OtpType.OTP_TYPE_2FA)
                    .build();
        }

        throw new LoginWrongCredentialsException(
                "You've entered wrong email or password, please verify and try again");
    }
}
