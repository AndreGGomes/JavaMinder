package javaminnder.service;

import javaminnder.exception.AuthException;
import javaminnder.model.User;

/** Sessão em memória: quem está logado neste processo do JavaMinder. */
public class Session {

    //@ public model boolean loggedIn;

    private /*@ nullable @*/ User currentUser; //@ in loggedIn;
    //@ private represents loggedIn = (currentUser != null);

    //@ public initially !loggedIn;

    /*@ public normal_behavior
      @   ensures !loggedIn;
      @*/
    public Session() {
        this.currentUser = null;
    }

    /*@ public normal_behavior
      @   requires user != null;
      @   assignable loggedIn;
      @   ensures loggedIn;
      @*/
    public void login(User user) {
        this.currentUser = user;
    }

    /*@ public normal_behavior
      @   assignable loggedIn;
      @   ensures !loggedIn;
      @*/
    public void logout() {
        this.currentUser = null;
    }

    /*@ public normal_behavior
      @   assignable \nothing;
      @   ensures \result <==> loggedIn;
      @*/
    public /*@ pure @*/ boolean isAuthenticated() {
        return currentUser != null;
    }

    /*@ public normal_behavior
      @   requires loggedIn;
      @   assignable \nothing;
      @   ensures \result != null;
      @ also
      @ public exceptional_behavior
      @   requires !loggedIn;
      @   assignable \everything;
      @   signals_only RuntimeException;
      @   signals (AuthException e) true;
      @*/
    public User currentUser() {
        if (currentUser == null) {
            throw new AuthException("Nenhum usuário autenticado. Faça login para continuar.");
        }
        return currentUser;
    }
}