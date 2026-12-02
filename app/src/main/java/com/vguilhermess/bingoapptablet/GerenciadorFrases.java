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

    /**
     * Quantas frases anteriores devem ser "esquecidas" para evitar repetição.
     * Ex: 3 significa que uma frase só pode ser sorteada novamente depois
     * de outras 3 frases terem sido usadas.
     */
    private static final int HISTORICO_TAMANHO = 3;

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

    // 🔁 Histórico das últimas N frases usadas (mais recente no fim)
    private final LinkedList<String> historicoRecente = new LinkedList<>();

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
     * Retorna uma frase aleatória evitando repetir as últimas N frases usadas.
     *
     * Estratégia:
     *  1. Monta a lista "disponível" = todas as frases menos as do histórico recente.
     *  2. Se a lista ficou vazia (poucas frases cadastradas), reseta o histórico.
     *  3. Sorteia uma da lista disponível.
     *  4. Adiciona a sorteada ao histórico (limitado a HISTORICO_TAMANHO).
     */
    public String getFraseAleatoria() {
        List<String> frases = getFrases();
        if (frases.isEmpty()) frases = FRASES_PADRAO;

        // Se só existe 1 frase, não há como evitar repetição
        if (frases.size() == 1) {
            registrarNoHistorico(frases.get(0));
            return frases.get(0);
        }

        // Filtra as frases que NÃO estão no histórico recente
        List<String> disponiveis = new ArrayList<>();
        for (String f : frases) {
            if (!historicoRecente.contains(f)) {
                disponiveis.add(f);
            }
        }

        // Se todas as frases estão no histórico (poucas frases cadastradas),
        // libera tudo (reseta o histórico).
        if (disponiveis.isEmpty()) {
            historicoRecente.clear();
            disponiveis.addAll(frases);
        }

        // Sorteia entre as disponíveis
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

    /**
     * Limpa o histórico (útil ao resetar o jogo ou trocar o tipo de bingo).
     */
    public void limparHistorico() {
        historicoRecente.clear();
    }
}