package lostfound.model;

import java.util.Objects;

/**
 * Base of Student and Worker. Two users of the same kind with the same id are the same person,
 * so they compare equal even when loaded as separate objects.
 */
public abstract class User {
    private final String id;
    private final String name;

    protected User(String id, String name) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("User id cannot be blank");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("User name cannot be blank");
        }
        this.id = id.trim();
        this.name = name.trim();
    }

    public String getId() { return id; }
    public String getName() { return name; }

    // We override equals to ensure that two users of the same kind with the same id compare equal, even when loaded as separate objects.
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;   // a Student never equals a Worker
        return id.equals(((User) o).id);
    }

    // We override hashCode to ensure that two users of the same kind with the same id have the same hash code, even when loaded as separate objects.
    @Override
    public int hashCode() {
        return Objects.hash(getClass(), id);
    }
}
