package javaminnder.model;

/** Usuário do JavaMinder. A senha nunca é guardada em texto puro: apenas o hash. */
public class User extends BaseEntity {

    private /*@ spec_public nullable @*/ String username;
    private /*@ spec_public nullable @*/ String email;
    private /*@ spec_public nullable @*/ String passwordHash;
    private /*@ spec_public nullable @*/ UserRole role;

    //@ public constraint \old(id) == id || \old(email) == email;
    
    /*@ public normal_behavior
      @   assignable \nothing;
      @   ensures this.username == username;
      @   ensures email == null ==> this.email == null;
      @   ensures email != null ==> this.email != null;
      @   ensures this.passwordHash == passwordHash;
      @   ensures this.role == role;
      @*/
    public User(
            /*@ nullable @*/ String username,
            /*@ nullable @*/ String email,
            /*@ nullable @*/ String passwordHash,
            /*@ nullable @*/ UserRole role) {
        super();
        this.username = username;
        this.email = normalizeEmail(email);
        this.passwordHash = passwordHash;
        this.role = role;
    }

    /*@ public normal_behavior
      @   ensures \result == username;
      @*/
    public /*@ pure nullable @*/ String getUsername() {
        return username;
    }

    /*@ public normal_behavior
      @   assignable this.username;
      @   ensures this.username == username;
      @*/
    public void setUsername(/*@ nullable @*/ String username) {
        this.username = username;
    }

    /*@ public normal_behavior
      @   ensures \result == email;
      @*/
    public /*@ pure nullable @*/ String getEmail() {
        return email;
    }

    /*@ public normal_behavior
      @   assignable this.email;
      @   ensures email == null ==> this.email == null;
      @   ensures email != null ==> this.email != null;
      @*/
    public void setEmail(/*@ nullable @*/ String email) {
        this.email = normalizeEmail(email);
    }

    /*@ public normal_behavior
      @   ensures \result == passwordHash;
      @*/
    public /*@ pure nullable @*/ String getPasswordHash() {
        return passwordHash;
    }

    /*@ public normal_behavior
      @   assignable this.passwordHash;
      @   ensures this.passwordHash == passwordHash;
      @*/
    public void setPasswordHash(/*@ nullable @*/ String passwordHash) {
        this.passwordHash = passwordHash;
    }

    /*@ public normal_behavior
      @   ensures \result == role;
      @*/
    public /*@ pure nullable @*/ UserRole getRole() {
        return role;
    }

    /*@ public normal_behavior
      @   assignable this.role;
      @   ensures this.role == role;
      @*/
    public void setRole(/*@ nullable @*/ UserRole role) {
        this.role = role;
    }

    /*@ public normal_behavior
      @   ensures \result == (role == UserRole.ADMIN);
      @*/
    public /*@ pure @*/ boolean isAdmin() {
        return role == UserRole.ADMIN;
    }

    /*@ also
      @ public normal_behavior
      @   requires username != null;
      @   ensures \result == username;
      @*/
    @Override
    public /*@ pure @*/ String label() {
        return username == null ? "" : username;
    }

    /** Linha usada nas listagens administrativas. */
    /*@ public normal_behavior
      @   requires role != null;
      @   ensures \result != null;
      @*/
    public /*@ pure @*/ String describe() {
        return username + " <" + email + "> - " + role.label();
    }

    /*@ private normal_behavior
      @   assignable \nothing;
      @   ensures \result >= 0 && \result <= 65535;
      @*/
    private static char toLowerAsciiChar(char c) {
        if (c >= 'A' && c <= 'Z') {
            return (char) (c + 32);
        }
        return c;
    }

    /*@ private normal_behavior
      @   requires chars != null;
      @   assignable \nothing;
      @   ensures \result != null;
      @*/
    private static String charsToString(char[] chars) {
        return new String(chars);
    }

    /*@ private normal_behavior
      @   assignable \nothing;
      @   ensures email == null ==> \result == null;
      @   ensures email != null ==> \result != null;
      @*/
    private static /*@ nullable @*/ String normalizeEmail(/*@ nullable @*/ String email) {
        if (email == null) {
            return null;
        }
        int len = Math.max(0, email.length());
        char[] chars = new char[len];
        //@ maintaining 0 <= i && i <= len;
        //@ loop_modifies i, chars[*];
        //@ decreases len - i;
        for (int i = 0; i < len; i++) {
            chars[i] = toLowerAsciiChar(email.charAt(i));
        }
        return charsToString(chars);
    }
}