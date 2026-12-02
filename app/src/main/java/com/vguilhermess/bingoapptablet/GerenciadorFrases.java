package com.vguilhermess.bingoapptablet;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedList;
import java.util.List;
import java.util.Random;

public class GerenciadorFrases {

    private static final String PREFS = "bingo_frases";
    private static final String KEY_LISTA = "frases";
    private static final String KEY_ATIVAS = "frases_ativas";

    // Frase final
    private static final String KEY_FINAL_ATIVA = "frase_final_ativa";
    private static final String KEY_FINAL_TEXTO = "frase_final_texto";
    private static final String FRASE_FINAL_PADRAO =
            "Fim de jogo! Todos os números foram sorteados. Parabéns!";

    private static final int HISTORICO_TAMANHO = 3;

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
    private final LinkedList<String> historicoRecente = new LinkedList<>();

    public GerenciadorFrases(Context ctx) {
        this.prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    // ==================== Frases normais ====================

    public List<String> getFrases() {
        String json = prefs.getString(KEY_LISTA, "[]");
        List<String> frases = new ArrayList<>();
        try {
            JSONArray array = new JSONArray(json);
            for (int i = 0; i < array.length(); i++) {
                frases.add(array.getString(i));
            }
        } catch (JSONException e) { }
        return frases;
    }

    public void salvarFrases(List<String> frases) {
        JSONArray array = new JSONArray();
        for (String f : frases) array.put(f);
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

    public String getFraseAleatoria() {
        List<String> frases = getFrases();
        if (frases.isEmpty()) frases = FRASES_PADRAO;

        if (frases.size() == 1) {
            registrarNoHistorico(frases.get(0));
            return frases.get(0);
        }

        List<String> disponiveis = new ArrayList<>();
        for (String f : frases) {
            if (!historicoRecente.contains(f)) disponiveis.add(f);
        }

        if (disponiveis.isEmpty()) {
            historicoRecente.clear();
            disponiveis.addAll(frases);
        }

        String escolhida = disponiveis.get(random.nextInt(disponiveis.size()));
        registrarNoHistorico(escolhida);
        return escolhida;
    }

    private void registrarNoHistorico(String frase) {
        historicoRecente.addLast(frase);
        while (historicoRecente.size() > HISTORICO_TAMANHO) {
            historicoRecente.removeFirst();
        }
    }

    public void limparHistorico() {
        historicoRecente.clear();
    }

    // ==================== Frase final ====================

    public boolean isFraseFinalAtiva() {
        return prefs.getBoolean(KEY_FINAL_ATIVA, true);
    }

    public void setFraseFinalAtiva(boolean ativa) {
        prefs.edit().putBoolean(KEY_FINAL_ATIVA, ativa).apply();
    }

    public String getFraseFinal() {
        String texto = prefs.getString(KEY_FINAL_TEXTO, FRASE_FINAL_PADRAO);
        if (texto == null || texto.trim().isEmpty()) {
            texto = FRASE_FINAL_PADRAO;
        }
        return texto;
    }

    public void setFraseFinal(String texto) {
        if (texto == null || texto.trim().isEmpty()) {
            prefs.edit().remove(KEY_FINAL_TEXTO).apply();
        } else {
            prefs.edit().putString(KEY_FINAL_TEXTO, texto.trim()).apply();
        }
    }

    public String getFraseFinalPadrao() {
        return FRASE_FINAL_PADRAO;
    }
}