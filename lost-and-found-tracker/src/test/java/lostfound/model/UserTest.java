package lostfound.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class UserTest {

    @Test
    public void storesIdAndNameTrimmed() {
        Student s = new Student("  1001 ", "  Ama Mensah ");
        assertEquals("1001", s.getId());
        assertEquals("Ama Mensah", s.getName());
    }

    @Test
    public void blankOrNullIdIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Student(null, "Ama"));
        assertThrows(IllegalArgumentException.class, () -> new Student("", "Ama"));
        assertThrows(IllegalArgumentException.class, () -> new Worker("   ", "Yaw"));
    }

    @Test
    public void blankOrNullNameIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Student("1001", null));
        assertThrows(IllegalArgumentException.class, () -> new Worker("W01", " "));
    }

    @Test
    public void sameClassAndIdAreEqualEvenWithDifferentNames() {
        Student a = new Student("1001", "Ama");
        Student b = new Student("1001", "Someone else");
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
    }

    @Test
    public void differentIdsAreNotEqual() {
        assertNotEquals(new Student("1001", "Ama"), new Student("1002", "Ama"));
    }

    @Test
    public void aStudentNeverEqualsAWorkerWithTheSameId() {
        Student s = new Student("77", "Sam");
        Worker w = new Worker("77", "Sam");
        assertFalse(s.equals(w));
        assertFalse(w.equals(s));
    }

    @Test
    public void equalsHandlesNullAndOtherTypes() {
        Student s = new Student("1", "A");
        assertFalse(s.equals(null));
        assertFalse(s.equals("1"));
        assertTrue(s.equals(s));
    }
}
