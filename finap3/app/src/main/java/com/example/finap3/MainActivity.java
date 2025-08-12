package com.example.finap3;

import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.zxing.integration.android.IntentIntegrator;
import com.google.zxing.integration.android.IntentResult;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {
    Button btn;
    TextView txt1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        copiarBaseDatosSiNoExiste();

        // ✅ Inicializar aquí correctamente
        btn = findViewById(R.id.button);
        txt1 = findViewById(R.id.textView);

        // Listener visual (estético)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Listener del botón
        btn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                IntentIntegrator integrator = new IntentIntegrator(MainActivity.this);
                integrator.setDesiredBarcodeFormats(IntentIntegrator.ALL_CODE_TYPES);
                integrator.setPrompt("Lector QR");
                integrator.setCameraId(0);
                integrator.setBeepEnabled(true);
                integrator.setBarcodeImageEnabled(true);
                integrator.initiateScan();
            }
        });
    }
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        IntentResult result = IntentIntegrator.parseActivityResult(requestCode, resultCode, data);
        if (result != null) {
            if (result.getContents() == null) {
                Toast.makeText(this, "Cancelado", Toast.LENGTH_LONG).show();
            } else {
                mostrarEstadoSala(result.getContents()); // ← Evalúa y muestra el estado
            }
        } else {
            super.onActivityResult(requestCode, resultCode, data);
        }
    }
    private void copiarBaseDatosSiNoExiste() {
        File dbFile = getDatabasePath("horario_con_mensaje.db");
        if (!dbFile.exists()) {
            dbFile.getParentFile().mkdirs();
            try {
                InputStream inputStream = getAssets().open("horario_con_mensaje.db");
                FileOutputStream outputStream = new FileOutputStream(dbFile);
                byte[] buffer = new byte[1024];
                int length;
                while ((length = inputStream.read(buffer)) > 0) {
                    outputStream.write(buffer, 0, length);
                }
                outputStream.flush();
                outputStream.close();
                inputStream.close();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    private void mostrarEstadoSala(String sala) {
        String diaSemana = new SimpleDateFormat("EEEE", new Locale("es", "MX")).format(new Date());
        String horaActual = new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date());
        String fecha = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());

        try {
            SQLiteDatabase db = openOrCreateDatabase(getDatabasePath("horario_con_mensaje.db").getPath(), MODE_PRIVATE, null);
            Cursor cursor = db.rawQuery(
                    "SELECT materia, profesor, grupo FROM horarios " +
                            "WHERE sala = ? AND dia = ? AND ? BETWEEN substr(hora,1,5) AND substr(hora,7,5)",
                    new String[]{sala, diaSemana, horaActual}
            );


            String mensaje;
            if (cursor.moveToFirst()) {
                String materia = cursor.getString(0);
                String profesor = cursor.getString(1);
                String grupo = cursor.getString(2);
                mensaje = "📅 " + fecha + " 🕒 " + horaActual +
                        "\n❌ La sala está ocupada con:\n📘 " + materia +
                        "\n👨‍🏫 " + profesor + "\n👥 Grupo " + grupo;
            } else {
                mensaje = "📅 " + fecha + " 🕒 " + horaActual +
                        "\n✅ La sala está libre, puedes ingresar.";
            }

            txt1.setText(mensaje);
            cursor.close();
            db.close();
        } catch (Exception e) {
            txt1.setText("❌ Error al consultar la base de datos.");
            e.printStackTrace();
        }
    }

    private String capitalizar(String texto) {
        return texto.substring(0, 1).toUpperCase() + texto.substring(1).toLowerCase();
    }

}