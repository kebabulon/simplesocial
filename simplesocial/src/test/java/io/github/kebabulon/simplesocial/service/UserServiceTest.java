package io.github.kebabulon.simplesocial.service;

import io.github.kebabulon.simplesocial.entity.User;
import io.github.kebabulon.simplesocial.mapper.UserMapper;
import io.github.kebabulon.simplesocial.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class UserServiceTest {
    private final UserRepository users = mock(UserRepository.class);
    private final UserMapper userMapper = mock(UserMapper.class);
    private final UserService service = new UserService(users, mock(PasswordEncoder.class), userMapper);
    private final User reader = new User("reader", "password");
    private final User author = new User("author", "password");

    @Test
    void addsFollow() {
        when(users.findById(1L)).thenReturn(Optional.of(reader));
        when(users.findById(2L)).thenReturn(Optional.of(author));

        service.follow(2L, 1L);

        assertEquals(Set.of(author), reader.getFollowing());
    }

    @Test
    void removesFollow() {
        reader.follow(author);
        when(users.findById(1L)).thenReturn(Optional.of(reader));
        when(users.findById(2L)).thenReturn(Optional.of(author));

        service.unfollow(2L, 1L);

        assertTrue(reader.getFollowing().isEmpty());
    }

    @Test
    void rejectsFollowingYourself() {
        ResponseStatusException error = assertThrows(
                ResponseStatusException.class, () -> service.follow(1L, 1L));

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        verifyNoInteractions(users);
    }
}
