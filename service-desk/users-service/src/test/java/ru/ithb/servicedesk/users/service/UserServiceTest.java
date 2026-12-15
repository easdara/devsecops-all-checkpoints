package ru.ithb.servicedesk.users.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.ithb.servicedesk.users.domain.Role;
import ru.ithb.servicedesk.users.domain.User;
import ru.ithb.servicedesk.users.domain.UserRepository;
import ru.ithb.servicedesk.users.error.ConflictException;
import ru.ithb.servicedesk.users.error.NotFoundException;
import ru.ithb.servicedesk.users.web.dto.UserRequest;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository repository;

    @InjectMocks
    private UserService service;

    @Test
    void createsUser() {
        when(repository.existsByUsername("ivanov")).thenReturn(false);
        when(repository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var result = service.create(new UserRequest(" ivanov ", "Иван Иванов", "ivanov@example.com", Role.EMPLOYEE));

        assertEquals("ivanov", result.username());
        assertEquals("Иван Иванов", result.fullName());
        assertEquals(Role.EMPLOYEE, result.role());
        verify(repository).save(any(User.class));
    }

    @Test
    void rejectsDuplicateUsername() {
        when(repository.existsByUsername("ivanov")).thenReturn(true);

        assertThrows(ConflictException.class,
                () -> service.create(new UserRequest("ivanov", "Иван", "ivanov@example.com", Role.EMPLOYEE)));

        verify(repository, never()).save(any());
    }

    @Test
    void failsWhenUserIsMissing() {
        when(repository.findById(42L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.findById(42L));
    }
}
