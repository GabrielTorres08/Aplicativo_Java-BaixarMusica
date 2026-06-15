package com.example.baixarmsicas;

import android.annotation.SuppressLint;
import android.content.ContentValues;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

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
    private EditText edt_url;

    @SuppressLint("MissingInflatedId")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        edt_url = findViewById(R.id.edt_url);
        txtResultado = findViewById(R.id.txtResultado);
        Button btnExecutar = findViewById(R.id.btnExecutar);

        // Inicializa o Python
        if (!Python.isStarted()) {
            Python.start(new AndroidPlatform(this));
        }

        btnExecutar.setOnClickListener(v -> {

            String url = edt_url.getText().toString().trim();

            if (url.isEmpty()) {
                Toast.makeText(
                        MainActivity.this,
                        "O campo da URL está vazio",
                        Toast.LENGTH_SHORT
                ).show();
                return;
            }

            txtResultado.setText("Baixando áudio, por favor aguarde...");

            File pastaTemporaria = getCacheDir();
            String caminhoTemporario = pastaTemporaria.getAbsolutePath();

            new Thread(() -> {

                try {

                    Python py = Python.getInstance();
                    PyObject modulo = py.getModule("baixar_audio");

                    PyObject resultadoPython = modulo.callAttr(
                            "baixar",
                            url,
                            caminhoTemporario
                    );

                    String nomeDoArquivo = resultadoPython.toString();

                    Log.d("PYTHON", "Retorno: " + nomeDoArquivo);

                    if (nomeDoArquivo.startsWith("ERRO_PYTHON:")) {

                        runOnUiThread(() ->
                                txtResultado.setText(nomeDoArquivo)
                        );

                        return;
                    }

                    File arquivoOrigem =
                            new File(pastaTemporaria, nomeDoArquivo);

                    Log.d("ARQUIVO",
                            arquivoOrigem.getAbsolutePath());

                    if (!arquivoOrigem.exists()) {

                        runOnUiThread(() ->
                                txtResultado.setText(
                                        "Arquivo não encontrado:\n"
                                                + nomeDoArquivo
                                )
                        );

                        return;
                    }

                    ContentValues values = new ContentValues();
                    values.put(
                            MediaStore.MediaColumns.DISPLAY_NAME,
                            nomeDoArquivo
                    );

                    values.put(
                            MediaStore.MediaColumns.MIME_TYPE,
                            "audio/mpeg"
                    );

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {

                        values.put(
                                MediaStore.MediaColumns.RELATIVE_PATH,
                                Environment.DIRECTORY_MUSIC
                        );
                    }

                    Uri uriDestino =
                            getContentResolver().insert(
                                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                                    values
                            );

                    if (uriDestino == null) {

                        runOnUiThread(() ->
                                txtResultado.setText(
                                        "Erro ao criar arquivo de destino."
                                )
                        );

                        return;
                    }

                    try (
                            InputStream in =
                                    new FileInputStream(arquivoOrigem);

                            OutputStream out =
                                    getContentResolver()
                                            .openOutputStream(uriDestino)
                    ) {

                        if (out == null) {
                            throw new Exception(
                                    "Não foi possível abrir o destino."
                            );
                        }

                        byte[] buffer = new byte[4096];
                        int length;

                        while ((length = in.read(buffer)) > 0) {
                            out.write(buffer, 0, length);
                        }

                        out.flush();
                    }

                    boolean apagado = arquivoOrigem.delete();

                    Log.d("ARQUIVO",
                            "Arquivo temporário apagado: " + apagado);

                    runOnUiThread(() ->
                            txtResultado.setText(
                                    "Sucesso!\n\nSalvo em:\nMúsicas/"
                                            + nomeDoArquivo
                            )
                    );

                } catch (Exception e) {

                    Log.e("ERRO", e.getMessage(), e);

                    runOnUiThread(() ->
                            txtResultado.setText(
                                    "Erro:\n" + e.getMessage()
                            )
                    );
                }

            }).start();
        });
    }
}