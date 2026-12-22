package io.github.kebabulon.simplesocial.service;

import io.github.kebabulon.simplesocial.dto.UpdateProfileRequest;
import io.github.kebabulon.simplesocial.dto.UserResponse;
import io.github.kebabulon.simplesocial.entity.User;
import io.github.kebabulon.simplesocial.mapper.UserMapper;
import io.github.kebabulon.simplesocial.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class UserService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final UserMapper userMapper;

    @Transactional
    public User createUser(String username, String password) {
        if (userRepository.existsByUsername(username)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username already taken");
        }

        return userRepository.save(new User(username, passwordEncoder.encode(password)));
    }

    @Transactional(readOnly = true)
    public User findByUsername(String username) {
        return findUserByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    @Transactional(readOnly = true)
    public Optional<User> findUserByUsername(String username) {
        return userRepository.findByUsername(username);
    }

    public boolean checkPassword(User user, String rawPassword) {
        return passwordEncoder.matches(rawPassword, user.getPassword());
    }

    @Transactional(readOnly = true)
    public User getUser(long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    @Transactional(readOnly = true)
    public UserResponse getProfile(long userId) {
        return userMapper.toResponse(getUser(userId));
    }

    @Transactional
    public UserResponse updateProfile(long currentUserId, UpdateProfileRequest request) {
        User user = getUser(currentUserId);
        user.updateProfile(request.displayName(), request.bio());
        return userMapper.toResponse(user);
    }

    @Transactional
    public void follow(long targetUserId, long currentUserId) {
        if (targetUserId == currentUserId) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Нельзя подписаться на себя");
        }

        User currentUser = getUser(currentUserId);
        User targetUser = getUser(targetUserId);
        currentUser.follow(targetUser);
    }

    @Transactional
    public void unfollow(long targetUserId, long currentUserId) {
        User currentUser = getUser(currentUserId);
        User targetUser = getUser(targetUserId);
        if (!currentUser.unfollow(targetUser)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Подписка не найдена");
        }
    }

    @Transactional(readOnly = true)
    public List<UserResponse> getFollowers(long userId) {
        return getUser(userId).getFollowers().stream().map(userMapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<UserResponse> getFollowing(long userId) {
        return getUser(userId).getFollowing().stream().map(userMapper::toResponse).toList();
    }

    @Transactional
    public void muteAuthor(long authorId, long userId) {
        if (authorId == userId) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot mute yourself");
        }
        getUserForUpdate(userId).muteAuthor(getUser(authorId));
    }

    @Transactional
    public void unmuteAuthor(long authorId, long userId) {
        getUserForUpdate(userId).unmuteAuthor(getUser(authorId));
    }

    @Transactional(readOnly = true)
    public List<UserResponse> getMutedAuthors(long userId) {
        return userRepository.findMutedAuthors(userId).stream().map(userMapper::toResponse).toList();
    }

    private User getUserForUpdate(long userId) {
        return userRepository.findForUpdate(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }
}
