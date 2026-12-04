package javaminnder.repository;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import javaminnder.model.User;
import javaminnder.model.UserRole;
import javaminnder.storage.Json;

/** Persiste usuários em {@code users.json}. */
public class UserRepository extends AbstractJsonRepository<User> {

    /*@ public behavior
      @   requires file != null;
      @*/
    public UserRepository(Path file) {
        super(file);
    }

    /*@ public behavior
    @   assignable \everything;
    @   ensures \result != null;
    @   signals_only RuntimeException;
    @   signals (RuntimeException e) true;
    @*/
    public Optional<User> findByEmail(/*@ nullable @*/ String email) {
        if (email == null) {
            return Optional.empty();
        }
        String normalized = email.trim().toLowerCase();
        List<User> users = findAll();
        int size = users.size();
        //@ maintaining 0 <= index;
        //@ loop_modifies index;
        //@ decreases users.size() - index;
        for (int index = 0; index < size; index++) {
            User user = users.get(index);
            if (user != null && user.getEmail() != null && user.getEmail().equals(normalized)) {
                return Optional.of(user);
            }
        }
        return Optional.empty();
    }

    /*@ public behavior
    @   assignable \everything;
    @   ensures true;
    @   signals_only RuntimeException;
    @   signals (RuntimeException e) true;
    @*/
    public boolean existsByEmail(/*@ nullable @*/ String email) {
        return findByEmail(email).isPresent();
    }
    /*@ also
      @ protected normal_behavior
      @   assignable \nothing;
      @   ensures \result != null;
      @*/
    @Override
    protected /*@ pure @*/ String entityName() {
        return "Usuário";
    }

    @Override
    protected User fromJson(Map<String, Object> data) {
        UserRole role = UserRole.valueOf(Json.getString(data, "role"));
        User user = new User(
                Json.getString(data, "username"),
                Json.getString(data, "email"),
                Json.getString(data, "passwordHash"),
                role);
        user.setId(Json.getLong(data, "id", 0L));
        user.setCreatedAt(dateTimeValue(data, "createdAt"));
        user.setUpdatedAt(dateTimeValue(data, "updatedAt"));
        return user;
    }

    /*@ also
      @ protected behavior
      @   requires user != null;
      @   assignable \everything;
      @   ensures \result != null;
      @*/
    @Override
    protected Map<String, Object> toJson(User user) {
        Map<String, Object> data = new HashMap<>();
        putField(data, "id", user.getId());
        putField(data, "username", user.getUsername());
        putField(data, "email", user.getEmail());
        putField(data, "passwordHash", user.getPasswordHash());
        /*@ nullable @*/ UserRole role = user.getRole();
        putField(data, "role", role == null ? null : role.name());
        /*@ nullable @*/ java.time.LocalDateTime createdAt = user.getCreatedAt();
        /*@ nullable @*/ java.time.LocalDateTime updatedAt = user.getUpdatedAt();
        putField(data, "createdAt", createdAt == null ? "null" : createdAt.toString());
        putField(data, "updatedAt", updatedAt == null ? "null" : updatedAt.toString());
        return data;
    }

    /*@ private normal_behavior
      @   requires data != null && key != null;
      @   assignable data.objectState;
      @*/
    private static void putField(
            Map<String, Object> data,
            String key,
            /*@ nullable @*/ Object value) {
        if (value != null) {
            data.put(key, value);
        }
    }
}