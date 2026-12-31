package ba.unze.drivedesk.drivedesk.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ExamTypeTest {

    @Test
    void firstAidUsesItsOwnDatabaseValue() {
        assertEquals("FIRST_AID", ExamType.FIRST_AID.getDbValue());
        assertEquals(ExamType.FIRST_AID, ExamType.fromDatabaseValue("FIRST_AID"));
    }
}