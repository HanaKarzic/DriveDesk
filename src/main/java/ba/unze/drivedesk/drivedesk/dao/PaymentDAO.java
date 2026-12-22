package ba.unze.drivedesk.drivedesk.dao;

import ba.unze.drivedesk.drivedesk.model.Payment;

import java.util.List;

public interface PaymentDAO {
    List<Payment> findAll();

    List<Payment> findByInstructorId(int instructorId);

    int insert(Payment payment);

    boolean deleteById(int paymentId);
}
