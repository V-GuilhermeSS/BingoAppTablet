package com.vguilhermess.bingoapptablet;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

public class GerenciadorFrases {

    private static final String PREFS = "bingo_frases";
    private static final String KEY_LISTA = "frases";
    private static final String KEY_ATIVAS = "frases_ativas";

    // Frases padrão (usadas se o usuário não cadastrar nenhuma)
    private static final List<String> FRASES_PADRAO = Arrays.asList(
            "Atenção, pessoal!",
            "Vamos lá!",
            "Mais um número!",
            "Não percam o foco!",
            "Olha o próximo!",
            "Preparados?",
            "Boa sorte a todos!",
            "Girando a sorte!"
    );

    private final SharedPreferences prefs;
    private final Random random = new Random();

    public GerenciadorFrases(Context ctx) {
        this.prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public List<String> getFrases() {
        String json = prefs.getString(KEY_LISTA, "[]");
        List<String> frases = new ArrayList<>();
        try {
            JSONArray array = new JSONArray(json);
            for (int i = 0; i < array.length(); i++) {
                frases.add(array.getString(i));
            }
        } catch (JSONException e) {
            // Retorna lista vazia em caso de erro
        }
        return frases;
    }

    public void salvarFrases(List<String> frases) {
        JSONArray array = new JSONArray();
        for (String f : frases) {
            array.put(f);
        }
        prefs.edit().putString(KEY_LISTA, array.toString()).apply();
    }

    public void adicionarFrase(String frase) {
        if (frase == null || frase.trim().isEmpty()) return;
        List<String> frases = getFrases();
        frases.add(frase.trim());
        salvarFrases(frases);
    }

    public void removerFrase(int index) {
        List<String> frases = getFrases();
        if (index >= 0 && index < frases.size()) {
            frases.remove(index);
            salvarFrases(frases);
        }
    }

    public boolean isFrasesAtivas() {
        return prefs.getBoolean(KEY_ATIVAS, false);
    }

    public void setFrasesAtivas(boolean ativas) {
        prefs.edit().putBoolean(KEY_ATIVAS, ativas).apply();
    }

    /**
     * Retorna uma frase aleatória (do usuário, ou padrão se não houver).
     */
    public String getFraseAleatoria() {
        List<String> frases = getFrases();
        if (frases.isEmpty()) frases = FRASES_PADRAO;
        return frases.get(random.nextInt(frases.size()));
    }
}