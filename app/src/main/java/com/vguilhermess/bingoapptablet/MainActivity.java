package com.vguilhermess.bingoapptablet;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.graphics.Color;
import android.os.Bundle;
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

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;

import java.util.ArrayList;

public class MainActivity extends AppCompatActivity {

    private Button btnSortear;

    private int tipoBingo = 75;
    private boolean manualAtivo = false;
    private boolean autoSorteioAtivo = false;
    private boolean autoSorteioPausado = false;
    private int intervaloSegundos = 2;

    private Sorteador sorteador;
    private Cronometro cronometro;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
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

        configurarBolinhasTexto(lastNumberText);
        configurarBolinhasTexto(previousNumberText);



        if (savedInstanceState != null) {
            tipoBingo = savedInstanceState.getInt("tipoBingo", 75);
            manualAtivo = savedInstanceState.getBoolean("manualAtivo", false);
            autoSorteioAtivo = savedInstanceState.getBoolean("autoSorteioAtivo", false);
            autoSorteioPausado = savedInstanceState.getBoolean("autoSorteioPausado", false);
            intervaloSegundos = savedInstanceState.getInt("intervaloSegundos", 2);
        }

        cronometro = new Cronometro(tempoSorteioText);
        sorteador = new Sorteador(tipoBingo, numberGrid, lastNumberText, previousNumberText, contadorBolasText, this);
        sorteador.setIntervaloSegundos(intervaloSegundos); // ✅ Mantém o intervalo após rotação
        sorteador.inicializarGrade();

        if (savedInstanceState != null) {
            ArrayList<Integer> numerosSorteados = savedInstanceState.getIntegerArrayList("numerosSorteados");
            long tempoDecorrido = savedInstanceState.getLong("tempoDecorrido", 0);

            if (numerosSorteados != null && !numerosSorteados.isEmpty()) {
                for (int num : numerosSorteados) {
                    sorteador.marcarNumeroManual(num);
                }
            }

            cronometro.setTempoDecorrido(tempoDecorrido);
            boolean cronometroAtivo = savedInstanceState.getBoolean("cronometroAtivo", false);
            if (cronometroAtivo) {
                cronometro.iniciar();
            }


            if (autoSorteioAtivo && !autoSorteioPausado) {
                sorteador.iniciarSorteioAutomatico();
                cronometro.iniciar();
            }

            atualizarTextoDosBotoes();
        }



        btnSortear.setOnClickListener(view -> {
            if (manualAtivo) {
                cronometro.iniciar();
                mostrarDialogoManual();
            } else if (autoSorteioAtivo) {
                if (autoSorteioPausado) {
                    cronometro.iniciar();
                    autoSorteioPausado = false;
                    btnSortear.setText(R.string.pause);
                    sorteador.iniciarSorteioAutomatico();
                } else {
                    autoSorteioPausado = true;
                    cronometro.parar();
                    btnSortear.setText(R.string.continuar);
                    sorteador.pausarSorteio();
                }
            } else {
                sorteador.sortearNumeroUnico();
                cronometro.iniciar();
            }
        });

        btnReset.setOnClickListener(view -> new AlertDialog.Builder(MainActivity.this)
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
                .show());

        btnConfig.setOnClickListener(view -> mostrarDialogoConfiguracao());

        atualizarTextoDosBotoes();
    }

    private void configurarBolinhasTexto(TextView tv) {
        tv.setBackgroundResource(R.drawable.circle_highlight);
        tv.setTextColor(Color.BLACK);
        tv.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 54);
        tv.setGravity(Gravity.CENTER);

        int padding = (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, 16, getResources().getDisplayMetrics());
        tv.setPadding(padding, padding, padding, padding);

        int tamanho = (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, 100, getResources().getDisplayMetrics()); // 🔹 ajuste conforme desejar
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
            if (!sucesso) {
                Toast.makeText(this, "Número inválido ou já marcado!", Toast.LENGTH_SHORT).show();
            }
        });

        builder.setNegativeButton("Cancelar", null);
        builder.show();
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

        Spinner spinnerIntervalo = criarSpinnerIntervalo(intervaloSegundos);
        layout.addView(spinnerIntervalo);

        builder.setView(layout);

        builder.setPositiveButton("OK", (dialog, which) -> {
            int novoTipo = spinnerTipo.getSelectedItemPosition() == 0 ? 75 : 90;
            boolean tipoAlterado = (tipoBingo != novoTipo);

            boolean novoManual = cbManual.isChecked();
            boolean novoAuto = cbAuto.isChecked();
            int novoIntervalo = (Integer) spinnerIntervalo.getSelectedItem();

            // Atualizar flags
            boolean mudouIntervalo = (intervaloSegundos != novoIntervalo);

            tipoBingo = novoTipo;
            manualAtivo = novoManual;
            autoSorteioAtivo = novoAuto;
            autoSorteioPausado = false;
            intervaloSegundos = novoIntervalo;

            // Atualiza apenas o que precisa
            if (tipoAlterado) {
                sorteador.setTipoBingo(tipoBingo);
                sorteador.resetar();
                cronometro.resetar();
                sorteador.inicializarGrade();

                Toast.makeText(this, "Novo tipo de bingo selecionado!", Toast.LENGTH_SHORT).show();
            }

            // ✅ Ajusta o intervalo durante o jogo sem resetar
            if (mudouIntervalo) {
                sorteador.setIntervaloSegundos(intervaloSegundos);
                Toast.makeText(this, "Intervalo atualizado para " + intervaloSegundos + "s", Toast.LENGTH_SHORT).show();
            }

            // Inicia sorteio automático se estiver ativo
            if (autoSorteioAtivo && !tipoAlterado) {
                sorteador.iniciarSorteioAutomatico();
                cronometro.iniciar();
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
        Integer[] intervalos = {1, 2, 3, 5, 10, 20};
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
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt("tipoBingo", tipoBingo);
        outState.putBoolean("manualAtivo", manualAtivo);
        outState.putBoolean("autoSorteioAtivo", autoSorteioAtivo);
        outState.putBoolean("autoSorteioPausado", autoSorteioPausado);
        outState.putInt("intervaloSegundos", intervaloSegundos);

        // 🔹 Salvar o estado do sorteio
        if (sorteador != null) {
            outState.putIntegerArrayList("numerosSorteados", sorteador.getNumerosSorteados());
        }

        if (cronometro != null) {
            outState.putLong("tempoDecorrido", cronometro.getTempoDecorrido());
            outState.putBoolean("cronometroAtivo", cronometro.isAtivo());
        }
    }

}