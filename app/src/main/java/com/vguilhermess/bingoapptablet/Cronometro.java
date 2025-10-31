package com.vguilhermess.bingoapptablet;

import android.os.Handler;
import android.os.Looper;
import android.widget.TextView;

import java.util.Locale;

public class Cronometro {

    private final TextView tempoText;
    private int segundos = 0;
    private boolean ativo = false;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable runnable;

    public Cronometro(TextView tempoText) {
        this.tempoText = tempoText;
    }

    public void iniciar() {
        if (ativo) return;
        ativo = true;

        runnable = new Runnable() {
            @Override
            public void run() {
                segundos++;
                int minutos = segundos / 60;
                int segs = segundos % 60;

                if (tempoText != null) {
                    tempoText.setText(String.format(Locale.US, "%02d:%02d", minutos, segs));
                }

                handler.postDelayed(this, 1000);
            }
        };
        handler.post(runnable);
    }

    public void parar() {
        ativo = false;
        handler.removeCallbacks(runnable);
    }

    public boolean isAtivo() {
        return ativo;
    }


    public void resetar() {
        handler.removeCallbacks(runnable);
        segundos = 0;
        ativo = false;

        if (tempoText != null) {
            tempoText.setText(R.string.tempo);
        }
    }



    // 🔹 Campos e métodos mínimos para restaurar o tempo
    public long getTempoDecorrido() {
        return segundos;
    }

    public void setTempoDecorrido(long tempo) {
        this.segundos = (int) tempo;
        if (tempoText != null) {
            tempoText.setText(String.format(Locale.US, "%02d:%02d", segundos / 60, segundos % 60));
        }
    }
}
