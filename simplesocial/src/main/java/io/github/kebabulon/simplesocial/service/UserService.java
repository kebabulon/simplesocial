package io.github.kebabulon.simplesocial.service;

import io.github.kebabulon.simplesocial.dto.UserResponse;
import io.github.kebabulon.simplesocial.entity.Post;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import io.github.kebabulon.simplesocial.entity.User;
import io.github.kebabulon.simplesocial.repository.UserRepository;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public User createUser(String username, String password) {
        if (userRepository.existsByUsername(username)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username already taken");
        }

        return userRepository.save(new User(username, passwordEncoder.encode(password)));
    }

    @Transactional(readOnly = true)
    public User findByUsername(String username) {
        return userRepository.findByUsername(username).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    public boolean checkPassword(User user, String rawPassword) {
        return passwordEncoder.matches(rawPassword, user.getPassword());
    }

    @Transactional(readOnly = true)
    public User getUser(long id) {
        return userRepository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }
    @Transactional(readOnly = true)
    public UserResponse getProfile(long userId) {
        return toResponse(getUser(userId));
    }


    @Transactional
    public void follow(long targetUserId,long currentUserId){
        if(targetUserId == currentUserId){
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Нельзя подписаться на себя");
        }
        User currentUser = getUser(currentUserId);
        User targetUser = getUser(targetUserId);
        currentUser.follow(targetUser);
    }
    @Transactional
    public void unfollow(long targetUserId,long currentUserId) {
        User currentUser = getUser(currentUserId);
        User targetUser = getUser(targetUserId);
        if (!currentUser.unfollow(targetUser)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Подписка не найдена");
        }
    }
    @Transactional(readOnly = true)
    public List<UserResponse> getFollowers(long userId) {
        return getUser(userId).getFollowers().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<UserResponse> getFollowing(long userId) {
        return getUser(userId).getFollowing().stream()
                .map(this::toResponse)
                .toList();
    }

    private UserResponse toResponse(User user) {
        return new UserResponse(user.getId(), user.getUsername());
    }
}
