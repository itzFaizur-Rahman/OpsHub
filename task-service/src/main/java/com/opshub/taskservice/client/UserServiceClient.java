package com.opshub.taskservice.client;

import com.opshub.taskservice.client.dto.UserDto;
import com.opshub.taskservice.exception.UserNotFoundException;
import com.opshub.taskservice.exception.UserServiceUnavailableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

@Component
public class UserServiceClient {

    private static final Logger log = LoggerFactory.getLogger(UserServiceClient.class);

    private final RestTemplate restTemplate;
    private final String userServiceUrl;

    public UserServiceClient(RestTemplate restTemplate,
                             @Value("${app.user-service.url:http://localhost:8081}") String userServiceUrl) {
        this.restTemplate = restTemplate;
        this.userServiceUrl = userServiceUrl;
    }

    public UserDto validateAndFetchUser(Long userId) {
        if (userId == null) {
            return null;
        }

        String url = userServiceUrl + "/users/" + userId;
        log.debug("Initiating cross-service call to User Service at: {}", url);

        try {
            UserDto user = restTemplate.getForObject(url, UserDto.class);
            if (user == null) {
                throw new UserNotFoundException(userId);
            }
            return user;
        } catch (HttpClientErrorException.NotFound ex) {
            log.warn("User ID {} does not exist in User Service (404 Not Found)", userId);
            throw new UserNotFoundException(userId);
        } catch (RestClientException ex) {
            log.error("Failed to connect to User Service at {}. Reason: {}", url, ex.getMessage());
            throw new UserServiceUnavailableException("User Service is currently unavailable. Unable to validate assigned user.", ex);
        }
    }
}
