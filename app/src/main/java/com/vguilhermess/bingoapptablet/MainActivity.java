package com.vguilhermess.bingoapptablet;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.content.Context;
import android.media.AudioManager;
import android.os.Build;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;

import java.util.ArrayList;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private Button btnSortear;
    private CheckBox cbSomAtivo;

    private int tipoBingo = 75;
    private boolean manualAtivo = false;
    private boolean autoSorteioAtivo = false;
    private boolean autoSorteioPausado = false;
    private int intervaloSegundos = 5;

    private Sorteador sorteador;
    private Cronometro cronometro;
    private TextToSpeech tts;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        AppCompatDelegate.setCompatVectorFromResourcesEnabled(true);
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        setContentView(R.layout.activity_main);

        TextView lastNumberText = findViewById(R.id.lastNumber);
        TextView previousNumberText = findViewById(R.id.previousNumber);
        TextView tempoSorteioText = findViewById(R.id.tempoSorteio);
        TextView contadorBolasText = findViewById(R.id.contadorBolas);
        GridLayout numberGrid = findViewById(R.id.numberGrid);
        btnSortear = findViewById(R.id.btnSortear);
        Button btnReset = findViewById(R.id.btnReset);
        Button btnConfig = findViewById(R.id.btnConfig);

        // ===== Animação de entrada da tela =====
        View painel = findViewById(R.id.mainLayout);
        painel.setAlpha(0f);
        painel.animate().alpha(1f).setDuration(400).start();

        configurarBolinhasTexto(
                lastNumberText,
                R.dimen.last_number_circle_size,
                R.dimen.last_number_text_size
        );

        configurarBolinhasTexto(
                previousNumberText,
                R.dimen.previous_number_circle_size,
                R.dimen.previous_number_text_size
        );

        // CheckBox interno para persistir a preferência de som
        cbSomAtivo = new CheckBox(this);
        cbSomAtivo.setChecked(true);

        // Inicializa TTS
        tts = new TextToSpeech(this, new TextToSpeech.OnInitListener() {
            @Override
            public void onInit(int status) {
                if (status == TextToSpeech.SUCCESS) {
                    tts.setLanguage(new Locale("pt", "BR"));
                    tts.setPitch(1.0f);
                    tts.setSpeechRate(1.0f);
                }
            }
        });

        if (savedInstanceState != null) {
            tipoBingo = savedInstanceState.getInt("tipoBingo", 75);
            manualAtivo = savedInstanceState.getBoolean("manualAtivo", false);
            autoSorteioAtivo = savedInstanceState.getBoolean("autoSorteioAtivo", false);
            autoSorteioPausado = savedInstanceState.getBoolean("autoSorteioPausado", false);
            intervaloSegundos = savedInstanceState.getInt("intervaloSegundos", 5);
            cbSomAtivo.setChecked(savedInstanceState.getBoolean("somAtivo", true));
        }

        cronometro = new Cronometro(tempoSorteioText);
        sorteador = new Sorteador(tipoBingo, numberGrid, lastNumberText, previousNumberText, contadorBolasText, this);
        sorteador.setIntervaloSegundos(intervaloSegundos);

        // ✅ Restaura os números ANTES de construir a grade
        // (evita animações desnecessárias e garante que a grade já nasça com os estados corretos)
        if (savedInstanceState != null) {
            ArrayList<Integer> numerosSorteados = savedInstanceState.getIntegerArrayList("numerosSorteados");
            if (numerosSorteados != null && !numerosSorteados.isEmpty()) {
                sorteador.restaurarNumeros(numerosSorteados);
            }
        }

        sorteador.inicializarGrade();

        if (savedInstanceState != null) {
            long tempoDecorrido = savedInstanceState.getLong("tempoDecorrido", 0);
            cronometro.setTempoDecorrido(tempoDecorrido);
            boolean cronometroAtivo = savedInstanceState.getBoolean("cronometroAtivo", false);
            if (cronometroAtivo) cronometro.iniciar();

            if (autoSorteioAtivo && !autoSorteioPausado) {
                sorteador.iniciarSorteioAutomatico();
                cronometro.iniciar();
            }
        }

        atualizarTextoDosBotoes();

        btnSortear.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                if (manualAtivo) {
                    cronometro.iniciar();
                    mostrarDialogoManual();
                } else if (autoSorteioAtivo) {
                    if (autoSorteioPausado) {
                        cronometro.iniciar();
                        autoSorteioPausado = false;
                        btnSortear.setText(R.string.pausar);
                        sorteador.iniciarSorteioAutomatico();
                    } else {
                        autoSorteioPausado = true;
                        cronometro.parar();
                        btnSortear.setText(R.string.continuar);
                        sorteador.pausarSorteio();
                    }
                } else {
                    int numero = sorteador.sortearNumeroUnico();
                    falarNumero(numero);
                    cronometro.iniciar();
                }
            }
        });

        btnReset.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                new AlertDialog.Builder(MainActivity.this)
                        .setTitle("Confirmar reinício")
                        .setMessage("Tem certeza que deseja resetar o jogo?\nTodos os números sorteados serão perdidos.")
                        .setPositiveButton("Sim, resetar", (dialog, which) -> {
                            autoSorteioAtivo = false;
                            autoSorteioPausado = false;
                            manualAtivo = false;
                            sorteador.resetar();
                            cronometro.resetar();
                            sorteador.inicializarGrade();
                            atualizarTextoDosBotoes();
                        })
                        .setNegativeButton("Cancelar", null)
                        .show();
            }
        });

        btnConfig.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                mostrarDialogoConfiguracao();
            }
        });
    }

    private void configurarBolinhasTexto(TextView tv, int dimenTamanho, int dimenTexto) {
        tv.setGravity(Gravity.CENTER);
        tv.setTextSize(
                TypedValue.COMPLEX_UNIT_PX,
                getResources().getDimension(dimenTexto)
        );
        tv.setPadding(0, 0, 0, 0);
        int tamanho = getResources().getDimensionPixelSize(dimenTamanho);
        tv.setWidth(tamanho);
        tv.setHeight(tamanho);
    }

    private void mostrarDialogoManual() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Marcar Número");

        final EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        input.setHint("Digite um número de 1 a " + tipoBingo);
        builder.setView(input);

        builder.setPositiveButton("OK", (dialog, which) -> {
            String texto = input.getText().toString();
            if (texto.isEmpty()) return;

            int numero = Integer.parseInt(texto);
            boolean sucesso = sorteador.marcarNumeroManual(numero);
            if (sucesso) {
                falarNumero(numero);
            } else {
                Toast.makeText(this, "Número inválido ou já marcado!", Toast.LENGTH_SHORT).show();
            }
        });

        builder.setNegativeButton("Cancelar", null);
        builder.show();
    }

    public void falarNumero(int numero) {
        if (cbSomAtivo != null && cbSomAtivo.isChecked() && numero > 0 && tts != null) {
            String texto = "Número " + numero;
            tts.setSpeechRate(0.8f);

            AudioManager audioManager = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
            if (audioManager != null) {
                int maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, maxVolume, 0);
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                tts.speak(texto, TextToSpeech.QUEUE_FLUSH, null, "NUMERO_ID");
            } else {
                tts.speak(texto, TextToSpeech.QUEUE_FLUSH, null);
            }
        }
    }

    @SuppressLint("SetTextI18n")
    private void mostrarDialogoConfiguracao() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Configurações");

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        int paddingPx = (int) (16 * getResources().getDisplayMetrics().density);
        layout.setPadding(paddingPx, paddingPx, paddingPx, paddingPx);

        String[] opcoes = {"Bingo 1–75", "Bingo 1–90"};
        Spinner spinnerTipo = new Spinner(this);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, opcoes);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerTipo.setAdapter(adapter);
        spinnerTipo.setSelection(tipoBingo == 75 ? 0 : 1);
        layout.addView(spinnerTipo);

        CheckBox cbManual = new CheckBox(this);
        cbManual.setText("Sorteio Manual");
        cbManual.setChecked(manualAtivo);
        layout.addView(cbManual);

        CheckBox cbAuto = new CheckBox(this);
        cbAuto.setText("Sorteio Automático");
        cbAuto.setChecked(autoSorteioAtivo);
        layout.addView(cbAuto);

        CheckBox cbSomDialogo = new CheckBox(this);
        cbSomDialogo.setText("Som ativado");
        cbSomDialogo.setChecked(cbSomAtivo != null && cbSomAtivo.isChecked());
        layout.addView(cbSomDialogo);

        Spinner spinnerIntervalo = criarSpinnerIntervalo(intervaloSegundos);
        layout.addView(spinnerIntervalo);

        builder.setView(layout);

        builder.setPositiveButton("OK", (dialog, which) -> {
            tipoBingo = spinnerTipo.getSelectedItemPosition() == 0 ? 75 : 90;
            manualAtivo = cbManual.isChecked();
            autoSorteioAtivo = cbAuto.isChecked();
            intervaloSegundos = (Integer) spinnerIntervalo.getSelectedItem();

            cbSomAtivo.setChecked(cbSomDialogo.isChecked());

            if (sorteador.getNumerosSorteados().isEmpty()) {
                sorteador.setTipoBingo(tipoBingo);
                sorteador.inicializarGrade();
            } else {
                sorteador.setIntervaloSegundos(intervaloSegundos);
            }

            if (autoSorteioAtivo) {
                sorteador.iniciarSorteioAutomatico();
                cronometro.iniciar();
                autoSorteioPausado = false;
            } else {
                sorteador.pausarSorteio();
                cronometro.parar();
            }

            atualizarTextoDosBotoes();
        });

        builder.setNegativeButton("Cancelar", null);
        builder.show();
    }

    @SuppressLint("SetTextI18n")
    private void atualizarTextoDosBotoes() {
        if (manualAtivo) btnSortear.setText("Marcar");
        else if (autoSorteioAtivo) btnSortear.setText(autoSorteioPausado ? "Continuar" : "Pausar");
        else btnSortear.setText("Sortear");
    }

    private Spinner criarSpinnerIntervalo(int intervaloAtual) {
        Integer[] intervalos = {3, 5, 10, 15, 20};
        Spinner spinner = new Spinner(this);
        ArrayAdapter<Integer> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, intervalos);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);

        int posSelecionada = 1;
        for (int i = 0; i < intervalos.length; i++) {
            if (intervalos[i] == intervaloAtual) {
                posSelecionada = i;
                break;
            }
        }
        spinner.setSelection(posSelecionada);
        return spinner;
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt("tipoBingo", tipoBingo);
        outState.putBoolean("manualAtivo", manualAtivo);
        outState.putBoolean("autoSorteioAtivo", autoSorteioAtivo);
        outState.putBoolean("autoSorteioPausado", autoSorteioPausado);
        outState.putInt("intervaloSegundos", intervaloSegundos);
        outState.putBoolean("somAtivo", cbSomAtivo != null && cbSomAtivo.isChecked());

        if (sorteador != null) {
            outState.putIntegerArrayList("numerosSorteados", sorteador.getNumerosSorteados());
        }

        if (cronometro != null) {
            outState.putLong("tempoDecorrido", cronometro.getTempoDecorrido());
            outState.putBoolean("cronometroAtivo", cronometro.isAtivo());
        }
    }

    @Override
    protected void onDestroy() {
        if (sorteador != null) {
            sorteador.pausarSorteio();
        }

        if (cronometro != null) {
            cronometro.parar();
        }

        if (tts != null) {
            tts.stop();
            tts.shutdown();
        }

        super.onDestroy();
    }
}