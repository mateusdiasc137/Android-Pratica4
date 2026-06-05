package com.example.appaleituras;

import android.Manifest;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import android.view.View;

public class MainActivity extends AppCompatActivity implements SensorEventListener {

    public static final String ACTION_CLASSIFICAR =
            "com.example.appaleituras.ACTION_CLASSIFICAR";

    // Chaves dos extras enviados ao App B
    public static final String EXTRA_PROXIMIDADE  = "proximidade";
    public static final String EXTRA_LUMINOSIDADE = "luminosidade";

    // Chaves dos extras recebidos do App B
    public static final String EXTRA_CLASS_LUZ    = "classificacao_luz";
    public static final String EXTRA_CLASS_PROX   = "classificacao_proximidade";

    private static final int REQUEST_CAMERA = 1;

    // Sensores
    private SensorManager sensorManager;
    private Sensor sensorProximidade;
    private Sensor sensorLuminosidade;

    // Últimas leituras capturadas
    private float valorProximidade  = 0f;
    private float valorLuminosidade = 0f;

    // Views
    private SwitchCompat switchLanterna;
    private SwitchCompat switchVibracao;
    private TextView     tvProximidade;
    private TextView     tvLuminosidade;

    // Helpers de hardware
    private LanternaHelper lanternaHelper;
    private MotorHelper    motorHelper;

    // Launcher para receber resultado do App B
    private ActivityResultLauncher<Intent> classificacaoLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Vincula as views
        switchLanterna  = findViewById(R.id.switchLanterna);
        switchVibracao  = findViewById(R.id.switchVibracao);
        tvProximidade   = findViewById(R.id.tvProximidade);
        tvLuminosidade  = findViewById(R.id.tvLuminosidade);
        Button btnClassificar = findViewById(R.id.btnClassificar);

        // Switches NÃO são clicáveis pelo usuário — controlados apenas pela Activity
        switchLanterna.setOnTouchListener((v, event) -> true);
        switchVibracao.setOnTouchListener((v, event) -> true);

        // Inicializa os helpers de hardware
        lanternaHelper = new LanternaHelper(this);
        motorHelper    = new MotorHelper(this);

        // Configura os sensores
        sensorManager     = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        sensorProximidade  = sensorManager.getDefaultSensor(Sensor.TYPE_PROXIMITY);
        sensorLuminosidade = sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT);

        if (sensorProximidade == null) {
            tvProximidade.setText("Sensor de proximidade não disponível");
        }
        if (sensorLuminosidade == null) {
            tvLuminosidade.setText("Sensor de luminosidade não disponível");
        }

        // Restaura o estado salvo caso a activity tenha sido recriada
        if (savedInstanceState != null) {
            boolean lanternaState = savedInstanceState.getBoolean("switchLanternaState", false);
            boolean vibracaoState = savedInstanceState.getBoolean("switchVibracaoState", false);
            switchLanterna.setChecked(lanternaState);
            switchVibracao.setChecked(vibracaoState);
        }

        // Solicita permissão de câmera em tempo de execução
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.CAMERA}, REQUEST_CAMERA);
        }

        // Registra o launcher para aguardar a resposta do App B
        classificacaoLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == Activity.RESULT_OK
                            && result.getData() != null) {

                        String classLuz  = result.getData().getStringExtra(EXTRA_CLASS_LUZ);
                        String classProx = result.getData().getStringExtra(EXTRA_CLASS_PROX);

                        // ---- Controle da Lanterna ----
                        if ("baixa".equals(classLuz)) {
                            lanternaHelper.ligar();
                            switchLanterna.setChecked(true);
                        } else {
                            lanternaHelper.desligar();
                            switchLanterna.setChecked(false);
                        }

                        // ---- Controle do Motor de Vibração ----
                        if ("distante".equals(classProx)) {
                            motorHelper.iniciarVibracao();
                            switchVibracao.setChecked(true);
                        } else {
                            motorHelper.pararVibracao();
                            switchVibracao.setChecked(false);
                        }
                    }
                }
        );

        // Envia os dados dos sensores ao App B via Intent implícita
        btnClassificar.setOnClickListener(v -> {
            Intent intent = new Intent(ACTION_CLASSIFICAR);
            intent.putExtra(EXTRA_PROXIMIDADE,  valorProximidade);
            intent.putExtra(EXTRA_LUMINOSIDADE, valorLuminosidade);
            try {
                classificacaoLauncher.launch(intent);
            } catch (ActivityNotFoundException e) {
                Toast.makeText(this,
                        "App B não encontrado. Instale o App de Classificação primeiro.",
                        Toast.LENGTH_LONG).show();
            }
        });
    }

    // ---------- Ciclo de vida dos sensores ----------

    @Override
    protected void onResume() {
        super.onResume();
        if (sensorProximidade != null)
            sensorManager.registerListener(this, sensorProximidade,
                    SensorManager.SENSOR_DELAY_NORMAL);
        if (sensorLuminosidade != null)
            sensorManager.registerListener(this, sensorLuminosidade,
                    SensorManager.SENSOR_DELAY_NORMAL);
    }

    @Override
    protected void onPause() {
        super.onPause();
        sensorManager.unregisterListener(this);
    }

    // Ao fechar o app desliga camera e vibração
    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (isFinishing()) {
            lanternaHelper.desligar();
            motorHelper.pararVibracao();
        }
    }

    // ---------- Callbacks dos sensores ----------

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event.sensor.getType() == Sensor.TYPE_PROXIMITY) {
            valorProximidade = event.values[0];
            tvProximidade.setText("Proximidade: " + valorProximidade + " cm");
        } else if (event.sensor.getType() == Sensor.TYPE_LIGHT) {
            valorLuminosidade = event.values[0];
            tvLuminosidade.setText("Luminosidade: " + valorLuminosidade + " lx");
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        // Não utilizado nesta atividade
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean("switchLanternaState", switchLanterna.isChecked());
        outState.putBoolean("switchVibracaoState", switchVibracao.isChecked());
    }
}
