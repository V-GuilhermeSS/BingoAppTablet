package com.vguilhermess.bingoapptablet;

import android.app.Activity;
import android.content.res.Resources;
import android.graphics.Color;
import android.os.Build;
import android.os.Handler;
import android.util.DisplayMetrics;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewTreeObserver;
import android.view.animation.OvershootInterpolator;
import android.widget.GridLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Locale;

public class Sorteador {

    private static final String TAG = "BingoGrid";

    private int tipoBingo;
    private final ArrayList<Integer> todosNumeros = new ArrayList<>();
    private final ArrayList<Integer> numerosSorteados = new ArrayList<>();
    private final ArrayList<TextView> celulas = new ArrayList<>();
    private final GridLayout grid;
    private final Activity activity;

    private final TextView lastNumberText, previousNumberText, contadorBolasText;
    private final Handler handler = new Handler();
    private Runnable sorteioRunnable;
    private boolean rodando = false;
    private int intervaloSegundos = 2;

    /**
     * Listener que dispara quando o layout estiver pronto.
     * Mede o PAI do GridLayout (que tem largura real mesmo com o grid vazio)
     * em vez de depender de grid.getWidth() — que fica 0 quando o GridLayout
     * está dentro de ScrollView/HorizontalScrollView sem filhos.
     */
    private final ViewTreeObserver.OnGlobalLayoutListener layoutListener =
            new ViewTreeObserver.OnGlobalLayoutListener() {
                @Override
                public void onGlobalLayout() {
                    View parent = (View) grid.getParent();
                    int larguraPai = parent != null ? parent.getWidth() : 0;

                    // Fallback: se o pai for 0, tenta a própria grid
                    if (larguraPai == 0) larguraPai = grid.getWidth();

                    if (larguraPai > 0) {
                        removerListener(this);
                        construirGrade(larguraPai);
                    }
                    // Se ainda for 0, aguarda o próximo layout
                }
            };

    public Sorteador(int tipoBingo, GridLayout grid, TextView last, TextView previous,
                     TextView contador, Activity act) {
        this.tipoBingo = tipoBingo;
        this.grid = grid;
        this.lastNumberText = last;
        this.previousNumberText = previous;
        this.contadorBolasText = contador;
        this.activity = act;
        inicializarNumeros();
    }

