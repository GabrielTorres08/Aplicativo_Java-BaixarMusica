package com.example.baixarmsicas;

import android.content.ContentValues;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.chaquo.python.PyObject;
import com.chaquo.python.Python;
import com.chaquo.python.android.AndroidPlatform;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.OutputStream;

public class MainActivity extends AppCompatActivity {

    private TextView txtResultado;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        txtResultado = findViewById(R.id.txtResultado);
        Button btnExecutar = findViewById(R.id.btnExecutar);

        if (!Python.isStarted()) {
            Python.start(new AndroidPlatform(this));
        }

        btnExecutar.setOnClickListener(v -> {
            txtResultado.setText("Baixando áudio, por favor aguarde...");

            File pastaTemporaria = getCacheDir();
            String caminhoTemporario = pastaTemporaria.getAbsolutePath();

            new Thread(() -> {
                try {
                    Python py = Python.getInstance();
                    PyObject modulo = py.getModule("baixar_audio");

                    PyObject resultadoPython = modulo.callAttr(
                            "baixar",
                            "https://www.youtube.com/watch?v=3jkCwg4j6Xw",
                            caminhoTemporario
                    );

                    String nomeDoArquivo = resultadoPython.toString();

                    if (nomeDoArquivo.startsWith("ERRO_PYTHON:")) {
                        runOnUiThread(() -> txtResultado.setText(nomeDoArquivo));
                        return;
                    }

                    File arquivoOrigem = new File(pastaTemporaria, nomeDoArquivo);

                    // Prepara o registro no MediaStore do Android
                    ContentValues values = new ContentValues();
                    values.put(MediaStore.MediaColumns.DISPLAY_NAME, nomeDoArquivo);

                    // SOLUÇÃO: Usar um tipo de áudio genérico aceito universalmente pelo sistema
                    values.put(MediaStore.MediaColumns.MIME_TYPE, "audio/*");

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        values.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_MUSIC);
                    }

                    Uri uriDestino = getContentResolver().insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values);

                    if (uriDestino != null) {
                        try (InputStream in = new FileInputStream(arquivoOrigem);
                             OutputStream out = getContentResolver().openOutputStream(uriDestino)) {

                            byte[] buffer = new byte[4096];
                            int length;
                            while ((length = in.read(buffer)) > 0) {
                                out.write(buffer, 0, length);
                            }
                        }

                        arquivoOrigem.delete();

                        runOnUiThread(() -> txtResultado.setText("Sucesso! Salvo na pasta pública Músicas:\n" + nomeDoArquivo));
                    } else {
                        runOnUiThread(() -> txtResultado.setText("Erro ao criar registro de mídia no Android."));
                    }

                } catch (Exception e) {
                    runOnUiThread(() -> txtResultado.setText("Erro ao salvar mídia: " + e.getMessage()));
                }
            }).start();
        });
    }
}
