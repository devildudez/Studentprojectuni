package com.example.student.service.impl;

import com.example.student.dto.user.UserRequest;
import com.example.student.dto.user.UserResponse;
import com.example.student.dto.user.UserResponseList;
import com.example.student.exception.EmailAlreadyExistsException;
import com.example.student.exception.EntityNotFoundException;
import com.example.student.mapper.UserMapper;
import com.example.student.model.User;
import com.example.student.repository.UserRepository;
import com.example.student.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.MessageFormat;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserServiceImpl implements UserService {
    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    @Override
    public boolean existsByEmail(String email) {
        return userRepository.existsByEmail(email);
    }

    @Override
    public boolean register(UserRequest userRequest) {
        User user = userMapper.toEntity(userRequest);
        if (user == null || user.getEmail() == null) {
            log.warn("User registration skipped because required account data was missing");
            return false;
        }
        if (userRepository.existsByEmail(user.getEmail())) {
            log.warn("User registration rejected because the account already exists");
            return false;
        }
        if (user.getPassword() != null && !user.getPassword().isBlank()) {
            user.setPassword(passwordEncoder.encode(user.getPassword()));
        }
        userRepository.save(user);
        log.info("Registered user account");
        return true;
    }

    @Override
    public User findByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(
                        ()->new EntityNotFoundException(
                                MessageFormat.format("User with email {0} not found!", email)));
    }

    @Transactional(readOnly = true)
    @Override
    public UserResponseList findAll() {
        return userMapper.toListResponse(userRepository.findAll());
    }

    @Transactional
    @Override
    public UserResponse save(UserRequest userRequest) {
        if (userRepository.existsByEmail(userRequest.getEmail())) {
            log.warn("User creation rejected because the account already exists");
            throw new EmailAlreadyExistsException(
                    MessageFormat.format("Email {0} is already exists", userRequest.getEmail()));
        } else {
            User user = new User();
            user.setEmail(userRequest.getEmail());
            user.setPassword(passwordEncoder.encode(userRequest.getPassword()));
            user.setRoles(userRequest.getRoles());
            User savedUser = userRepository.save(user);
            log.info("Created user account with id {}", savedUser.getId());
            return userMapper.toResponse(savedUser);
        }
    }

    @Transactional
    @Override
    public UserResponse updateUser(UserRequest userRequest) {
        User existedUser = findByEmail(userRequest.getEmail());
        existedUser.setEmail(userRequest.getEmail());
        existedUser.setRoles(userRequest.getRoles());
        User updatedUser = userRepository.save(existedUser);
        log.info("Updated user account with id {}", updatedUser.getId());
        return userMapper.toResponse(updatedUser);
    }

    @Override
    public void deleteById(Long id) {
        userRepository.deleteById(id);
        log.info("Deleted user account with id {}", id);
    }
}
