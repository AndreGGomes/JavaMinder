package javaminnder.util;

import javaminnder.exception.ValidationException;

/** Regras de validação de entrada compartilhadas pelos serviços. */
public final class Validators {

    /*@ spec_public @*/ private static final int MIN_PASSWORD_LENGTH = 8;

    /*@ private normal_behavior
      @   ensures true;
      @*/
    private Validators() {
    }

    /*@ public behavior
      @   requires minLength >= 0;
      @   requires maxLength >= minLength;
      @*/
    public static String requireText(
            /*@ nullable @*/ String value, String field, int minLength, int maxLength) {
        String clean = value == null ? "" : value.trim();
        if (clean.length() < minLength) {
            throw new ValidationException(
                    "O campo " + field + " precisa de pelo menos " + minLength + " caractere(s).");
        }
        if (clean.length() > maxLength) {
            throw new ValidationException(
                    "O campo " + field + " aceita no máximo " + maxLength + " caracteres.");
        }
        return clean;
    }

    /*@ public behavior
      @   ensures \result != null;
      @   ensures !\result.isEmpty();
      @   signals_only RuntimeException;
      @   signals (ValidationException e) true;
      @*/
    public static String requireEmail(/*@ nullable @*/ String value) {
        String clean = value == null ? "" : value.trim().toLowerCase();
        if (clean.isEmpty()) {
            throw new ValidationException("Informe um e-mail.");
        }
        if (!isValidEmailFormat(clean)) {
            throw new ValidationException("E-mail inválido: " + value);
        }
        return clean;
    }

    /*@ private normal_behavior
      @   requires email != null;
      @   assignable \nothing;
      @*/
    private static boolean isValidEmailFormat(String email) {
        int len = email.length();
        int atIndex = email.indexOf('@');
        if (atIndex <= 0 || atIndex >= len - 3) {
            return false;
        }

        //@ maintaining 0 <= i && i <= atIndex;
        //@ loop_modifies i;
        //@ decreases atIndex - i;
        for (int i = 0; i < atIndex; i++) {
            char c = email.charAt(i);
            if (!isWordChar(c) && c != '.' && c != '+' && c != '-') {
                return false;
            }
        }

        boolean hasDot = false;
        int segmentLength = 0;
        //@ maintaining atIndex + 1 <= i && i <= len;
        //@ maintaining 0 <= segmentLength && segmentLength <= i;
        //@ loop_modifies i, hasDot, segmentLength;
        //@ decreases len - i;
        for (int i = atIndex + 1; i < len; i++) {
            char c = email.charAt(i);
            if (c == '.') {
                if (segmentLength == 0) {
                    return false;
                }
                hasDot = true;
                segmentLength = 0;
            } else if (isWordChar(c) || c == '-') {
                segmentLength++;
            } else {
                return false;
            }
        }
        return hasDot && segmentLength > 0;
    }

    /*@ private normal_behavior
      @   assignable \nothing;
      @*/
    private static boolean isWordChar(char c) {
        return (c >= 'a' && c <= 'z')
                || (c >= 'A' && c <= 'Z')
                || (c >= '0' && c <= '9')
                || c == '_';
    }

    /*@ public behavior
      @   ensures \result != null;
      @   ensures \result.length() >= MIN_PASSWORD_LENGTH;
      @   signals_only RuntimeException;
      @   signals (ValidationException e) true;
      @*/
    public static String requirePassword(/*@ nullable @*/ String value) {
        if (value == null || value.length() < MIN_PASSWORD_LENGTH) {
            throw new ValidationException(
                    "A senha precisa ter pelo menos " + MIN_PASSWORD_LENGTH + " caracteres.");
        }
        if (isBlankString(value)) {
            throw new ValidationException("A senha não pode ser composta apenas de espaços.");
        }
        return value;
    }

    /*@ private normal_behavior
      @   requires s != null;
      @   assignable \nothing;
      @*/
    private static boolean isBlankString(String s) {
        int len = s.length();
        //@ maintaining 0 <= i && i <= len;
        //@ loop_modifies i;
        //@ decreases len - i;
        for (int i = 0; i < len; i++) {
            char c = charAt(s, i);
            if (c != ' ' && c != '\t' && c != '\n' && c != '\r' && c != '\f') {
                return false;
            }
        }
        return true;
    }

    /*@ private normal_behavior
      @   requires s != null && 0 <= index && index < s.length();
      @   assignable \nothing;
      @*/
    private static char charAt(String s, int index) {
        return s.charAt(index);
    }
}