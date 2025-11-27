package com.example.practiceusersession.service;

import com.example.practiceusersession.dto.ResendOtpRequestDto;
import com.example.practiceusersession.dto.ResendOtpResponseDto;
import com.example.practiceusersession.dto.VerifyOtpRequestDto;
import com.example.practiceusersession.exception.*;
import com.example.practiceusersession.model.User;
import com.example.practiceusersession.model.VerifyOtp;
import com.example.practiceusersession.model.enums.OtpType;
import com.example.practiceusersession.respository.UserRepository;
import com.example.practiceusersession.respository.VerifyOtpRepository;
import com.example.practiceusersession.security.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.UUID;

@Service
public class VerifyOtpService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private VerifyOtpRepository verifyOtpRepository;

    @Autowired
    private JwtUtil jwtUtil; // JWT utility

    // Resend OTP method
    public ResendOtpResponseDto resendOtp(ResendOtpRequestDto resendRequest) throws ResendEmailNotFoundException {
        Optional<User> userOpt = userRepository.findByEmail(resendRequest.getRegisteredEmail());
        if (userOpt.isEmpty()) {
            throw new ResendEmailNotFoundException("Provided email is not present in the system");
        }

        List<VerifyOtp> existingOtps = verifyOtpRepository.findInvalidOtpsByEmail(
                resendRequest.getRegisteredEmail(),
                resendRequest.getType());

        // Expire previous OTPs
        existingOtps.forEach(record -> record.setIsExpired(true));
        if (!existingOtps.isEmpty()) {
            verifyOtpRepository.saveAll(existingOtps);
        }

        // Generate new OTP
        Random random = new Random();
        String newOtp = String.valueOf(1000 + random.nextInt(9000)); // 4-digit OTP
        Long newOtpExpiry = System.currentTimeMillis() + (5 * 60 * 1000); // 5 minutes
        UUID newOtpSessionId = UUID.randomUUID();

        VerifyOtp otpRecord = VerifyOtp.builder()
                .email(userOpt.get().getEmail())
                .otpSessionId(newOtpSessionId.toString())
                .otp(newOtp)
                .expireIn(newOtpExpiry)
                .type(resendRequest.getType())
                .isExpired(false)
                .isUsed(false)
                .build();

        verifyOtpRepository.save(otpRecord);

        return ResendOtpResponseDto.builder()
                .otpSessionID(newOtpSessionId)
                .expireIn(newOtpExpiry)
                .type(resendRequest.getType())
                .build();
    }

    // Verify OTP and generate JWT
    public String verifyOtp(VerifyOtpRequestDto requestDto)
            throws OtpExpiredException,
            OtpAlreadyBeenUsedException,
            WrongOtpException,
            InvalidOtpVerificationException {

        Optional<VerifyOtp> optionalOtp = verifyOtpRepository.findByOtpSessionId(requestDto.getOtpSessionId());
        if (optionalOtp.isEmpty()) {
            throw new InvalidOtpVerificationException("Invalid OTP verification request, please try resending the OTP!");
        }

        VerifyOtp fetchedOtp = optionalOtp.get();

        if (fetchedOtp.getIsExpired() || fetchedOtp.getExpireIn() <= System.currentTimeMillis()) {
            throw new OtpExpiredException("Your OTP has expired, please try resending the OTP!");
        }

        if (fetchedOtp.getIsUsed()) {
            throw new OtpAlreadyBeenUsedException("This OTP has already been used, please request a new one!");
        }

        if (!fetchedOtp.getOtp().equals(requestDto.getOtp())) {
            throw new WrongOtpException("Incorrect OTP, please try again!");
        }

        // Mark OTP as used
        fetchedOtp.setIsUsed(true);
        verifyOtpRepository.save(fetchedOtp);

        // Fetch user and generate JWT
        Optional<User> user = userRepository.findByEmail(fetchedOtp.getEmail());
        if (user.isEmpty()) {
            throw new InvalidOtpVerificationException("User not found for this OTP!");
        }

        return jwtUtil.generateToken(user.get().getEmail());
    }
}