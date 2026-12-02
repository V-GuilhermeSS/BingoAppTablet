package com.vguilhermess.bingoapptablet;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.ContentObserver;
import android.media.AudioManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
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
    private static final long PAUSA_ENTRE_FRASE_E_NUMERO_MS = 400;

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

    // Controle de volume
    private AudioManager audioManager;
    private ContentObserver volumeObserver;
    private Handler volumeHandler;
    private Runnable toastVolumeRunnable;
    private int ultimoVolume = -1;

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

        // AudioManager + listener de volume
        audioManager = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        configurarListenerVolume();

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
            // Ao girar a tela, retoma o estado em que estava
            long tempoDecorrido = savedInstanceState.getLong("tempoDecorrido", 0);
            cronometro.setTempoDecorrido(tempoDecorrido);
            boolean cronometroAtivo = savedInstanceState.getBoolean("cronometroAtivo", false);
            if (cronometroAtivo) cronometro.iniciar();

            if (autoSorteioAtivo && !autoSorteioPausado) {
                sorteador.iniciarSorteioAutomatico();
                cronometro.iniciar();
            }
        } else {
            // ✅ Primeira execução: aplica a configuração SEM iniciar o jogo
            carregarConfiguracoesSalvas(false);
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
                        // Continuar
                        cronometro.iniciar();
                        autoSorteioPausado = false;
                        btnSortear.setText(R.string.pausar);
                        sorteador.iniciarSorteioAutomatico();
                    } else {
                        // Pausar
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

                            sorteador.pausarSorteio();
                            sorteador.resetar();
                            cronometro.parar();
                            cronometro.resetar();
                            sorteador.inicializarGrade();

                            if (gerenciadorFrases != null) {
                                gerenciadorFrases.limparHistorico();
                            }

                            atualizarTextoDosBotoes();
                        })
                        .setNegativeButton("Cancelar", null)
                        .show();
            }
        });

        btnConfig.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                Intent intent = new Intent(MainActivity.this, ConfiguracoesActivity.class);
                startActivityForResult(intent, REQUEST_CONFIG);
            }
        });
    }

    /**
     * Registra um ContentObserver que observa mudanças no volume do sistema.
     * Funciona em API 19+ (ao contrário do OnVolumeChangedListener, que exige API 26+).
     */
    private void configurarListenerVolume() {
        if (audioManager == null) return;

        volumeHandler = new Handler(Looper.getMainLooper());
        ultimoVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC);

        volumeObserver = new ContentObserver(volumeHandler) {
            @Override
            public void onChange(boolean selfChange) {
                super.onChange(selfChange);

                int volumeAtual = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC);
                if (volumeAtual == ultimoVolume) return;
                ultimoVolume = volumeAtual;

                int max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
                int percent = max > 0 ? (int) ((volumeAtual * 100f) / max) : 0;

                if (toastVolumeRunnable != null) {
                    volumeHandler.removeCallbacks(toastVolumeRunnable);
                }

                toastVolumeRunnable = new Runnable() {
                    @Override
                    public void run() {
                        Toast.makeText(MainActivity.this,
                                "Volume de mídia: " + percent + "%",
                                Toast.LENGTH_SHORT).show();
                    }
                };
                volumeHandler.postDelayed(toastVolumeRunnable, 100);
            }
        };

        getContentResolver().registerContentObserver(
                android.provider.Settings.System.CONTENT_URI,
                true,
                volumeObserver
        );
    }

    private void removerListenerVolume() {
        if (volumeObserver != null) {
            try {
                getContentResolver().unregisterContentObserver(volumeObserver);
            } catch (Exception ignored) { }
        }
        if (volumeHandler != null && toastVolumeRunnable != null) {
            volumeHandler.removeCallbacks(toastVolumeRunnable);
        }
    }

    /**
     * Aplica a configuração salva. NÃO inicia sorteio nem cronômetro.
     *
     * @param iniciarSeAutomatico Se true, inicia o sorteio automático quando o modo salvo é "automatico".
     *                            Use false no onCreate e true no onActivityResult (se quiser).
     */
    private void carregarConfiguracoesSalvas(boolean iniciarSeAutomatico) {
        SharedPreferences prefs = getSharedPreferences(
                ConfiguracoesActivity.PREFS_NAME, MODE_PRIVATE);

        int novoTipo = prefs.getInt(ConfiguracoesActivity.KEY_TIPO_BINGO, 75);
        String modo = prefs.getString(ConfiguracoesActivity.KEY_MODO, "normal");
        int novoIntervalo = prefs.getInt(ConfiguracoesActivity.KEY_INTERVALO, 5);
        boolean somNumeros = prefs.getBoolean(ConfiguracoesActivity.KEY_SOM_NUMEROS, true);

        manualAtivo = modo.equals("manual");
        autoSorteioAtivo = modo.equals("automatico");
        autoSorteioPausado = false;
        intervaloSegundos = novoIntervalo;
        cbSomAtivo.setChecked(somNumeros);

        if (novoTipo != tipoBingo) {
            tipoBingo = novoTipo;
            if (sorteador.getNumerosSorteados().isEmpty()) {
                sorteador.setTipoBingo(tipoBingo);
                sorteador.inicializarGrade();
            }
        }

        sorteador.setIntervaloSegundos(intervaloSegundos);

        // Garante que nada está rodando após aplicar config
        sorteador.pausarSorteio();
        cronometro.parar();

        if (iniciarSeAutomatico && autoSorteioAtivo) {
            sorteador.iniciarSorteioAutomatico();
            cronometro.iniciar();
        }

        atualizarTextoDosBotoes();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_CONFIG && resultCode == RESULT_OK) {
            // Ao voltar da tela de config, aplica sem iniciar automaticamente.
            // O usuário clica em "Sortear/Pausar/Continuar" quando quiser.
            carregarConfiguracoesSalvas(false);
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
     * Fala frase (se ativa) e/ou número (se TTS ativo), com pausa entre eles.
     * Usa o volume natural do STREAM_MUSIC (ajustável pelos botões físicos).
     */
    public void falarNumero(int numero) {
        if (numero <= 0 || tts == null) return;

        boolean somNumeros = cbSomAtivo != null && cbSomAtivo.isChecked();
        boolean frasesAtivas = gerenciadorFrases != null
                && gerenciadorFrases.isFrasesAtivas();

        if (!somNumeros && !frasesAtivas) return;

        tts.setSpeechRate(0.8f);

        // Caso 1: frase + número (com pausa)
        if (frasesAtivas && somNumeros) {
            final String frase = gerenciadorFrases.getFraseAleatoria();
            final String textoNumero = "Número " + numero + ".";

            tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                @Override
                public void onStart(String utteranceId) { /* nada */ }

                @Override
                public void onDone(String utteranceId) {
                    if ("FRASE_ID".equals(utteranceId)) {
                        new Handler(Looper.getMainLooper()).postDelayed(
                                new Runnable() {
                                    @Override
                                    public void run() {
                                        falarTexto(textoNumero, "NUMERO_ID");
                                    }
                                }, PAUSA_ENTRE_FRASE_E_NUMERO_MS);
                    }
                }

                @Override
                public void onError(String utteranceId) {
                    if ("FRASE_ID".equals(utteranceId)) {
                        falarTexto(textoNumero, "NUMERO_ID");
                    }
                }
            });

            falarTexto(frase + ".", "FRASE_ID");
            return;
        }

        // Caso 2: só frase
        if (frasesAtivas) {
            String frase = gerenciadorFrases.getFraseAleatoria() + ".";
            tts.setOnUtteranceProgressListener(null);
            falarTexto(frase, "FRASE_ID");
            return;
        }

        // Caso 3: só número
        tts.setOnUtteranceProgressListener(null);
        falarTexto("Número " + numero + ".", "NUMERO_ID");
    }

    private void falarTexto(String texto, String utteranceId) {
        if (tts == null || texto == null || texto.isEmpty()) return;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            tts.speak(texto, TextToSpeech.QUEUE_FLUSH, null, utteranceId);
        } else {
            java.util.HashMap<String, String> params = new java.util.HashMap<>();
            params.put(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, utteranceId);
            tts.speak(texto, TextToSpeech.QUEUE_FLUSH, params);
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
        removerListenerVolume();
        if (tts != null) {
            tts.stop();
            tts.shutdown();
        }
        super.onDestroy();
    }
}