    private void removerListener(ViewTreeObserver.OnGlobalLayoutListener listener) {
        ViewTreeObserver observer = grid.getViewTreeObserver();
        if (!observer.isAlive()) return;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN) {
            observer.removeOnGlobalLayoutListener(listener);
        } else {
            observer.removeGlobalOnLayoutListener(listener);
        }
    }

    private void inicializarNumeros() {
        todosNumeros.clear();
        numerosSorteados.clear();
        for (int i = 1; i <= tipoBingo; i++) {
            todosNumeros.add(i);
        }
        Collections.shuffle(todosNumeros);
    }

    public void setTipoBingo(int tipoBingo) {
        this.tipoBingo = tipoBingo;
        inicializarNumeros();
    }

    public void setIntervaloSegundos(int novoIntervalo) {
        this.intervaloSegundos = novoIntervalo;
        if (rodando && sorteioRunnable != null) {
            handler.removeCallbacks(sorteioRunnable);
            handler.postDelayed(sorteioRunnable, intervaloSegundos * 1000L);
        }
    }

    /**
     * Restaura os números sorteados SILENCIOSAMENTE.
     * Deve ser chamado ANTES de inicializarGrade() quando a Activity
     * é recriada (ex: ao girar a tela). Popula as listas internas
     * sem mexer em UI (as células ainda não existem neste ponto).
     */
    public void restaurarNumeros(ArrayList<Integer> numeros) {
        if (numeros == null || numeros.isEmpty()) return;

        numerosSorteados.clear();
        numerosSorteados.addAll(numeros);

        todosNumeros.clear();
        for (int i = 1; i <= tipoBingo; i++) {
            if (!numerosSorteados.contains(i)) {
                todosNumeros.add(i);
            }
        }
        Collections.shuffle(todosNumeros);
    }

    public void inicializarGrade() {
        grid.removeAllViews();
        celulas.clear();
        removerListener(layoutListener);

        // Força o GridLayout (e o pai) a re-medir, disparando o listener
        grid.requestLayout();
        if (grid.getParent() instanceof View) {
            ((View) grid.getParent()).requestLayout();
        }

        grid.getViewTreeObserver().addOnGlobalLayoutListener(layoutListener);
    }

    private void construirGrade(int larguraPai) {
        Resources res = activity.getResources();
        DisplayMetrics metrics = res.getDisplayMetrics();
        float densidade = metrics.density;

        // Largura: pai menos padding do grid (e do pai, se houver)
        int larguraDisponivel = larguraPai
                - grid.getPaddingLeft()
                - grid.getPaddingRight();

        if (larguraDisponivel <= 0) {
            Log.w(TAG, "Largura inválida: " + larguraDisponivel + ". Abortando.");
            return;
        }

        int alvoCelulaPhone  = (int) res.getDimension(R.dimen.grid_target_cell_phone);
        int alvoCelulaTablet = (int) res.getDimension(R.dimen.grid_target_cell_tablet);
        int limiarTablet     = (int) res.getDimension(R.dimen.grid_tablet_threshold);
        int minimo           = (int) res.getDimension(R.dimen.grid_cell_min_size);
        int maximo           = (int) res.getDimension(R.dimen.grid_cell_max_size);
        int margem           = (int) res.getDimension(R.dimen.cell_margin);

        int minColunas = res.getInteger(R.integer.grid_min_columns);
        int maxColunas = res.getInteger(R.integer.grid_max_columns);

        float fontRatio;
        try {
            fontRatio = Float.parseFloat(res.getString(R.string.grid_font_ratio));
        } catch (Exception e) {
            fontRatio = 0.38f;
        }

        int alvoCelulaPx = larguraDisponivel > limiarTablet
                ? alvoCelulaTablet
                : alvoCelulaPhone;

        int colunas = larguraDisponivel / alvoCelulaPx;
        if (colunas < minColunas) colunas = minColunas;
        if (colunas > maxColunas) colunas = maxColunas;

        int linhas = (int) Math.ceil((double) tipoBingo / colunas);

        grid.setColumnCount(colunas);
        grid.setRowCount(linhas);

        int tamanhoCelula = (larguraDisponivel / colunas) - (margem * 2);
        if (tamanhoCelula < minimo) tamanhoCelula = minimo;
        if (tamanhoCelula > maximo) tamanhoCelula = maximo;

        float tamanhoFonte = tamanhoCelula * fontRatio;

        Log.d(TAG, "Largura pai: " + larguraPai + "px"
                + " | largura disp: " + larguraDisponivel + "px"
                + " | colunas: " + colunas
                + " | linhas: " + linhas
                + " | célula: " + tamanhoCelula + "px"
                + " | fonte: " + tamanhoFonte + "px");

        for (int i = 1; i <= tipoBingo; i++) {
            TextView cell = new TextView(activity);
            cell.setText(String.format(Locale.US, "%02d", i));
            cell.setTextColor(ContextCompat.getColor(activity, R.color.ball_default_text));
            cell.setBackgroundResource(R.drawable.circle_ball_default);
            cell.setGravity(Gravity.CENTER);
            cell.setTextSize(TypedValue.COMPLEX_UNIT_PX, tamanhoFonte);

            GridLayout.LayoutParams params = new GridLayout.LayoutParams();
            params.width = tamanhoCelula;
            params.height = tamanhoCelula;
            params.setMargins(margem, margem, margem, margem);
            cell.setLayoutParams(params);

            celulas.add(cell);
            grid.addView(cell);
        }

        // Reaplica o estado das bolas já sorteadas
        for (int numero : numerosSorteados) {
            if (numero >= 1 && numero <= celulas.size()) {
                TextView cell = celulas.get(numero - 1);
                cell.setBackgroundResource(R.drawable.circle_ball_selected);
                cell.setTextColor(Color.WHITE);
            }
        }

        // Atualiza o painel (último, anterior, contador)
        if (!numerosSorteados.isEmpty()) {
            int ultimo = numerosSorteados.get(numerosSorteados.size() - 1);
            lastNumberText.setText(String.format(Locale.US, "%02d", ultimo));
            lastNumberText.setBackgroundResource(R.drawable.circle_ball_last);
            lastNumberText.setTextColor(Color.WHITE);

            if (numerosSorteados.size() > 1) {
                int anterior = numerosSorteados.get(numerosSorteados.size() - 2);
                previousNumberText.setText(String.format(Locale.US, "%02d", anterior));
            } else {
                previousNumberText.setText("--");
            }
            previousNumberText.setBackgroundResource(R.drawable.circle_ball_default);
            previousNumberText.setTextColor(
                    ContextCompat.getColor(activity, R.color.ball_default_text));

            contadorBolasText.setText(String.valueOf(numerosSorteados.size()));
        }

        grid.requestLayout();
    }

    public void resetar() {
        inicializarNumeros();
        for (TextView cell : celulas) {
            cell.setBackgroundResource(R.drawable.circle_ball_default);
            cell.setTextColor(ContextCompat.getColor(activity, R.color.ball_default_text));
        }
        lastNumberText.setText("--");
        previousNumberText.setText("--");
        previousNumberText.setBackgroundResource(R.drawable.circle_ball_default);
        previousNumberText.setTextColor(ContextCompat.getColor(activity, R.color.ball_default_text));
        lastNumberText.setBackgroundResource(R.drawable.circle_ball_last);
        lastNumberText.setTextColor(Color.WHITE);
        contadorBolasText.setText("0");
        rodando = false;
        if (sorteioRunnable != null) handler.removeCallbacks(sorteioRunnable);
    }

    public void iniciarSorteioAutomatico() {
        rodando = true;

        if (sorteioRunnable == null) {
            sorteioRunnable = new Runnable() {
                @Override
                public void run() {
                    if (!rodando) return;
                    int numero = sortearNumeroUnico();

                    if (numero > 0 && activity instanceof MainActivity) {
                        ((MainActivity) activity).falarNumero(numero);
                    }

                    handler.postDelayed(this, intervaloSegundos * 1000L);
                }
            };
        }

        handler.removeCallbacks(sorteioRunnable);
        handler.postDelayed(sorteioRunnable, intervaloSegundos * 1000L);
    }

    public void pausarSorteio() {
        rodando = false;
        if (sorteioRunnable != null) handler.removeCallbacks(sorteioRunnable);
    }

    public int sortearNumeroUnico() {
        if (!todosNumeros.isEmpty()) {
            int numero = todosNumeros.remove(0);
            numerosSorteados.add(numero);
            atualizarInterface(numero);
            return numero;
        }
        return -1;
    }

    public boolean marcarNumeroManual(int numero) {
        if (numero < 1 || numero > tipoBingo) return false;
        if (numerosSorteados.contains(numero)) return false;

        numerosSorteados.add(numero);
        todosNumeros.remove(Integer.valueOf(numero));
        atualizarInterface(numero);
        return true;
    }

    private void atualizarInterface(final int numero) {
        activity.runOnUiThread(new Runnable() {
            @Override
            public void run() {
                // Bola anterior
                if (numerosSorteados.size() > 1) {
                    int anterior = numerosSorteados.get(numerosSorteados.size() - 2);
                    previousNumberText.setText(String.format(Locale.US, "%02d", anterior));
                } else {
                    previousNumberText.setText("--");
                }
                previousNumberText.setBackgroundResource(R.drawable.circle_ball_default);
                previousNumberText.setTextColor(
                        ContextCompat.getColor(activity, R.color.ball_default_text));

                // Bola atual (destaque)
                lastNumberText.setText(String.format(Locale.US, "%02d", numero));
                lastNumberText.setBackgroundResource(R.drawable.circle_ball_last);
                lastNumberText.setTextColor(Color.WHITE);
                animarBola(lastNumberText);

                // Contador
                contadorBolasText.setText(String.valueOf(numerosSorteados.size()));

                // Célula da grade
                if (numero >= 1 && numero <= celulas.size()) {
                    TextView cell = celulas.get(numero - 1);
                    cell.setBackgroundResource(R.drawable.circle_ball_selected);
                    cell.setTextColor(Color.WHITE);
                    animarBola(cell);
                }
            }
        });
    }

    private void animarBola(View view) {
        view.setScaleX(0.6f);
        view.setScaleY(0.6f);
        view.animate()
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(350)
                .setInterpolator(new OvershootInterpolator(1.8f))
                .start();
    }

    public ArrayList<Integer> getNumerosSorteados() {
        return numerosSorteados;
    }
}