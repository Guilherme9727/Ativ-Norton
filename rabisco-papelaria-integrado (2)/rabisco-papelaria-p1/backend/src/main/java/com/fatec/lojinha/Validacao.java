package com.fatec.lojinha;
import java.nio.charset.StandardCharsets;
public final class Validacao {
    private Validacao() {}
    public static boolean senha(String s) {
        return s != null && s.length() >= 8 && s.getBytes(StandardCharsets.UTF_8).length <= 72;
    }
    public static boolean cpf(String cpf) {
        if (cpf == null) return false;
        String n = cpf.replaceAll("\\D", "");
        if (!n.matches("[0-9]{11}") || n.chars().distinct().count() == 1) return false;
        for (int tamanho = 9; tamanho <= 10; tamanho++) {
            int soma = 0;
            for (int i = 0; i < tamanho; i++) soma += (n.charAt(i) - '0') * (tamanho + 1 - i);
            int digito = 11 - soma % 11;
            if (digito >= 10) digito = 0;
            if (digito != n.charAt(tamanho) - '0') return false;
        }
        return true;
    }
}
