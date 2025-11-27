package com.example.practiceusersession.controller;

import com.example.practiceusersession.dto.*;
import com.example.practiceusersession.service.VerifyOtpService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/otp")
public class VerifyOtpController {

    @Autowired
    private VerifyOtpService otpService;

    @PostMapping("/resendOtp")
    public ResponseEntity<GenericResponseDto<ResendOtpResponseDto>> resendOtp(
            @RequestBody ResendOtpRequestDto requestDto) {
        return new ResponseEntity<>(
                GenericResponseDto.<ResendOtpResponseDto>builder()
                        .error(false)
                        .message("OTP sent again!, please check your email inbox and verify the OTP.")
                        .data(otpService.resendOtp(requestDto))
                        .build(),
                HttpStatus.CREATED);
    }

    @PostMapping("/verifyOtp")
    public ResponseEntity<GenericResponseDto<String>> verifyOtp(
            @RequestBody VerifyOtpRequestDto requestDto) {

        String jwtToken = otpService.verifyOtp(requestDto); // Get JWT from service

        return new ResponseEntity<>(
                GenericResponseDto.<String>builder()
                        .error(false)
                        .message("OTP verified successfully! Use this token for authentication.")
                        .data(jwtToken) // Return JWT here
                        .build(),
                HttpStatus.OK);
    }
}
