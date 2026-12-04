package com.example.ejercicio1;

import android.content.ContentValues;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.textfield.TextInputEditText;

import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class M1CotizadorActivity extends AppCompatActivity {

    Button tabManual, tabIA, btnCotizarIA;
    LinearLayout panelManual, panelIA, panelCargando;

    Spinner spnMaterial;
    TextInputEditText txtCantidad;
    RadioGroup rgUnidad;
    RadioButton rbKilos, rbUnidades;
    SeekBar seekMerma;
    TextView txtMermaLabel, txtRutaFoto, txtEstadoIA;
    TextView txtNumero, txtValorDinero, txtPuntos, txtResumenAmigable;
    ImageView imgPreview;
    MaterialCardView cardResultado;
    BottomNavigationView bottomNav;

    String usuarioActivo = "usuario1";
    int porcentajeMerma = 80;
    String imgUriTexto = "";
    Bitmap bitmapActual = null;
    long ultimaCotizacionId = -1;
    double ultimoValorRecomendado = 0.0;

    String[] materialesNombres = {
            "Plastico PET ($0.35/kg)",
            "Carton ($0.15/kg)",
            "Papel ($0.20/kg)",
            "Vidrio ($0.10/kg)",
            "Cobre ($6.40/kg)",
            "Aluminio ($1.25/kg)",
            "Acero / Hierro ($0.21/kg)",
            "Mixto / RAEE ($0.52/kg)"
    };
    String[] materialesCodigos = {
            "plastico_pet", "carton", "papel", "vidrio",
            "cobre", "aluminio", "acero_hierro", "mixto_raee"
    };
    double[] preciosKg = {0.35, 0.15, 0.20, 0.10, 6.40, 1.25, 0.21, 0.52};
    int[] puntosPorKg = {15, 10, 10, 8, 40, 25, 12, 20};

    // Esto lo investigue aparte para abrir la camara del telefono sin tener que configurar FileProvider
    ActivityResultLauncher<Void> lanzarCamara = registerForActivityResult(
            new ActivityResultContracts.TakePicturePreview(),
            bitmap -> {
                if (bitmap != null) {
                    bitmapActual = bitmap;
                    imgPreview.setPadding(0, 0, 0, 0);
                    imgPreview.setScaleType(ImageView.ScaleType.CENTER_CROP);
                    imgPreview.setImageBitmap(bitmap);
                    imgUriTexto = guardarFotoEnMemoria(bitmap);
                    txtRutaFoto.setText("Foto lista para analizar");
                }
            }
    );

    // Esto lo investigue aparte para abrir la galeria y elegir una foto del telefono
    ActivityResultLauncher<String> selectorFoto = registerForActivityResult(
            new ActivityResultContracts.GetContent(),
            uri -> {
                if (uri != null) {
                    try {
                        InputStream is = getContentResolver().openInputStream(uri);
                        Bitmap bmp = BitmapFactory.decodeStream(is);
                        if (is != null) is.close();

                        if (bmp != null) {
                            bitmapActual = bmp;
                            imgPreview.setPadding(0, 0, 0, 0);
                            imgPreview.setScaleType(ImageView.ScaleType.CENTER_CROP);
                            imgPreview.setImageBitmap(bmp);
                            imgUriTexto = uri.toString();
                            txtRutaFoto.setText("Imagen seleccionada de galeria");
                        }
                    } catch (Exception e) {
                        Toast.makeText(this, "No se pudo leer la foto", Toast.LENGTH_SHORT).show();
                    }
                }
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_m1_cotizador);

        usuarioActivo = M1RecycleanBD.obtenerUsuarioActivo(this);

        tabManual = findViewById(R.id.m1CotTabManual);
        tabIA = findViewById(R.id.m1CotTabIA);
        panelManual = findViewById(R.id.m1CotPanelManual);
        panelIA = findViewById(R.id.m1CotPanelIA);
        panelCargando = findViewById(R.id.m1CotPanelCargando);
        btnCotizarIA = findViewById(R.id.m1CotBtnCotizarIA);

        spnMaterial = findViewById(R.id.m1CotSpnMaterial);
        txtCantidad = findViewById(R.id.m1CotTxtCantidad);
        rgUnidad = findViewById(R.id.m1CotRgUnidad);
        rbKilos = findViewById(R.id.m1CotRbKilos);
        rbUnidades = findViewById(R.id.m1CotRbUnidades);
        seekMerma = findViewById(R.id.m1CotSeekMerma);
        txtMermaLabel = findViewById(R.id.m1CotTxtMermaLabel);
        txtRutaFoto = findViewById(R.id.m1CotTxtRutaFoto);
        txtEstadoIA = findViewById(R.id.m1CotTxtEstadoIA);
        imgPreview = findViewById(R.id.m1CotImgPreview);

        cardResultado = findViewById(R.id.m1CotCardResultado);
        txtNumero = findViewById(R.id.m1CotTxtNumero);
        txtValorDinero = findViewById(R.id.m1CotTxtValorDinero);
        txtPuntos = findViewById(R.id.m1CotTxtPuntos);
        txtResumenAmigable = findViewById(R.id.m1CotTxtResumenAmigable);

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, materialesNombres
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spnMaterial.setAdapter(adapter);

        seekMerma.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                porcentajeMerma = progress + 10;
                txtMermaLabel.setText(porcentajeMerma + "%");
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) { }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) { }
        });

        mostrarModoManual(null);

        bottomNav = findViewById(R.id.m1BottomNav);
        M1HubActivity.configurarBarraInferior(this, bottomNav, R.id.m1_nav_ordenes_activas);

        int idCotVer = getIntent().getIntExtra("ver_id_cotizacion", -1);
        if (idCotVer > 0) {
            cargarCotizacionGuardada(idCotVer);
        }
    }

    public void mostrarModoManual(View view) {
        panelManual.setVisibility(View.VISIBLE);
        panelIA.setVisibility(View.GONE);

        tabManual.setBackgroundTintList(ContextCompat.getColorStateList(this, R.color.m1_verde_primario));
        tabManual.setTextColor(ContextCompat.getColor(this, R.color.white));

        tabIA.setBackgroundTintList(ContextCompat.getColorStateList(this, R.color.m1_superficie_pastel));
        tabIA.setTextColor(ContextCompat.getColor(this, R.color.m1_verde_oscuro));
    }

    public void mostrarModoIA(View view) {
        panelManual.setVisibility(View.GONE);
        panelIA.setVisibility(View.VISIBLE);

        tabIA.setBackgroundTintList(ContextCompat.getColorStateList(this, R.color.m1_verde_primario));
        tabIA.setTextColor(ContextCompat.getColor(this, R.color.white));

        tabManual.setBackgroundTintList(ContextCompat.getColorStateList(this, R.color.m1_superficie_pastel));
        tabManual.setTextColor(ContextCompat.getColor(this, R.color.m1_verde_oscuro));
    }

    public void tomarFoto(View view) {
        lanzarCamara.launch(null);
    }

    public void seleccionarFoto(View view) {
        selectorFoto.launch("image/*");
    }

    // Guardo la foto de la camara en getExternalFilesDir como vimos en la clase 9
    private String guardarFotoEnMemoria(Bitmap bmp) {
        try {
            File carpeta = getExternalFilesDir(null);
            File archivo = new File(carpeta, "m1_foto_cot_" + System.currentTimeMillis() + ".jpg");
            FileOutputStream fos = new FileOutputStream(archivo);
            bmp.compress(Bitmap.CompressFormat.JPEG, 85, fos);
            fos.flush();
            fos.close();
            return archivo.getAbsolutePath();
        } catch (Exception e) {
            return "foto_camara_memoria";
        }
    }

    public void cotizarConIA(View view) {
        if (bitmapActual == null) {
            Toast.makeText(this, "Primero toma o elige una foto del material", Toast.LENGTH_SHORT).show();
            return;
        }

        String apiKey = M1GeminiCotizador.API_KEY.trim();
        if (apiKey.isEmpty() || "PEGA_AQUI_TU_API_KEY".equals(apiKey)) {
            Toast.makeText(this, "El servicio de cotizacion con IA no esta disponible ahora", Toast.LENGTH_SHORT).show();
            return;
        }

        panelCargando.setVisibility(View.VISIBLE);
        txtEstadoIA.setText("Analizando foto con Gemini...");
        btnCotizarIA.setEnabled(false);

        // Esto de Thread + runOnUiThread lo investigue aparte porque Android no deja hacer peticiones de red en la pantalla principal
        new Thread(() -> {
            try {
                M1GeminiCotizador.ResultadoIA res = M1GeminiCotizador.analizarFoto(bitmapActual, apiKey);

                runOnUiThread(() -> {
                    panelCargando.setVisibility(View.GONE);
                    btnCotizarIA.setEnabled(true);

                    if (!res.esValido || res.confianza < 0.45) {
                        String msg = !res.esValido
                                ? "No se pudo validar la foto: " + res.motivoRechazo
                                : "La foto salio poco clara (" + Math.round(res.confianza * 100) + "%). Intenta tomar otra mas nitida.";
                        new AlertDialog.Builder(this)
                                .setTitle("Intenta con otra foto")
                                .setMessage(msg)
                                .setPositiveButton("Entendido", null)
                                .show();
                        return;
                    }

                    int pos = 0;
                    for (int i = 0; i < materialesCodigos.length; i++) {
                        if (materialesCodigos[i].equals(res.materialPrincipal)) {
                            pos = i;
                            break;
                        }
                    }

                    String materialNombre = materialesNombres[pos];
                    double precioKg = preciosKg[pos];
                    int ptsKg = puntosPorKg[pos];

                    double valorRecomendado = Math.round((res.pesoEstimadoKg * precioKg * res.factorMerma) * 100.0) / 100.0;
                    int puntosEstimados = (int) Math.max(1, Math.round(res.pesoEstimadoKg * ptsKg * res.factorMerma));

                    String revisionNota = res.confianza < 0.70 ? "Sujeto a revision en sitio" : "Aprobado por IA";
                    String tramaCompleta = String.format(
                            Locale.US,
                            "{\"fuente\":\"Gemini (%s)\",\"estado\":\"%s\",\"confianza\":%.2f,\"objetos\":\"%s\",\"alertas\":\"%s\",\"material\":\"%s\",\"peso_kg\":%.2f,\"factor_merma\":%.2f,\"valor_recomendado\":%.2f,\"puntos\":%d}",
                            res.modeloUsado, revisionNota, res.confianza,
                            res.descripcionObjetos.replace("\"", "'"),
                            res.alertasSeguridad.replace("\"", "'"),
                            materialNombre, res.pesoEstimadoKg, res.factorMerma,
                            valorRecomendado, puntosEstimados
                    );

                    int pctConf = (int) Math.round(res.confianza * 100);
                    int pctMerma = (int) Math.round(res.factorMerma * 100);
                    String resumenUsuario = "Material: " + materialNombre +
                            String.format(Locale.US, "\nPeso estimado: %.2f kg (Pureza: %d%%)", res.pesoEstimadoKg, pctMerma) +
                            "\nDetectado: " + res.descripcionObjetos +
                            "\nAlertas de seguridad: " + res.alertasSeguridad +
                            (res.confianza < 0.70 ? "\nNota: Estimado sujeto a revision en sitio." : "");

                    guardarCotizacionEnBD(materialNombre, res.pesoEstimadoKg, "kg", res.factorMerma,
                            tramaCompleta, valorRecomendado, puntosEstimados,
                            "IA (" + pctConf + "%)", resumenUsuario);
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    panelCargando.setVisibility(View.GONE);
                    btnCotizarIA.setEnabled(true);
                    Toast.makeText(this, "Error al analizar con IA: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
            }
        }).start();
    }

    public void calcularYGuardar(View view) {
        String cantStr = txtCantidad.getText() != null ? txtCantidad.getText().toString().trim() : "";
        if (cantStr.isEmpty()) {
            Toast.makeText(this, "Ingresa la cantidad a cotizar", Toast.LENGTH_SHORT).show();
            return;
        }

        double cantidad;
        try {
            cantidad = Double.parseDouble(cantStr);
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Cantidad no valida", Toast.LENGTH_SHORT).show();
            return;
        }

        if (cantidad <= 0) {
            Toast.makeText(this, "La cantidad debe ser mayor a cero", Toast.LENGTH_SHORT).show();
            return;
        }

        int pos = spnMaterial.getSelectedItemPosition();
        String material = materialesNombres[pos];
        double precioKg = preciosKg[pos];
        int ptsKg = puntosPorKg[pos];

        boolean esUnidades = rbUnidades.isChecked();
        String unidad = esUnidades ? "unidades" : "kg";

        double pesoEfectivoKg = esUnidades ? (cantidad * 0.25) : cantidad;
        double factorMerma = porcentajeMerma / 100.0;

        double valorRecomendado = Math.round((pesoEfectivoKg * precioKg * factorMerma) * 100.0) / 100.0;
        int puntosEstimados = (int) Math.max(1, Math.round(pesoEfectivoKg * ptsKg * factorMerma));

        String trama = String.format(
                Locale.US,
                "{\"fuente\":\"Manual\",\"material\":\"%s\",\"cantidad\":%.2f,\"unidad\":\"%s\",\"factor_merma\":%.2f,\"valor_recomendado\":%.2f,\"puntos\":%d,\"tiene_foto\":%s}",
                material, cantidad, unidad, factorMerma, valorRecomendado, puntosEstimados,
                (!imgUriTexto.isEmpty() ? "true" : "false")
        );

        String resumenUsuario = "Material: " + material +
                String.format(Locale.US, "\nCantidad: %.2f %s", cantidad, unidad) +
                "\nPureza aplicada: " + porcentajeMerma + "%";

        guardarCotizacionEnBD(material, cantidad, unidad, factorMerma, trama, valorRecomendado, puntosEstimados,
                "Manual", resumenUsuario);
    }

    private void guardarCotizacionEnBD(String material, double cantidad, String unidad, double factorMerma,
                                       String trama, double valorRecomendado, int puntosEstimados,
                                       String etiquetaOrigen, String resumenUsuario) {
        String fechaHoy = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(new Date());

        M1RecycleanBD bdHelper = new M1RecycleanBD(this);
        SQLiteDatabase db = bdHelper.getWritableDatabase();

        ContentValues cv = new ContentValues();
        cv.put("usuario", usuarioActivo);
        cv.put("material", material);
        cv.put("cantidad", cantidad);
        cv.put("unidad", unidad);
        cv.put("factor_merma", factorMerma);
        cv.put("img_uri", imgUriTexto);
        cv.put("resultado_trama", trama);
        cv.put("valor_recomendado", valorRecomendado);
        cv.put("puntos_estimados", puntosEstimados);
        cv.put("fecha_cotizacion", fechaHoy);

        long idGenerado = db.insert("m1_cotizacion", null, cv);
        db.close();

        if (idGenerado != -1) {
            ultimaCotizacionId = idGenerado;
            ultimoValorRecomendado = valorRecomendado;

            cardResultado.setVisibility(View.VISIBLE);
            txtNumero.setText("Cotizacion #" + idGenerado + " • " + etiquetaOrigen);
            txtValorDinero.setText(String.format(Locale.US, "$%.2f", valorRecomendado));
            txtPuntos.setText(puntosEstimados + " pts");
            txtResumenAmigable.setText(resumenUsuario);

            // Limpiamos la foto y el formulario al terminar para que no quede cargado lo anterior
            limpiarFormularioYFoto();

            Toast.makeText(this, "Cotizacion #" + idGenerado + " guardada", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, "No se pudo guardar la cotizacion", Toast.LENGTH_SHORT).show();
        }
    }

    private void limpiarFormularioYFoto() {
        bitmapActual = null;
        imgUriTexto = "";
        imgPreview.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        int pad = Math.round(24 * getResources().getDisplayMetrics().density);
        imgPreview.setPadding(pad, pad, pad, pad);
        imgPreview.setImageResource(android.R.drawable.ic_menu_camera);
        txtRutaFoto.setText("Toma una foto o elige una de tu galeria");

        txtCantidad.setText("");
        spnMaterial.setSelection(0);
        rbKilos.setChecked(true);
        seekMerma.setProgress(70);
    }

    public void limpiarResultado(View view) {
        cardResultado.setVisibility(View.GONE);
        ultimaCotizacionId = -1;
        ultimoValorRecomendado = 0.0;
    }

    private void cargarCotizacionGuardada(int idCot) {
        M1RecycleanBD bdHelper = new M1RecycleanBD(this);
        SQLiteDatabase db = bdHelper.getReadableDatabase();
        Cursor c = db.rawQuery(
                "SELECT material, cantidad, unidad, factor_merma, resultado_trama, valor_recomendado, puntos_estimados, fecha_cotizacion " +
                "FROM m1_cotizacion WHERE id_cotizacion = ? AND usuario = ?",
                new String[]{String.valueOf(idCot), usuarioActivo}
        );

        if (c != null && c.moveToFirst()) {
            String material = c.getString(c.getColumnIndexOrThrow("material"));
            double cantidad = c.getDouble(c.getColumnIndexOrThrow("cantidad"));
            String unidad = c.getString(c.getColumnIndexOrThrow("unidad"));
            double merma = c.getDouble(c.getColumnIndexOrThrow("factor_merma"));
            String trama = c.getString(c.getColumnIndexOrThrow("resultado_trama"));
            double valRec = c.getDouble(c.getColumnIndexOrThrow("valor_recomendado"));
            int pts = c.getInt(c.getColumnIndexOrThrow("puntos_estimados"));
            String fecha = c.getString(c.getColumnIndexOrThrow("fecha_cotizacion"));

            String etiqueta = "Guardada";
            String detalleExtra = "";
            try {
                JSONObject obj = new JSONObject(trama);
                String fuente = obj.optString("fuente", "Manual");
                double conf = obj.optDouble("confianza", -1.0);
                if (fuente.startsWith("Gemini") && conf >= 0) {
                    etiqueta = "IA (" + Math.round(conf * 100) + "%)";
                    String objetos = obj.optString("objetos", "");
                    String alertas = obj.optString("alertas", "");
                    String estado = obj.optString("estado", "");
                    if (!objetos.isEmpty()) detalleExtra += "\nDetectado: " + objetos;
                    if (!alertas.isEmpty()) detalleExtra += "\nAlertas: " + alertas;
                    if (!estado.isEmpty()) detalleExtra += "\nEstado: " + estado;
                } else {
                    etiqueta = fuente;
                }
            } catch (Exception ignored) { }

            ultimaCotizacionId = idCot;
            ultimoValorRecomendado = valRec;

            cardResultado.setVisibility(View.VISIBLE);
            txtNumero.setText("Cotizacion #" + idCot + " • " + etiqueta);
            txtValorDinero.setText(String.format(Locale.US, "$%.2f", valRec));
            txtPuntos.setText(pts + " pts");
            txtResumenAmigable.setText(
                    "Material: " + material +
                    String.format(Locale.US, "\nCantidad: %.2f %s (Pureza: %d%%)", cantidad, unidad, Math.round(merma * 100)) +
                    "\nFecha: " + fecha + detalleExtra
            );
        }
        if (c != null) c.close();
        db.close();
    }

    public void irAGenerarOrden(View view) {
        if (ultimaCotizacionId <= 0) {
            Toast.makeText(this, "Primero calcula y guarda una cotizacion", Toast.LENGTH_SHORT).show();
            return;
        }

        Intent intent = new Intent(this, M1OrdenesActivity.class);
        intent.putExtra("id_cotizacion", (int) ultimaCotizacionId);
        intent.putExtra("valor_recomendado", ultimoValorRecomendado);
        startActivity(intent);
        overridePendingTransition(0, 0);
        finish();
    }
}
