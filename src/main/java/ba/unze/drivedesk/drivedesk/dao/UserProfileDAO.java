
package ba.unze.drivedesk.drivedesk.dao;

import ba.unze.drivedesk.drivedesk.model.UserProfile;

import java.util.Optional;

public interface UserProfileDAO {

    Optional<UserProfile> findByUserId(int userId);

    void save(UserProfile profile);
}
