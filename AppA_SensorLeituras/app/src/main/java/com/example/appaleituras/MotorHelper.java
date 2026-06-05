package com.example.appaleituras;

import android.content.Context;
import android.os.Vibrator;

public class MotorHelper {

    private final Context ctx;

    public MotorHelper(Context ctx) {
        this.ctx = ctx;
    }

    public void iniciarVibracao() {
        Vibrator v = (Vibrator) ctx.getSystemService(Context.VIBRATOR_SERVICE);
        if (v != null && v.hasVibrator()) {
            // padrão: {delay, vibra, pausa} em ms
            // sem atraso inicial, vibra 500 ms, pausa 500 ms, repete indefinidamente
            long[] pattern = {0, 500, 500};
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                android.media.AudioAttributes audioAttributes = new android.media.AudioAttributes.Builder()
                        .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .setUsage(android.media.AudioAttributes.USAGE_ALARM)
                        .build();
                v.vibrate(android.os.VibrationEffect.createWaveform(pattern, 0), audioAttributes);
            } else {
                v.vibrate(pattern, 0); // 0 = repetir a partir do índice 0
            }
        }
    }

    public void pararVibracao() {
        Vibrator v = (Vibrator) ctx.getSystemService(Context.VIBRATOR_SERVICE);
        if (v != null) {
            v.cancel();
        }
    }
}
