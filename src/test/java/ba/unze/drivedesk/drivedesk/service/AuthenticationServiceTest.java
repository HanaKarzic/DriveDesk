
package ba.unze.drivedesk.drivedesk.service;

import ba.unze.drivedesk.drivedesk.dao.UserDAO;
import ba.unze.drivedesk.drivedesk.model.User;
import ba.unze.drivedesk.drivedesk.security.PasswordHasher;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class AuthenticationServiceTest {

    private UserDAO userDAO;
    private AuthenticationService authenticationService;
    private boolean testUserActive;
    private final String password = "DriveDeskTest123!";

    @BeforeEach
    void setUp() {
        testUserActive = true;
        userDAO = new UserDAO() {

            @Override
            public Optional<User> findByUsername(String username) {

                if ("test.user".equals(username)) {
                    return Optional.of(
                            new User(
                                    1,
                                    "test.user",
                                    PasswordHasher.hashPassword(password),
                                    "EMPLOYEE",
                                    testUserActive
                            )
                    );
                }

                if ("inactive.user".equals(username)) {
                    return Optional.of(
                            new User(
                                    2,
                                    "inactive.user",
                                    PasswordHasher.hashPassword(password),
                                    "EMPLOYEE",
                                    false
                            )
                    );
                }

                return Optional.empty();
            }

            @Override
            public List<User> findAll() {
                return List.of();
            }

            @Override
            public List<User> findFiltered(
                    String searchText,
                    String roleName,
                    Boolean active
            ) {
                return List.of();
            }

            @Override
            public void insert(User user) {
                throw new UnsupportedOperationException();
            }

            @Override
            public void update(User user) {
                throw new UnsupportedOperationException();
            }

            @Override
            public void updatePasswordHash(int userId, String passwordHash) {
                throw new UnsupportedOperationException();
            }

            @Override
            public void deleteById(int userId) {
                throw new UnsupportedOperationException();
            }
        };

        authenticationService = new AuthenticationService(userDAO);
    }

    @Test
    void shouldAuthenticateWithCorrectCredentials() {

        Optional<User> result =
                authenticationService.authenticate("test.user", password);

        assertTrue(result.isPresent());
        assertEquals("test.user", result.get().getUsername());
        assertEquals("EMPLOYEE", result.get().getRoleName());
    }

    @Test
    void shouldRejectIncorrectPassword() {

        Optional<User> result =
                authenticationService.authenticate(
                        "test.user",
                        "WrongPassword123!"
                );

        assertTrue(result.isEmpty());
    }

    @Test
    void shouldRejectUnknownUsername() {

        Optional<User> result =
                authenticationService.authenticate(
                        "unknown.user",
                        password
                );

        assertTrue(result.isEmpty());
    }

    @Test
    void shouldRejectInactiveUser() {

        Optional<User> result =
                authenticationService.authenticate(
                        "inactive.user",
                        password
                );

        assertTrue(result.isEmpty());
    }

    @Test
    void shouldRejectEmptyCredentials() {

        assertTrue(
                authenticationService.authenticate("", password).isEmpty()
        );

        assertTrue(
                authenticationService.authenticate("test.user", "").isEmpty()
        );
    }

    @Test
    void shouldRejectNullCredentials() {

        assertTrue(
                authenticationService.authenticate(null, password).isEmpty()
        );

        assertTrue(
                authenticationService.authenticate("test.user", null).isEmpty()
        );
    }
    @Test
    void shouldRejectDeactivatedAndAllowReactivatedUser() {

        testUserActive = true;

        assertTrue(
                authenticationService
                        .authenticate("test.user", password)
                        .isPresent()
        );

        testUserActive = false;

        assertTrue(
                authenticationService
                        .authenticate("test.user", password)
                        .isEmpty()
        );

        testUserActive = true;

        assertTrue(
                authenticationService
                        .authenticate("test.user", password)
                        .isPresent()
        );
    }
}
