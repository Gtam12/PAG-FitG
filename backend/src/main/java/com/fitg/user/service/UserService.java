package com.fitg.user.service;

import com.fitg.user.dto.UpdateProfileRequest;
import com.fitg.user.dto.UserResponse;
import com.fitg.user.exception.UserNotFoundException;
import com.fitg.user.model.UserEntity;
import com.fitg.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.apache.catalina.User;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.ZoneId;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserService {

    @Autowired
     private UserRepository userRepository;


     @Transactional(readOnly = true)
     public UserResponse getMe(UUID id) {
     return  userRepository.findById(id).map(UserResponse::from).orElseThrow(UserNotFoundException::new);
     }


     @Transactional
    public UserResponse updateMe(UUID userId, UpdateProfileRequest request) {
         UserEntity user = userRepository.findById(userId).orElseThrow(UserNotFoundException::new);
         if(request.displayName()!=null) {
             user.setDisplayName(request.displayName().trim());
         }
         if(request.dailyCalorieGoal() != null) {
             user.setDailyCalorieGoal(request.dailyCalorieGoal());
         }
         if(request.timezone() != null) {
             user.setTimezone(request.timezone());
         }
         return UserResponse.from(user);
     }

    @Transactional(readOnly = true)
    public ZoneId zoneOf(UUID id) {
        return userRepository.findById(id).map(u -> ZoneId.of(u.getTimezone())).orElseThrow(UserNotFoundException::new);
    }





}
