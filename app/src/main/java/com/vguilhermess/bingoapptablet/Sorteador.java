package com.vguilhermess.bingoapptablet;

import android.app.Activity;
import android.content.res.Resources;
import android.graphics.Color;
import android.os.Handler;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.animation.OvershootInterpolator;
import android.widget.GridLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Locale;

public class Sorteador {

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

    public Sorteador(int tipoBingo, GridLayout grid, TextView last, TextView previous, TextView contador, Activity act) {
        this.tipoBingo = tipoBingo;
        this.grid = grid;
        this.lastNumberText = last;
        this.previousNumberText = previous;
        this.contadorBolasText = contador;
        this.activity = act;
        inicializarNumeros();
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

    public void inicializarGrade() {
        grid.removeAllViews();
        celulas.clear();

        Resources res = activity.getResources();
        DisplayMetrics metrics = res.getDisplayMetrics();

        int tamanho = (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                res.getDimension(R.dimen.cell_size) / metrics.density,
                metrics);

        float tamanhoFonte = res.getDimension(R.dimen.cell_text_size);
        int margem = (int) res.getDimension(R.dimen.cell_margin);

        for (int i = 1; i <= tipoBingo; i++) {
            TextView cell = new TextView(activity);
            cell.setText(String.format(Locale.US, "%02d", i));
            cell.setTextColor(ContextCompat.getColor(activity, R.color.ball_default_text));
            cell.setBackgroundResource(R.drawable.circle_ball_default);
            cell.setGravity(Gravity.CENTER);
            cell.setTextSize(TypedValue.COMPLEX_UNIT_PX, tamanhoFonte);

            GridLayout.LayoutParams params = new GridLayout.LayoutParams();
            params.width = tamanho;
            params.height = tamanho;
            params.setMargins(margem, margem, margem, margem);
            cell.setLayoutParams(params);

            celulas.add(cell);
            grid.addView(cell);
        }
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
                previousNumberText.setTextColor(ContextCompat.getColor(activity, R.color.ball_default_text));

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