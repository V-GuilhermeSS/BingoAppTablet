package com.vguilhermess.bingoapptablet;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.List;

public class ConfiguracoesActivity extends AppCompatActivity {

    public static final String PREFS_NAME = "bingo_config";
    public static final String KEY_TIPO_BINGO = "tipoBingo";
    public static final String KEY_MODO = "modo";
    public static final String KEY_INTERVALO = "intervalo";
    public static final String KEY_SOM_NUMEROS = "somNumeros";

    private RadioGroup rgTipoBingo, rgModoSorteio;
    private RadioButton rbBingo75, rbBingo90, rbManual, rbAutomatico, rbNormal;
    private LinearLayout llIntervalo, llFrases;
    private Spinner spinnerIntervalo;
    private CheckBox cbSomNumeros, cbFrasesAtivas, cbFraseFinalAtiva;
    private EditText etNovaFrase, etFraseFinal;
    private Button btnAdicionarFrase, btnSalvar, btnCancelar;
    private TextView tvFrasePadrao;

    private GerenciadorFrases gerenciadorFrases;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_configuracoes);

        gerenciadorFrases = new GerenciadorFrases(this);

        rgTipoBingo = findViewById(R.id.rgTipoBingo);
        rbBingo75 = findViewById(R.id.rbBingo75);
        rbBingo90 = findViewById(R.id.rbBingo90);
        rgModoSorteio = findViewById(R.id.rgModoSorteio);
        rbManual = findViewById(R.id.rbManual);
        rbAutomatico = findViewById(R.id.rbAutomatico);
        rbNormal = findViewById(R.id.rbNormal);
        llIntervalo = findViewById(R.id.llIntervalo);
        spinnerIntervalo = findViewById(R.id.spinnerIntervalo);
        cbSomNumeros = findViewById(R.id.cbSomNumeros);
        cbFrasesAtivas = findViewById(R.id.cbFrasesAtivas);
        llFrases = findViewById(R.id.llFrases);
        etNovaFrase = findViewById(R.id.etNovaFrase);
        btnAdicionarFrase = findViewById(R.id.btnAdicionarFrase);
        btnSalvar = findViewById(R.id.btnSalvar);
        btnCancelar = findViewById(R.id.btnCancelar);
        tvFrasePadrao = findViewById(R.id.tvFrasePadrao);
        cbFraseFinalAtiva = findViewById(R.id.cbFraseFinalAtiva);
        etFraseFinal = findViewById(R.id.etFraseFinal);

        Integer[] intervalos = {3, 5, 10, 15, 20};
        ArrayAdapter<Integer> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, intervalos);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerIntervalo.setAdapter(adapter);

        carregarConfiguracoes();
        atualizarVisibilidadeIntervalo();
        atualizarListaFrases();

        rgModoSorteio.setOnCheckedChangeListener((group, checkedId) ->
                atualizarVisibilidadeIntervalo());

        btnAdicionarFrase.setOnClickListener(v -> {
            String frase = etNovaFrase.getText().toString().trim();
            if (frase.isEmpty()) {
                Toast.makeText(this, "Digite uma frase antes de adicionar",
                        Toast.LENGTH_SHORT).show();
                return;
            }
            gerenciadorFrases.adicionarFrase(frase);
            etNovaFrase.setText("");
            atualizarListaFrases();
        });

        btnSalvar.setOnClickListener(v -> {
            salvarConfiguracoes();
            setResult(RESULT_OK);
            finish();
        });

        btnCancelar.setOnClickListener(v -> {
            setResult(RESULT_CANCELED);
            finish();
        });
    }

    private void carregarConfiguracoes() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);

        int tipo = prefs.getInt(KEY_TIPO_BINGO, 75);
        if (tipo == 75) rbBingo75.setChecked(true);
        else rbBingo90.setChecked(true);

        String modo = prefs.getString(KEY_MODO, "normal");
        switch (modo) {
            case "manual":      rbManual.setChecked(true); break;
            case "automatico":  rbAutomatico.setChecked(true); break;
            default:            rbNormal.setChecked(true); break;
        }

        int intervalo = prefs.getInt(KEY_INTERVALO, 5);
        Integer[] intervalos = {3, 5, 10, 15, 20};
        for (int i = 0; i < intervalos.length; i++) {
            if (intervalos[i] == intervalo) {
                spinnerIntervalo.setSelection(i);
                break;
            }
        }

        cbSomNumeros.setChecked(prefs.getBoolean(KEY_SOM_NUMEROS, true));
        cbFrasesAtivas.setChecked(gerenciadorFrases.isFrasesAtivas());

        // Frase final
        cbFraseFinalAtiva.setChecked(gerenciadorFrases.isFraseFinalAtiva());
        etFraseFinal.setText(gerenciadorFrases.getFraseFinal());
    }

    private void salvarConfiguracoes() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();

        editor.putInt(KEY_TIPO_BINGO, rbBingo75.isChecked() ? 75 : 90);

        String modo = "normal";
        if (rbManual.isChecked()) modo = "manual";
        else if (rbAutomatico.isChecked()) modo = "automatico";
        editor.putString(KEY_MODO, modo);

        editor.putInt(KEY_INTERVALO, (Integer) spinnerIntervalo.getSelectedItem());
        editor.putBoolean(KEY_SOM_NUMEROS, cbSomNumeros.isChecked());
        editor.apply();

        gerenciadorFrases.setFrasesAtivas(cbFrasesAtivas.isChecked());

        // Frase final
        gerenciadorFrases.setFraseFinalAtiva(cbFraseFinalAtiva.isChecked());
        gerenciadorFrases.setFraseFinal(etFraseFinal.getText().toString());
    }

    private void atualizarVisibilidadeIntervalo() {
        boolean automatico = rbAutomatico.isChecked();
        llIntervalo.setVisibility(automatico ? View.VISIBLE : View.GONE);
    }

    private void atualizarListaFrases() {
        llFrases.removeAllViews();
        List<String> frases = gerenciadorFrases.getFrases();

        if (frases.isEmpty()) {
            tvFrasePadrao.setVisibility(View.VISIBLE);
            return;
        }
        tvFrasePadrao.setVisibility(View.GONE);

        for (int i = 0; i < frases.size(); i++) {
            final int index = i;
            View item = getLayoutInflater().inflate(R.layout.item_frase, llFrases, false);
            TextView tvTexto = item.findViewById(R.id.tvFraseTexto);
            Button btnRemover = item.findViewById(R.id.btnRemoverFrase);

            tvTexto.setText(frases.get(i));
            btnRemover.setOnClickListener(v -> {
                gerenciadorFrases.removerFrase(index);
                atualizarListaFrases();
            });

            llFrases.addView(item);
        }
    }
}