package com.example.ejercicio1;

import android.graphics.Bitmap;
import android.util.Base64;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

// Esto lo investigue aparte y lo adapte de mi otro proyecto web (AnalizadorChatarra) para conectar Android con Gemini Vision usando HttpURLConnection
public class M1GeminiCotizador {

    // Pega aqui tu clave de Gemini antes de compilar la app
    public static final String API_KEY = "PEGA_AQUI_TU_API_KEY";

    private static final String ENDPOINT = "https://generativelanguage.googleapis.com/v1beta/interactions";
    private static final String MODELO_PRINCIPAL = "gemini-3.5-flash-lite";
    private static final String MODELO_RESPALDO = "gemini-4-hydrogen";

    public static class ResultadoIA {
        public boolean esValido;
        public String motivoRechazo;
        public String materialPrincipal;
        public String descripcionObjetos;
        public double pesoEstimadoKg;
        public double factorMerma;
        public String alertasSeguridad;
        public double confianza;
        public String modeloUsado;
        public String tramaCruda;
    }

    // Comprime la imagen a maximo 768px en JPEG 78% igual que en AnalizadorChatarra para que no pese mucho
    private static String convertirImagenABase64(Bitmap original) {
        int ancho = original.getWidth();
        int alto = original.getHeight();
        double escala = Math.min(1.0, 768.0 / Math.max(ancho, alto));
        int nuevoAncho = Math.max(1, (int) Math.round(ancho * escala));
        int nuevoAlto = Math.max(1, (int) Math.round(alto * escala));

        Bitmap reducida = Bitmap.createScaledBitmap(original, nuevoAncho, nuevoAlto, true);
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        reducida.compress(Bitmap.CompressFormat.JPEG, 78, salida);
        byte[] bytes = salida.toByteArray();
        return Base64.encodeToString(bytes, Base64.NO_WRAP);
    }

    public static ResultadoIA analizarFoto(Bitmap bitmap, String apiKey) throws Exception {
        String base64 = convertirImagenABase64(bitmap);

        String prompt = "Eres un inspector de reciclaje para una app ciudadana. " +
                "Analiza la foto y devuelve SOLO un JSON valido (sin markdown ni texto extra). " +
                "1. Si la imagen esta muy borrosa, muy oscura, es captura de pantalla o no muestra material reciclable ni chatarra/RAEE: " +
                "pon es_valido=false y explica en motivo_rechazo. " +
                "2. Si es valida, clasifica material_principal usando EXACTAMENTE uno de estos 8 codigos: " +
                "plastico_pet, carton, papel, vidrio, cobre, aluminio, acero_hierro, mixto_raee. " +
                "3. Describe brevemente lo que ves en descripcion_objetos. " +
                "4. Estima peso_estimado_kg (numero mayor a 0.1) y factor_merma (entre 0.10 y 1.00 segun limpieza/pureza). " +
                "5. En alertas_seguridad pon 'Ninguna' o el riesgo visible (ej. Vidrio roto, Bateria, Gas refrigerante). " +
                "6. Pon tu confianza real entre 0.0 y 1.0.";

        String modelo = MODELO_PRINCIPAL;
        RespuestaHttp resp = enviarPeticion(modelo, apiKey, prompt, base64, true);

        if (resp.codigo == 400 && (resp.cuerpo.contains("thinking") || resp.cuerpo.contains("generation_config") || resp.cuerpo.contains("unknown name"))) {
            resp = enviarPeticion(modelo, apiKey, prompt, base64, false);
        }

        if (resp.codigo == 503 || resp.codigo == 429) {
            modelo = MODELO_RESPALDO;
            resp = enviarPeticion(modelo, apiKey, prompt, base64, true);
            if (resp.codigo == 400 && (resp.cuerpo.contains("thinking") || resp.cuerpo.contains("generation_config"))) {
                resp = enviarPeticion(modelo, apiKey, prompt, base64, false);
            }
        }

        if (resp.codigo < 200 || resp.codigo >= 300) {
            String detalle = resp.cuerpo;
            try {
                JSONObject errObj = new JSONObject(resp.cuerpo);
                if (errObj.has("error")) {
                    detalle = errObj.getJSONObject("error").optString("message", resp.cuerpo);
                }
            } catch (Exception ignored) { }
            throw new Exception("Error Gemini (" + resp.codigo + "): " + detalle);
        }

        JSONObject payload = new JSONObject(resp.cuerpo);
        String textoSalida = payload.optString("output_text", "");

        if (textoSalida.isEmpty() && payload.has("steps")) {
            JSONArray steps = payload.getJSONArray("steps");
            for (int i = steps.length() - 1; i >= 0; i--) {
                JSONObject step = steps.getJSONObject(i);
                if ("model_output".equals(step.optString("type")) && step.has("content")) {
                    JSONArray content = step.getJSONArray("content");
                    for (int j = 0; j < content.length(); j++) {
                        JSONObject item = content.getJSONObject(j);
                        if ("text".equals(item.optString("type")) && item.has("text")) {
                            textoSalida = item.getString("text");
                            break;
                        }
                    }
                    if (!textoSalida.isEmpty()) break;
                }
            }
        }

        if (textoSalida.isEmpty()) {
            throw new Exception("Gemini devolvio una respuesta vacia.");
        }

        String jsonLimpio = textoSalida.replace("```json", "").replace("```", "").trim();
        JSONObject obj = new JSONObject(jsonLimpio);

        ResultadoIA res = new ResultadoIA();
        res.esValido = obj.optBoolean("es_valido", false);
        res.motivoRechazo = obj.isNull("motivo_rechazo") ? "" : obj.optString("motivo_rechazo", "");
        res.materialPrincipal = obj.optString("material_principal", "plastico_pet");
        res.descripcionObjetos = obj.optString("descripcion_objetos", "Material reciclable");
        res.pesoEstimadoKg = Math.max(0.1, obj.optDouble("peso_estimado_kg", 1.0));
        double merma = obj.optDouble("factor_merma", 0.80);
        res.factorMerma = Math.max(0.10, Math.min(1.0, merma));
        res.alertasSeguridad = obj.optString("alertas_seguridad", "Ninguna");
        res.confianza = Math.max(0.0, Math.min(1.0, obj.optDouble("confianza", 0.0)));
        res.modeloUsado = payload.optString("model", modelo);
        res.tramaCruda = jsonLimpio;
        return res;
    }

