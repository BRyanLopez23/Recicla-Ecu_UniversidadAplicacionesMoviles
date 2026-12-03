package com.example.ejercicio1;

import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;
import android.os.Bundle;
import android.os.Environment;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;

import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.io.File;
import java.io.FileOutputStream;
import java.util.List;
import java.util.Locale;

/**
 * Módulo 2: PYME — Funcionalidad 4: Certificados de Reciclaje.
 * Permite consultar los certificados emitidos por retiros completados, visualizar su
 * respaldo ambiental formal y descargarlos en formato PDF local.
 */
public class M2CertificadosActivity extends AppCompatActivity {

    private TextView txtResumen;
    private LinearLayout contenedorLista;
    private BottomNavigationView bottomNav;

    private M2PymeBD bd;
    private String usuarioActivo;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_m2_certificados);

        Toolbar toolbar = findViewById(R.id.toolbarM2Certificados);
        setSupportActionBar(toolbar);

        bd = new M2PymeBD(this);
        usuarioActivo = M2PymeBD.obtenerUsuarioActivo(this);
        bd.asegurarDatosInicialesPyme(usuarioActivo);

        txtResumen = findViewById(R.id.m2CertTxtResumen);
        contenedorLista = findViewById(R.id.m2CertContenedorLista);
        bottomNav = findViewById(R.id.m2BottomNav);

        Button btnIrLiq = findViewById(R.id.m2TabIrLiquidaciones);
        btnIrLiq.setOnClickListener(v -> {
            startActivity(new Intent(this, M2LiquidacionesActivity.class));
            overridePendingTransition(0, 0);
            finish();
        });

        M2PymeHubActivity.configurarBarraInferior(this, bottomNav, R.id.m2_nav_docs);
    }

    @Override
    protected void onResume() {
        super.onResume();
        bottomNav.setSelectedItemId(R.id.m2_nav_docs);
        cargarCertificados();
    }

    private void cargarCertificados() {
        contenedorLista.removeAllViews();
        List<M2PymeBD.CertificadoPyme> lista = bd.obtenerCertificados(usuarioActivo);

        double totalCo2 = 0.0;
        for (M2PymeBD.CertificadoPyme c : lista) totalCo2 += c.co2EvitadoKg;
        txtResumen.setText(String.format(Locale.US,
                "Certificados emitidos: %d • CO₂ evitado: %.1f kg", lista.size(), totalCo2));

        if (lista.isEmpty()) {
            TextView tv = new TextView(this);
            tv.setText("Aún no tienes certificados emitidos. Completa una orden de retiro para emitir tu primer certificado.");
            tv.setTextColor(ContextCompat.getColor(this, R.color.gris_neutro));
            contenedorLista.addView(tv);
            return;
        }

        float d = getResources().getDisplayMetrics().density;
        for (M2PymeBD.CertificadoPyme cert : lista) {
            CardView card = new CardView(this);
            card.setRadius(14 * d);
            card.setCardElevation(4 * d);
            card.setCardBackgroundColor(ContextCompat.getColor(this, R.color.white));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = (int) (12 * d);
            card.setLayoutParams(lp);

            LinearLayout box = new LinearLayout(this);
            box.setOrientation(LinearLayout.VERTICAL);
            int pad = (int) (14 * d);
            box.setPadding(pad, pad, pad, pad);

            TextView titulo = new TextView(this);
            titulo.setText("🏅 " + cert.codigo + " (Orden #" + cert.idOrden + ")");
            titulo.setTypeface(null, Typeface.BOLD);
            titulo.setTextColor(ContextCompat.getColor(this, R.color.verde_primario));
            titulo.setTextSize(15f);
            box.addView(titulo);

            TextView datos = new TextView(this);
            datos.setText(String.format(Locale.US,
                    "Empresa: %s\nRUC: %s\nFecha emisión: %s\nTotal reciclado: %.1f kg | CO₂ evitado: %.1f kg\nDetalle: %s",
                    cert.razonSocial, cert.ruc, cert.fechaEmision,
                    cert.totalKg, cert.co2EvitadoKg, cert.materialesDetalle));
            datos.setTextColor(ContextCompat.getColor(this, R.color.texto_oscuro));
            datos.setTextSize(12f);
            datos.setPadding(0, (int) (6 * d), 0, (int) (10 * d));
            box.addView(datos);

            LinearLayout acciones = new LinearLayout(this);
            acciones.setOrientation(LinearLayout.HORIZONTAL);

            Button btnVer = new Button(this);
            btnVer.setText("Ver Certificado");
            btnVer.setTextSize(12f);
            btnVer.setTextColor(ContextCompat.getColor(this, R.color.white));
            btnVer.setBackgroundTintList(ContextCompat.getColorStateList(this, R.color.azul_accion));
            LinearLayout.LayoutParams lpV = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            lpV.rightMargin = (int) (6 * d);
            btnVer.setLayoutParams(lpV);
            btnVer.setOnClickListener(v -> mostrarVistaPreviaCertificado(cert));
            acciones.addView(btnVer);

            Button btnPdf = new Button(this);
            btnPdf.setText("Descargar PDF");
            btnPdf.setTextSize(12f);
            btnPdf.setTextColor(ContextCompat.getColor(this, R.color.white));
            btnPdf.setBackgroundTintList(ContextCompat.getColorStateList(this, R.color.verde_primario));
            LinearLayout.LayoutParams lpP = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            btnPdf.setLayoutParams(lpP);
            btnPdf.setOnClickListener(v -> exportarCertificadoPdf(cert));
            acciones.addView(btnPdf);

            box.addView(acciones);

            if (cert.rutaArchivo != null && !cert.rutaArchivo.isEmpty()) {
                TextView ruta = new TextView(this);
                ruta.setText("✓ PDF guardado: " + cert.rutaArchivo);
                ruta.setTextColor(ContextCompat.getColor(this, R.color.verde_oscuro));
                ruta.setTextSize(10f);
                ruta.setPadding(0, (int) (6 * d), 0, 0);
                box.addView(ruta);
            }

            card.addView(box);
            contenedorLista.addView(card);
        }
    }

    private void mostrarVistaPreviaCertificado(M2PymeBD.CertificadoPyme cert) {
        String cuerpo = "RECICLA-ECU • CERTIFICADO DE GESTIÓN AMBIENTAL\n"
                + "========================================\n"
                + "Código Oficial: " + cert.codigo + "\n"
                + "Fecha de Emisión: " + cert.fechaEmision + "\n"
                + "Orden de Retiro Asociada: #" + cert.idOrden + "\n\n"
                + "OTORGADO A:\n"
                + cert.razonSocial + "\n"
                + "RUC: " + cert.ruc + "\n\n"
                + "MATERIALES GESTIONADOS:\n"
                + cert.materialesDetalle.replace(" | ", "\n• ") + "\n\n"
                + String.format(Locale.US, "PESO TOTAL RECICLADO: %.1f kg\n", cert.totalKg)
                + String.format(Locale.US, "IMPACTO POSITIVO: %.1f kg de CO₂ evitados\n\n", cert.co2EvitadoKg)
                + "Estado: Retiro verificado por el Módulo Recolectores.\n"
                + "Documento válido como respaldo ambiental empresarial.";

        new AlertDialog.Builder(this)
                .setTitle("Certificado " + cert.codigo)
                .setMessage(cuerpo)
                .setPositiveButton("Descargar PDF", (d, w) -> exportarCertificadoPdf(cert))
                .setNegativeButton("Cerrar", null)
                .show();
    }

    private void exportarCertificadoPdf(M2PymeBD.CertificadoPyme cert) {
        try {
            PdfDocument pdf = new PdfDocument();
            PdfDocument.PageInfo pageInfo = new PdfDocument.PageInfo.Builder(595, 842, 1).create();
            PdfDocument.Page page = pdf.startPage(pageInfo);
            Canvas canvas = page.getCanvas();

            Paint fondoHeader = new Paint();
            fondoHeader.setColor(Color.parseColor("#006400"));
            canvas.drawRect(0, 0, 595, 110, fondoHeader);

            Paint borde = new Paint();
            borde.setColor(Color.parseColor("#006400"));
            borde.setStyle(Paint.Style.STROKE);
            borde.setStrokeWidth(4f);
            canvas.drawRect(25, 25, 570, 817, borde);

            Paint titulo = new Paint();
            titulo.setColor(Color.WHITE);
            titulo.setTextSize(22f);
            titulo.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
            canvas.drawText("RECICLA-ECU", 45, 58, titulo);

            Paint sub = new Paint();
            sub.setColor(Color.parseColor("#E8F5E9"));
            sub.setTextSize(13f);
            canvas.drawText("CERTIFICADO FORMAL DE GESTIÓN AMBIENTAL PYME", 45, 84, sub);

            Paint texto = new Paint();
            texto.setColor(Color.parseColor("#1B262C"));
            texto.setTextSize(14f);

            Paint negrita = new Paint(texto);
            negrita.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
            negrita.setColor(Color.parseColor("#004D00"));

            int y = 155;
            canvas.drawText("Código de Certificado: " + cert.codigo, 45, y, negrita);
            y += 28;
            canvas.drawText("Fecha de Emisión: " + cert.fechaEmision + "   |   Orden #" + cert.idOrden, 45, y, texto);
            y += 40;
            canvas.drawText("EMPRESA BENEFICIARIA (PYME VERIFICADA):", 45, y, negrita);
            y += 24;
            canvas.drawText("Razón Social: " + cert.razonSocial, 45, y, texto);
            y += 22;
            canvas.drawText("RUC: " + cert.ruc, 45, y, texto);
            y += 40;

            canvas.drawText("DETALLE DE RESIDUOS RECICLADOS:", 45, y, negrita);
            y += 24;
            String[] lineas = cert.materialesDetalle.split("\\|");
            for (String l : lineas) {
                String limpia = "• " + l.trim();
                int inicio = 0;
                int maxChars = 62;
                while (inicio < limpia.length() && y < 680) {
                    int fin = Math.min(inicio + maxChars, limpia.length());
                    canvas.drawText(limpia.substring(inicio, fin), 55, y, texto);
                    y += 20;
                    inicio = fin;
                }
            }
            y += 22;
            canvas.drawText(String.format(Locale.US, "PESO TOTAL CERTIFICADO: %.1f kg", cert.totalKg), 45, y, negrita);
            y += 24;
            canvas.drawText(String.format(Locale.US, "REDUCCIÓN ESTIMADA DE HUELLA: %.1f kg CO2", cert.co2EvitadoKg), 45, y, negrita);

            y += 60;
            canvas.drawText("Validado automáticamente tras confirmación de retiro en Recicla-Ecu.", 45, y, texto);
            y += 24;
            canvas.drawText("Grupo 02 — Desarrollo de Aplicaciones Móviles", 45, y, texto);

            pdf.finishPage(page);

            File dir = getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS);
            if (dir != null && !dir.exists()) dir.mkdirs();
            File archivo = new File(dir, cert.codigo + ".pdf");
            FileOutputStream fos = new FileOutputStream(archivo);
            pdf.writeTo(fos);
            fos.close();
            pdf.close();

            bd.actualizarRutaCertificado(cert.id, archivo.getAbsolutePath());
            Toast.makeText(this, "PDF descargado: " + archivo.getName(), Toast.LENGTH_LONG).show();
            cargarCertificados();
        } catch (Exception e) {
            Toast.makeText(this, "Error al generar PDF: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_principal, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (M2PymeHubActivity.manejarMenuSuperior(this, item)) return true;
        return super.onOptionsItemSelected(item);
    }
}
