package com.vguilhermess.bingoapptablet;

import android.app.Activity;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.graphics.Color;
import android.os.Handler;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.GridLayout;
import android.widget.TextView;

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

        // Se o sorteio automático estiver ativo, reagendar com o novo tempo
        if (rodando && sorteioRunnable != null) {
            handler.removeCallbacks(sorteioRunnable);
            handler.postDelayed(sorteioRunnable, intervaloSegundos * 10L);
        }
    }

    public void inicializarGrade() {
        grid.removeAllViews();
        celulas.clear();

        Resources res = activity.getResources();
        DisplayMetrics metrics = res.getDisplayMetrics();

        // Obtém valores do dimens.xml
        int tamanho = (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                res.getDimension(R.dimen.cell_size) / metrics.density,
                metrics);

        float tamanhoFonte = res.getDimension(R.dimen.cell_text_size); // já em px
        int margem = (int) res.getDimension(R.dimen.cell_margin);

        for (int i = 1; i <= tipoBingo; i++) {
            TextView cell = new TextView(activity);
            cell.setText(String.format(Locale.US, "%02d", i));
            cell.setTextColor(Color.BLACK);
            cell.setBackgroundResource(R.drawable.circle_background);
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



    private int calcularTamanhoCelula() {
        int screenWidth = activity.getResources().getDisplayMetrics().widthPixels;
        activity.getResources().getConfiguration();
        boolean emPaisagem = activity.getResources().getConfiguration().orientation ==
                Configuration.ORIENTATION_LANDSCAPE;
        return emPaisagem ? (int) (screenWidth / 21.0) : (int) (screenWidth / 11.0);
    }

    public void resetar() {
        inicializarNumeros();
        for (TextView cell : celulas) {
            cell.setBackgroundResource(R.drawable.circle_background);
        }
        lastNumberText.setText("--");
        previousNumberText.setText("--");
        contadorBolasText.setText("0");
        rodando = false;
        handler.removeCallbacks(sorteioRunnable);
    }

    public void iniciarSorteioAutomatico() {
        rodando = true;

        if (sorteioRunnable == null) {
            sorteioRunnable = new Runnable() {
                @Override
                public void run() {
                    if (!rodando) return;
                    sortearNumeroUnico();
                    handler.postDelayed(this, intervaloSegundos * 1000L);
                }
            };
        }

        handler.removeCallbacks(sorteioRunnable);
        handler.postDelayed(sorteioRunnable, intervaloSegundos * 1000L);
    }



    public void pausarSorteio() {
        rodando = false;
        handler.removeCallbacks(sorteioRunnable);
    }

    public void sortearNumeroUnico() {
        if (!todosNumeros.isEmpty()) {
            int numero = todosNumeros.remove(0);
            numerosSorteados.add(numero);
            atualizarInterface(numero);
        }
    }

    public boolean marcarNumeroManual(int numero) {
        if (numero < 1 || numero > tipoBingo) return false;
        if (numerosSorteados.contains(numero)) return false;

        numerosSorteados.add(numero);
        todosNumeros.remove(Integer.valueOf(numero));
        atualizarInterface(numero);
        return true;
    }

    private void atualizarInterface(int numero) {
        activity.runOnUiThread(() -> {
            previousNumberText.setText(numerosSorteados.size() > 1
                    ? String.format(Locale.US, "%02d", numerosSorteados.get(numerosSorteados.size() - 2))
                    : "--");
            lastNumberText.setText(String.format(Locale.US, "%02d", numero));
            contadorBolasText.setText(String.valueOf(numerosSorteados.size()));

            if (numero >= 1 && numero <= celulas.size()) {
                TextView cell = celulas.get(numero - 1);
                cell.setBackgroundResource(R.drawable.circle_selected);
            }
        });
    }

    public ArrayList<Integer> getNumerosSorteados() {
        return numerosSorteados;
    }

}
