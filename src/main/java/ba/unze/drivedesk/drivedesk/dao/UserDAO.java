package ba.unze.drivedesk.drivedesk.dao;

import ba.unze.drivedesk.drivedesk.model.User;

import java.util.List;
import java.util.Optional;

public interface UserDAO {

    Optional<User> findByUsername(String username);

    List<User> findAll();

    List<User> findFiltered(String searchText, String roleName, Boolean active);

    void insert(User user);

    void update(User user);
    void updatePasswordHash(int userId, String passwordHash);
    void deleteById(int userId);
}