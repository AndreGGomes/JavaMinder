package javaminnder.repository;

import java.nio.file.Path;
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
    protected /*@ skipesc @*/ User fromJson(Map<String, Object> data) {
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

    @Override
    protected /*@ skipesc @*/ Map<String, Object> toJson(User user) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", user.getId());
        data.put("username", user.getUsername());
        data.put("email", user.getEmail());
        data.put("passwordHash", user.getPasswordHash());
        data.put("role", user.getRole().name());
        data.put("createdAt", String.valueOf(user.getCreatedAt()));
        data.put("updatedAt", String.valueOf(user.getUpdatedAt()));
        return data;
    }
}