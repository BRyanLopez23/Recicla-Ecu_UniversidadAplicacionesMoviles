package com.example.ejercicio1;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.cardview.widget.CardView;
import java.util.List;
import java.util.Locale;
public class M3OrdenesActivasActivity extends AppCompatActivity {

        private TextView tvContadorOrdenes;
        private LinearLayout contenedorOrdenes;
        private M2PymeBD bd;
        private Button btnVolver;
        private String usuarioRecolector;

        @Override
        protected void onCreate(Bundle savedInstanceState) {
            super.onCreate(savedInstanceState);
            setContentView(R.layout.activity_m3_ordenes_activas);
            btnVolver = findViewById(R.id.btnVolver);

            btnVolver.setOnClickListener(v -> {
                finish();
            });

            Toolbar toolbar = findViewById(R.id.toolbarOrdenesActivas);
            setSupportActionBar(toolbar);

            if (getSupportActionBar() != null) {
                getSupportActionBar().setDisplayHomeAsUpEnabled(true);
                getSupportActionBar().setTitle("Órdenes activas");
            }

            tvContadorOrdenes = findViewById(R.id.tvContadorOrdenes);
            contenedorOrdenes = findViewById(R.id.contenedorOrdenes);

            // Se Utiliza la misma base de datos del módulo PYME.
            bd = new M2PymeBD(this);

            // Recupera el usuario que inició sesión como recolector.
            SharedPreferences prefs = getSharedPreferences(
                    MainActivity.PREFS_NAME,
                    MODE_PRIVATE
            );

            usuarioRecolector = prefs.getString(
                    "usuario_actual",
                    "Recolector"
            );

            cargarOrdenesDisponibles();
        }

        @Override
        protected void onResume() {
            super.onResume();
            cargarOrdenesDisponibles();
        }

        private void cargarOrdenesDisponibles() {

            contenedorOrdenes.removeAllViews();

            List<M2PymeBD.OrdenPyme> ordenes =
                    bd.obtenerOrdenesDisponibles();

            tvContadorOrdenes.setText(
                    "Órdenes disponibles: " + ordenes.size()
            );

            if (ordenes.isEmpty()) {

                TextView mensaje = new TextView(this);

                mensaje.setText(
                        "No hay solicitudes de retiro disponibles."
                );

                mensaje.setTextSize(16);
                mensaje.setTextColor(Color.GRAY);
                mensaje.setGravity(Gravity.CENTER);
                mensaje.setPadding(16, 40, 16, 40);

                contenedorOrdenes.addView(mensaje);

                return;
            }

            for (M2PymeBD.OrdenPyme orden : ordenes) {
                crearTarjetaOrden(orden);
            }
        }

        private void crearTarjetaOrden(M2PymeBD.OrdenPyme orden) {

            CardView tarjeta = new CardView(this);

            tarjeta.setRadius(14);
            tarjeta.setCardElevation(4);
            tarjeta.setCardBackgroundColor(Color.WHITE);

            LinearLayout.LayoutParams parametros =
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                    );

            parametros.setMargins(0, 0, 0, 16);
            tarjeta.setLayoutParams(parametros);

            LinearLayout contenido = new LinearLayout(this);
            contenido.setOrientation(LinearLayout.VERTICAL);
            contenido.setPadding(20, 16, 20, 16);

            // Número de orden.
            TextView titulo = new TextView(this);

            titulo.setText("Orden #" + orden.id);
            titulo.setTextSize(18);
            titulo.setTypeface(null, Typeface.BOLD);
            titulo.setTextColor(Color.rgb(35, 122, 69));

            contenido.addView(titulo);

            // Estado.
            TextView estado = new TextView(this);

            estado.setText("Estado: Disponible");
            estado.setTextColor(Color.rgb(35, 122, 69));
            estado.setTextSize(13);
            estado.setPadding(0, 6, 0, 8);

            contenido.addView(estado);

            // Información resumida.
            TextView detalle = new TextView(this);

            detalle.setText(
                    "Materiales: " + orden.materialesDetalle +
                            "\nCantidad: " + orden.totalKg + " kg" +
                            "\nValor estimado: $" +
                            String.format(Locale.US, "%.2f", orden.valorEstimado) +
                            "\nUbicación: " + orden.sector +
                            "\nDirección: " + orden.direccion +
                            "\nFecha: " + orden.fechaRetiro +
                            "\nHorario: " + orden.horario
            );

            detalle.setTextSize(14);
            detalle.setTextColor(Color.DKGRAY);
            detalle.setPadding(0, 4, 0, 12);

            contenido.addView(detalle);

            // Botón para consultar y aceptar.
            Button btnDetalles = new Button(this);

            btnDetalles.setText("Ver detalles y aceptar");

            btnDetalles.setBackgroundTintList(
                    ColorStateList.valueOf(
                            Color.rgb(35, 122, 69)
                    )
            );

            btnDetalles.setTextColor(Color.WHITE);

            btnDetalles.setOnClickListener(v ->
                    mostrarDetallesOrden(orden)
            );

            contenido.addView(btnDetalles);

            tarjeta.addView(contenido);

            contenedorOrdenes.addView(tarjeta);
        }

        private void mostrarDetallesOrden(M2PymeBD.OrdenPyme orden) {

            String mensaje =
                    "Número de orden: #" + orden.id +
                            "\nTipo: " + orden.tipoOrden +
                            "\nFrecuencia: " + orden.frecuencia +
                            "\n\nMateriales:\n" + orden.materialesDetalle +
                            "\n\nCantidad: " + orden.totalKg + " kg" +
                            "\nValor estimado: $" +
                            String.format(Locale.US, "%.2f", orden.valorEstimado) +
                            "\n\nSector: " + orden.sector +
                            "\nDirección: " + orden.direccion +
                            "\nFecha de retiro: " + orden.fechaRetiro +
                            "\nHorario: " + orden.horario;

            new AlertDialog.Builder(this)
                    .setTitle("Detalles de la orden #" + orden.id)
                    .setMessage(mensaje)
                    .setPositiveButton("Aceptar orden",
                            (dialog, which) -> aceptarOrden(orden))
                    .setNegativeButton("Cerrar", null)
                    .show();
        }

        private void aceptarOrden(M2PymeBD.OrdenPyme orden) {

            int resultado = bd.asignarOrdenARecolector(
                    orden.id,
                    usuarioRecolector
            );

            if (resultado == 1) {

                Toast.makeText(
                        this,
                        "Orden #" + orden.id + " aceptada correctamente",
                        Toast.LENGTH_LONG
                ).show();

                cargarOrdenesDisponibles();

            } else {

                Toast.makeText(
                        this,
                        "Esta orden ya no está disponible.",
                        Toast.LENGTH_LONG
                ).show();

                cargarOrdenesDisponibles();
            }
        }
    }

