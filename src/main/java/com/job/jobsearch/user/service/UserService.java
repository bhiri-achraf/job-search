package com.job.jobsearch.user.service;


import com.job.jobsearch.candidate.dto.CandidateProfileRequest;
import com.job.jobsearch.common.exception.NotFoundException;
import com.job.jobsearch.user.entity.UserEntity;
import com.job.jobsearch.user.repository.UserRepository;
import com.job.jobsearch.user.dto.UserResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class UserService {
    private final UserRepository userRepository;

    public UserResponse findById(Long id){
        return UserResponse.from(getOrThrow(id));

    }

    private UserEntity getOrThrow(Long id){
       return userRepository.findById(id).orElseThrow(()->new NotFoundException("User not found"));
    }
}
