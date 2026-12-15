package ru.ithb.servicedesk.users.service;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.ithb.servicedesk.users.domain.Role;
import ru.ithb.servicedesk.users.domain.User;
import ru.ithb.servicedesk.users.domain.UserRepository;
import ru.ithb.servicedesk.users.error.ConflictException;
import ru.ithb.servicedesk.users.error.NotFoundException;
import ru.ithb.servicedesk.users.web.dto.UserRequest;
import ru.ithb.servicedesk.users.web.dto.UserResponse;

import java.time.Instant;
import java.util.List;

@Service
public class UserService {

    private final UserRepository repository;

    public UserService(UserRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<UserResponse> findAll() {
        return repository.findAll(Sort.by(Sort.Direction.ASC, "id"))
                .stream()
                .map(UserResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public UserResponse findById(Long id) {
        return UserResponse.from(getUser(id));
    }

    @Transactional
    public UserResponse create(UserRequest request) {
        String username = request.username().trim();
        if (repository.existsByUsername(username)) {
            throw new ConflictException("User with username '" + username + "' already exists");
        }
        User user = new User(
                username,
                request.fullName().trim(),
                request.email().trim(),
                request.role() == null ? Role.EMPLOYEE : request.role(),
                Instant.now()
        );
        return UserResponse.from(repository.save(user));
    }

    @Transactional
    public UserResponse update(Long id, UserRequest request) {
        User user = getUser(id);
        String username = request.username().trim();
        if (repository.existsByUsernameAndIdNot(username, id)) {
            throw new ConflictException("User with username '" + username + "' already exists");
        }
        user.setUsername(username);
        user.setFullName(request.fullName().trim());
        user.setEmail(request.email().trim());
        user.setRole(request.role() == null ? user.getRole() : request.role());
        return UserResponse.from(repository.save(user));
    }

    @Transactional
    public void delete(Long id) {
        repository.delete(getUser(id));
    }

    private User getUser(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new NotFoundException("User " + id + " not found"));
    }
}
