package ru.ithb.servicedesk.tickets.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import ru.ithb.servicedesk.tickets.error.NotFoundException;
import ru.ithb.servicedesk.tickets.error.ServiceUnavailableException;

@Component
public class UserClient {

    private final RestClient restClient;

    public UserClient(RestClient.Builder builder,
                      @Value("${clients.users-service.url}") String baseUrl) {
        this.restClient = builder.baseUrl(baseUrl).build();
    }

    public UserDto getUser(Long id) {
        try {
            UserDto user = restClient.get()
                    .uri("/api/users/{id}", id)
                    .retrieve()
                    .body(UserDto.class);
            if (user == null) {
                throw new ServiceUnavailableException("users-service returned an empty response");
            }
            return user;
        } catch (RestClientResponseException ex) {
            if (ex.getStatusCode().value() == 404) {
                throw new NotFoundException("User " + id + " not found");
            }
            throw new ServiceUnavailableException(
                    "users-service returned HTTP " + ex.getStatusCode().value());
        } catch (ResourceAccessException ex) {
            throw new ServiceUnavailableException("users-service is unavailable");
        }
    }

    public record UserDto(Long id, String username, String fullName) {
    }
}
