package com.example.appbclassificacao;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    // Extras recebidos do App A
    private static final String EXTRA_PROXIMIDADE  = "proximidade";
    private static final String EXTRA_LUMINOSIDADE = "luminosidade";

    // Extras devolvidos ao App A
    private static final String EXTRA_CLASS_LUZ    = "classificacao_luz";
    private static final String EXTRA_CLASS_PROX   = "classificacao_proximidade";

    // Limiar de luminosidade: abaixo → baixa (ligar lanterna)
    private static final float LIMIAR_LUZ  = 20.0f;  // lux

    // Limiar de proximidade: acima → distante (ligar motor)
    private static final float LIMIAR_PROX = 3.0f;   // cm

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        TextView tvProximidade  = findViewById(R.id.tvProximidade);
        TextView tvLuminosidade = findViewById(R.id.tvLuminosidade);
        Button   btnDevolver    = findViewById(R.id.btnDevolver);

        // Recupera os valores enviados pelo App A
        final float proximidade  = getIntent().getFloatExtra(EXTRA_PROXIMIDADE,  0f);
        final float luminosidade = getIntent().getFloatExtra(EXTRA_LUMINOSIDADE, 0f);

        // Exibe os valores recebidos na tela
        tvProximidade.setText("Proximidade: " + proximidade + " cm");
        tvLuminosidade.setText("Luminosidade: " + luminosidade + " lx");

        // Ao clicar, classifica os valores e devolve a resposta ao App A
        btnDevolver.setOnClickListener(v -> {

            // Classificação de luminosidade
            String classLuz = (luminosidade < LIMIAR_LUZ) ? "baixa" : "alta";

            // Classificação de proximidade
            String classProx = (proximidade > LIMIAR_PROX) ? "distante" : "proximo";

            // Monta o resultado e devolve ao App A
            Intent resultado = new Intent();
            resultado.putExtra(EXTRA_CLASS_LUZ,  classLuz);
            resultado.putExtra(EXTRA_CLASS_PROX, classProx);
            setResult(RESULT_OK, resultado);
            finish();
        });
    }
}
