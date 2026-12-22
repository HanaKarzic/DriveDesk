package ba.unze.drivedesk.drivedesk.dao;

import ba.unze.drivedesk.drivedesk.model.Instructor;

import java.util.List;
import java.util.Optional;

public interface InstructorDAO {

    int insert(Instructor instructor);

    int createInstructorWithAccount(
            Instructor instructor,
            String username,
            String password
    );

    Optional<Instructor> findById(int instructorId);

    Optional<Instructor> findByUserId(int userId);

    List<Instructor> findAll();

    List<Instructor> findFiltered(
            String searchText,
            String categoryCode,
            Boolean active,
            Boolean hasCandidates
    );

    boolean update(Instructor instructor);

    boolean updateStatus(int instructorId, boolean active);

    boolean deleteById(int instructorId);
}