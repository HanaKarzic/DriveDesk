
package ba.unze.drivedesk.drivedesk.service;

import ba.unze.drivedesk.drivedesk.dao.MySQLUserProfileDAO;
import ba.unze.drivedesk.drivedesk.dao.UserProfileDAO;
import ba.unze.drivedesk.drivedesk.model.User;
import ba.unze.drivedesk.drivedesk.model.UserProfile;

public class UserProfileService {

    private final UserProfileDAO userProfileDAO;

    public UserProfileService() {
        this(new MySQLUserProfileDAO());
    }

    public UserProfileService(UserProfileDAO userProfileDAO) {
        if (userProfileDAO == null) {
            throw new IllegalArgumentException(
                    "UserProfileDAO ne smije biti null."
            );
        }

        this.userProfileDAO = userProfileDAO;
    }

    /**
     * Učitava profil trenutno prijavljenog korisnika.
     */
    public UserProfile getCurrentUserProfile() {

        User currentUser = getCurrentUser();

        return userProfileDAO.findByUserId(currentUser.getUserId())
                .orElseGet(() -> new UserProfile(
                        currentUser.getUserId(),
                        "",
                        "",
                        null,
                        null,
                        null
                ));
    }

    /**
     * Čuva izmjene profila trenutno prijavljenog korisnika.
     */
    public void updateCurrentUserProfile(
            String firstName,
            String lastName,
            String email,
            String phone
    ) {

        User currentUser = getCurrentUser();

        validateProfile(firstName, lastName, email, phone);

        UserProfile profile = userProfileDAO
                .findByUserId(currentUser.getUserId())
                .orElseGet(() -> new UserProfile(
                        currentUser.getUserId(),
                        "",
                        "",
                        null,
                        null,
                        null
                ));

        profile.setFirstName(firstName.trim());
        profile.setLastName(lastName.trim());
        profile.setEmail(normalize(email));
        profile.setPhone(normalize(phone));

        userProfileDAO.save(profile);

        // Osvježavanje podataka u trenutno aktivnoj sesiji.
        currentUser.setFirstName(profile.getFirstName());
        currentUser.setLastName(profile.getLastName());
        currentUser.setEmail(profile.getEmail());
        currentUser.setPhone(profile.getPhone());
    }

    private User getCurrentUser() {

        User currentUser = UserSession.getCurrentUser();

        if (currentUser == null) {
            throw new IllegalStateException(
                    "Nijedan korisnik trenutno nije prijavljen."
            );
        }

        return currentUser;
    }

    private void validateProfile(
            String firstName,
            String lastName,
            String email,
            String phone
    ) {

        if (firstName == null || firstName.isBlank()) {
            throw new IllegalArgumentException(
                    "Ime je obavezno."
            );
        }

        if (lastName == null || lastName.isBlank()) {
            throw new IllegalArgumentException(
                    "Prezime je obavezno."
            );
        }

        if (firstName.trim().length() > 50
                || lastName.trim().length() > 50) {
            throw new IllegalArgumentException(
                    "Ime i prezime mogu imati najviše 50 znakova."
            );
        }

        if (email != null && !email.isBlank()) {
            String emailPattern =
                    "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$";

            if (!email.trim().matches(emailPattern)
                    || email.trim().length() > 100) {
                throw new IllegalArgumentException(
                        "Unesite ispravnu e-mail adresu."
                );
            }
        }

        if (phone != null && !phone.isBlank()) {
            String phonePattern = "^[+0-9()\\-\\s]{6,30}$";

            if (!phone.trim().matches(phonePattern)) {
                throw new IllegalArgumentException(
                        "Unesite ispravan broj telefona."
                );
            }
        }
    }

    private String normalize(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        return value.trim();
    }
}
