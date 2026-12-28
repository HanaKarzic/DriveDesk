
package ba.unze.drivedesk.drivedesk.dao;

import ba.unze.drivedesk.drivedesk.model.Candidate;
import ba.unze.drivedesk.drivedesk.model.TrainingStatus;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Date;
import java.time.LocalDate;
import java.time.LocalDateTime;
import ba.unze.drivedesk.drivedesk.model.TrainingPhaseStatus;
public final class CandidateMapper {

    private CandidateMapper() {
    }

    public static Candidate map(ResultSet resultSet)
            throws SQLException {

        Candidate candidate = new Candidate();

        candidate.setCandidateId(
                resultSet.getInt("candidate_id")
        );

        candidate.setInstructorId(
                resultSet.getInt("instructor_id")
        );

        candidate.setFirstName(
                resultSet.getString("first_name")
        );

        candidate.setLastName(
                resultSet.getString("last_name")
        );

        candidate.setJmbg(
                resultSet.getString("jmbg")
        );

        Date dateOfBirth = resultSet.getDate("date_of_birth");

        LocalDate localDate = dateOfBirth == null
                ? null
                : dateOfBirth.toLocalDate();

        candidate.setDateOfBirth(localDate);

        candidate.setAddress(
                resultSet.getString("address")
        );

        candidate.setPhone(
                resultSet.getString("phone")
        );

        candidate.setEmail(
                resultSet.getString("email")
        );

        candidate.setTrainingStatus(
                TrainingStatus.valueOf(
                        resultSet.getString("training_status")
                )
        );

        BigDecimal totalPrice =
                resultSet.getBigDecimal("total_price");

        candidate.setTotalPrice(totalPrice);

        Timestamp createdAt =
                resultSet.getTimestamp("created_at");

        LocalDateTime localDateTime = createdAt == null
                ? null
                : createdAt.toLocalDateTime();

        candidate.setCreatedAt(localDateTime);
        candidate.setArchived(
                resultSet.getBoolean("is_archived")
        );

        candidate.setContractNumber(
                resultSet.getString("contract_number")
        );

        String theoryStatus =
                resultSet.getString("theory_status");

        candidate.setTheoryStatus(
                theoryStatus == null
                        ? null
                        : TrainingPhaseStatus.valueOf(theoryStatus)
        );

        String drivingStatus =
                resultSet.getString("driving_status");

        candidate.setDrivingStatus(
                drivingStatus == null
                        ? null
                        : TrainingPhaseStatus.valueOf(drivingStatus)
        );
        return candidate;
    }
}
