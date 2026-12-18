package com.job.jobsearch.user.controller;

import com.job.jobsearch.auth.security.CurrentUserId;

import com.job.jobsearch.user.dto.UserResponse;
import com.job.jobsearch.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/me")
@RequiredArgsConstructor
public class MeController {

    private final UserService userService;


    @GetMapping
    public UserResponse me(@CurrentUserId Long userId){
        return userService.findById(userId);
    }


}
