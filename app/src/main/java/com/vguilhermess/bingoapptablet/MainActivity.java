package com.vguilhermess.bingoapptablet;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.media.AudioManager;
import android.os.Build;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;

import java.util.ArrayList;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private static final int REQUEST_CONFIG = 100;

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
    private GerenciadorFrases gerenciadorFrases;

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

        // Animação de entrada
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

        // CheckBox interno para preferência de som (não exibido)
        cbSomAtivo = new CheckBox(this);
        cbSomAtivo.setChecked(true);

        // Gerenciador de frases
        gerenciadorFrases = new GerenciadorFrases(this);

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
        sorteador = new Sorteador(tipoBingo, numberGrid, lastNumberText,
                previousNumberText, contadorBolasText, this);
        sorteador.setIntervaloSegundos(intervaloSegundos);

        if (savedInstanceState != null) {
            ArrayList<Integer> numerosSorteados =
                    savedInstanceState.getIntegerArrayList("numerosSorteados");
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
        } else {
            // ✅ Primeira execução: carrega configs salvas (ou defaults)
            carregarConfiguracoesSalvas();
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

        // ✅ Abre a nova tela de configurações
        btnConfig.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                Intent intent = new Intent(MainActivity.this, ConfiguracoesActivity.class);
                startActivityForResult(intent, REQUEST_CONFIG);
            }
        });
    }

    /**
     * Carrega configurações salvas em SharedPreferences e aplica no jogo.
     * Chamado no onCreate (primeira vez) e no onActivityResult (após salvar).
     */
    private void carregarConfiguracoesSalvas() {
        SharedPreferences prefs = getSharedPreferences(
                ConfiguracoesActivity.PREFS_NAME, MODE_PRIVATE);

        int novoTipo = prefs.getInt(ConfiguracoesActivity.KEY_TIPO_BINGO, 75);
        String modo = prefs.getString(ConfiguracoesActivity.KEY_MODO, "normal");
        int novoIntervalo = prefs.getInt(ConfiguracoesActivity.KEY_INTERVALO, 5);
        boolean somNumeros = prefs.getBoolean(ConfiguracoesActivity.KEY_SOM_NUMEROS, true);

        manualAtivo = modo.equals("manual");
        autoSorteioAtivo = modo.equals("automatico");
        if (autoSorteioAtivo) autoSorteioPausado = false;
        intervaloSegundos = novoIntervalo;
        cbSomAtivo.setChecked(somNumeros);

        // Tipo de bingo mudou?
        if (novoTipo != tipoBingo) {
            tipoBingo = novoTipo;
            if (sorteador.getNumerosSorteados().isEmpty()) {
                sorteador.setTipoBingo(tipoBingo);
                sorteador.inicializarGrade();
            }
        }

        sorteador.setIntervaloSegundos(intervaloSegundos);

        // Estado dos botões
        if (autoSorteioAtivo) {
            sorteador.iniciarSorteioAutomatico();
            cronometro.iniciar();
        } else {
            sorteador.pausarSorteio();
            if (!manualAtivo) cronometro.parar();
        }

        atualizarTextoDosBotoes();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_CONFIG && resultCode == RESULT_OK) {
            carregarConfiguracoesSalvas();
        }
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
                Toast.makeText(this, "Número inválido ou já marcado!",
                        Toast.LENGTH_SHORT).show();
            }
        });

        builder.setNegativeButton("Cancelar", null);
        builder.show();
    }

    /**
     * Fala uma frase aleatória (se ativada) seguida do número (se TTS ativo).
     * Se ambos desativados, não faz nada.
     */
    public void falarNumero(int numero) {
        if (numero <= 0 || tts == null) return;

        boolean somNumeros = cbSomAtivo != null && cbSomAtivo.isChecked();
        boolean frasesAtivas = gerenciadorFrases != null
                && gerenciadorFrases.isFrasesAtivas();

        if (!somNumeros && !frasesAtivas) return;

        StringBuilder texto = new StringBuilder();

        if (frasesAtivas) {
            texto.append(gerenciadorFrases.getFraseAleatoria()).append(". ");
        }

        if (somNumeros) {
            texto.append("Número ").append(numero).append(".");
        }

        String falaFinal = texto.toString().trim();
        if (falaFinal.isEmpty()) return;

        tts.setSpeechRate(0.8f);

        AudioManager audioManager = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        if (audioManager != null) {
            int maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, maxVolume, 0);
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            tts.speak(falaFinal, TextToSpeech.QUEUE_FLUSH, null, "NUMERO_ID");
        } else {
            tts.speak(falaFinal, TextToSpeech.QUEUE_FLUSH, null);
        }
    }

    @SuppressLint("SetTextI18n")
    private void atualizarTextoDosBotoes() {
        if (manualAtivo) btnSortear.setText("Marcar");
        else if (autoSorteioAtivo) btnSortear.setText(
                autoSorteioPausado ? "Continuar" : "Pausar");
        else btnSortear.setText("Sortear");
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
            outState.putIntegerArrayList("numerosSorteados",
                    sorteador.getNumerosSorteados());
        }

        if (cronometro != null) {
            outState.putLong("tempoDecorrido", cronometro.getTempoDecorrido());
            outState.putBoolean("cronometroAtivo", cronometro.isAtivo());
        }
    }

    @Override
    protected void onDestroy() {
        if (sorteador != null) sorteador.pausarSorteio();
        if (cronometro != null) cronometro.parar();
        if (tts != null) {
            tts.stop();
            tts.shutdown();
        }
        super.onDestroy();
    }
}