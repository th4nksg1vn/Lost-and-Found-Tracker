package lostfound.ui;

import lostfound.exceptions.StorageException;
import lostfound.model.Student;
import lostfound.model.User;
import lostfound.model.Worker;
import lostfound.service.Tracker;

/** Who is using the app, and the one Tracker every screen shares. There is no password: just a role, an ID and a name. */
public class Session {
    public enum Role { STUDENT, WORKER }

    private final Tracker tracker;
    private Navigator navigator;
    private Role role;
    private User user;

    public Session(Tracker tracker) {
        this.tracker = tracker;
    }

    public Tracker getTracker() { return tracker; }

    public Navigator getNavigator() { return navigator; }
    public void setNavigator(Navigator navigator) { this.navigator = navigator; }

    public Role getRole() { return role; }
    public boolean isStudent() { return role == Role.STUDENT; }
    public boolean isWorker() { return role == Role.WORKER; }
    public User getUser() { return user; }

    public Student getStudent() {
        if (!isStudent()) throw new IllegalStateException("Not signed in as a student");
        return (Student) user;
    }

    public Worker getWorker() {
        if (!isWorker()) throw new IllegalStateException("Not signed in as a worker");
        return (Worker) user;
    }

    /** @throws IllegalArgumentException if the id or name is blank */
    public void signIn(Role role, String id, String name) {
        this.user = role == Role.STUDENT ? new Student(id, name) : new Worker(id, name);
        this.role = role;
    }

    public void signOut() {
        this.role = null;
        this.user = null;
    }

    /** Writes everything to disk. Screens call this after every successful change. */
    public void save() throws StorageException {
        tracker.save();
    }
}