    private static RespuestaHttp enviarPeticion(String modelo, String apiKey, String prompt, String base64, boolean incluirGenConfig) throws Exception {
        JSONObject body = new JSONObject();
        body.put("model", modelo);
        body.put("store", false);

        JSONArray inputArr = new JSONArray();
        JSONObject txtPart = new JSONObject();
        txtPart.put("type", "text");
        txtPart.put("text", prompt);
        inputArr.put(txtPart);

        JSONObject imgPart = new JSONObject();
        imgPart.put("type", "image");
        imgPart.put("data", base64);
        imgPart.put("mime_type", "image/jpeg");
        inputArr.put(imgPart);
        body.put("input", inputArr);

        JSONObject schema = new JSONObject();
        schema.put("type", "object");
        JSONObject props = new JSONObject();
        props.put("es_valido", new JSONObject().put("type", "boolean"));
        props.put("motivo_rechazo", new JSONObject().put("type", new JSONArray().put("string").put("null")));
        props.put("material_principal", new JSONObject()
                .put("type", "string")
                .put("enum", new JSONArray()
                        .put("plastico_pet").put("carton").put("papel").put("vidrio")
                        .put("cobre").put("aluminio").put("acero_hierro").put("mixto_raee")));
        props.put("descripcion_objetos", new JSONObject().put("type", "string"));
        props.put("peso_estimado_kg", new JSONObject().put("type", "number"));
        props.put("factor_merma", new JSONObject().put("type", "number"));
        props.put("alertas_seguridad", new JSONObject().put("type", "string"));
        props.put("confianza", new JSONObject().put("type", "number"));
        schema.put("properties", props);

        JSONArray req = new JSONArray()
                .put("es_valido").put("motivo_rechazo").put("material_principal")
                .put("descripcion_objetos").put("peso_estimado_kg").put("factor_merma")
                .put("alertas_seguridad").put("confianza");
        schema.put("required", req);

        JSONObject respFormat = new JSONObject();
        respFormat.put("type", "text");
        respFormat.put("mime_type", "application/json");
        respFormat.put("schema", schema);
        body.put("response_format", respFormat);

        if (incluirGenConfig) {
            JSONObject genConfig = new JSONObject();
            genConfig.put("temperature", 0.1);
            genConfig.put("thinking_level", modelo.contains("flash-lite") ? "minimal" : "low");
            body.put("generation_config", genConfig);
        }

        URL url = new URL(ENDPOINT);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("POST");
        conn.setConnectTimeout(15000);
        conn.setReadTimeout(45000);
        conn.setDoOutput(true);
        conn.setRequestProperty("x-goog-api-key", apiKey.trim());
        conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
        conn.setRequestProperty("Api-Revision", "2026-05-20");

        try (OutputStream os = conn.getOutputStream()) {
            os.write(body.toString().getBytes(StandardCharsets.UTF_8));
        }

        int code = conn.getResponseCode();
        InputStream stream = (code >= 200 && code < 300) ? conn.getInputStream() : conn.getErrorStream();
        StringBuilder sb = new StringBuilder();
        if (stream != null) {
            try (BufferedReader br = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                String linea;
                while ((linea = br.readLine()) != null) {
                    sb.append(linea);
                }
            }
        }
        conn.disconnect();

        RespuestaHttp r = new RespuestaHttp();
        r.codigo = code;
        r.cuerpo = sb.toString();
        return r;
    }

    private static class RespuestaHttp {
        int codigo;
        String cuerpo;
    }
}
